package com.charles.a2el

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock

/**
 * 低耗电计时引擎：只累计亮屏时间。
 * - 里程碑用 AlarmManager 精确闹钟唤醒 + 前台服务 30 秒兜底检查双保险。
 * - 状态全部持久化在 Prefs，进程被杀/重启后可重算；reconcile 带自愈：
 *   running 且亮屏但 lastTickMs==0（息屏广播丢失/服务被杀）时重置 lastTickMs 并重排闹钟。
 * - 息屏：结算并暂停（结算不计息屏时长）；亮屏：恢复。
 *   休息阶段息屏满 restSeconds 视为休息完成。
 */
object TimerEngine {
    const val PHASE_WORK = 0
    const val PHASE_REST = 1
    const val ACTION_ALARM = "com.charles.a2el.ALARM"
    const val ACTION_PAUSE_RESUME = "com.charles.a2el.PAUSE_RESUME"
    const val ACTION_SLEEP_END = "com.charles.a2el.SLEEP_END"
    const val ACTION_SLEEP_START = "com.charles.a2el.SLEEP_START"

    fun isInteractive(ctx: Context): Boolean =
        (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive

    /** 本次休息是否应为长休息：第 round 轮工作结束时触发 */
    fun isLongBreakRound(): Boolean =
        Prefs.longBreakEnabled && Prefs.round % Prefs.longBreakEvery.coerceAtLeast(2) == 0

    /** 当前休息目标秒数（长休息用长休息时长） */
    fun restTargetSec(): Long =
        if (Prefs.longBreak) Prefs.longBreakSeconds else Prefs.restSeconds

    /** 当前阶段目标秒数（工作阶段优先用主页一次性时长） */
    fun targetSec(): Long =
        if (Prefs.phase == PHASE_WORK) {
            if (Prefs.oneOffWorkSec > 0L) Prefs.oneOffWorkSec else Prefs.workSeconds
        } else restTargetSec()

    /**
     * 把自 lastTickMs 起的亮屏时长结算进 accumulatedSec。
     * 若已知息屏时刻，结算上限封顶到息屏时刻，避免把息屏时长算进亮屏。
     */
    fun settle(ctx: Context) {
        val last = Prefs.lastTickMs
        if (last <= 0L) return
        var end = SystemClock.elapsedRealtime()
        val offAt = Prefs.screenOffAtMs
        if (offAt > last && offAt < end) end = offAt
        // 0.9.9-beta：单次结算封顶 300 秒——服务被杀后重算时，
        // 漏记的息屏时段不再一次性全算成亮屏时间（只会少算，不会多算）
        val deltaSec = ((end - last) / 1000L).coerceIn(0L, 300L)
        Prefs.accumulatedSec += deltaSec
        Prefs.lastTickMs = end
    }

    /**
     * 0.9.9-beta：漏掉 SCREEN_OFF 的自愈——当前已息屏，但 lastTickMs 还留着
     * 且没有记过息屏时刻，说明那次息屏广播丢了：直接冻结，不结算这段不明时间。
     */
    private fun freezeIfMissedOff(ctx: Context) {
        if (!isInteractive(ctx) && Prefs.lastTickMs > 0L && Prefs.screenOffAtMs <= 0L) {
            Prefs.lastTickMs = 0L
            Prefs.screenOffAtMs = SystemClock.elapsedRealtime()
        }
    }

    /** 当前阶段已累计秒数（含未结算部分，仅亮屏时增长） */
    fun elapsedSec(ctx: Context): Long {
        var acc = Prefs.accumulatedSec
        val last = Prefs.lastTickMs
        if (Prefs.running && last > 0L && isInteractive(ctx)) {
            acc += ((SystemClock.elapsedRealtime() - last) / 1000L).coerceAtLeast(0L)
        }
        return acc
    }

    fun remainingSec(ctx: Context): Long = (targetSec() - elapsedSec(ctx)).coerceAtLeast(0L)

    fun start(ctx: Context) {
        // 手动开始取消「暂停N分钟」状态
        if (Prefs.pausedUntilWallMs > 0L) {
            Prefs.pausedUntilWallMs = 0L
            cancelPauseAlarm(ctx)
        }
        // 睡眠挂起/睡后等待中手动开始：清睡眠态，取消睡眠起止闹钟
        if (Prefs.sleepSuspended || Prefs.sleepAwaitingStart) {
            Prefs.sleepSuspended = false
            Prefs.sleepAwaitingStart = false
            cancelSleepEndAlarm(ctx)
            cancelSleepStartAlarm(ctx)
            IslandNotifier.cancelMorning(ctx)
        }
        Prefs.running = true
        if (Prefs.lastTickMs <= 0L) Prefs.lastTickMs = SystemClock.elapsedRealtime()
        TimerService.start(ctx)
        schedule(ctx)
        TimerTileService.refresh(ctx)
        // 睡眠时段已开：排好睡眠起止闹钟，时段开始前睡也不丢早上问候
        if (Prefs.sleepEnabled) scheduleSleepAlarms(ctx)
    }

    fun pause(ctx: Context) {
        settle(ctx)
        Prefs.running = false
        Prefs.lastTickMs = 0L
        cancelAlarm(ctx)
        IslandNotifier.cancelPrompt(ctx)
        IslandNotifier.cancel(ctx)
        TimerTileService.refresh(ctx)
    }

    fun stop(ctx: Context) {
        Prefs.pausedUntilWallMs = 0L
        cancelPauseAlarm(ctx)
        Prefs.sleepSuspended = false
        Prefs.sleepAwaitingStart = false
        cancelSleepEndAlarm(ctx)
        cancelSleepStartAlarm(ctx)
        Prefs.oneOffWorkSec = 0L
        Prefs.longBreak = false
        IslandNotifier.cancelPrompt(ctx)
        IslandNotifier.cancelMorning(ctx)
        Prefs.running = false
        Prefs.phase = PHASE_WORK
        Prefs.accumulatedSec = 0L
        Prefs.lastTickMs = 0L
        Prefs.round = 1
        cancelAlarm(ctx)
        IslandNotifier.cancel(ctx)
        TimerService.stop(ctx)
        TimerTileService.refresh(ctx)
    }

    /** 是否处于「暂停N分钟」状态（beta.12） */
    fun isPausedFor(): Boolean = Prefs.pausedUntilWallMs > System.currentTimeMillis()

    /** 暂停剩余分钟数（向上取整，未暂停返回 0） */
    fun pauseRemainingMinutes(): Long {
        val remainMs = Prefs.pausedUntilWallMs - System.currentTimeMillis()
        return if (remainMs > 0) (remainMs + 59_999L) / 60_000L else 0L
    }

    /**
     * 暂停计时 minutes 分钟后自动恢复（beta.12）。
     * 休息阶段中暂停视为本次休息完成（进下一轮工作），避免恢复时岛状态悬空。
     * 暂停期间停前台服务省电，靠墙钟闹钟唤醒恢复（跨重启由 reconcile 重排）。
     */
    fun pauseFor(ctx: Context, minutes: Int) {
        settle(ctx)
        if (Prefs.phase == PHASE_REST) {
            Prefs.phase = PHASE_WORK
            Prefs.accumulatedSec = 0L
            Prefs.round += 1
        }
        Prefs.running = false
        Prefs.lastTickMs = 0L
        Prefs.pausedUntilWallMs = System.currentTimeMillis() + minutes.toLong() * 60_000L
        cancelAlarm(ctx)
        IslandNotifier.cancel(ctx)
        TimerService.stop(ctx)
        schedulePauseResume(ctx)
        TimerTileService.refresh(ctx)
    }

    /**
     * 暂停恢复（beta.15 改）：直接开始休息，不再恢复工作计时。
     * 暂停到期或用户点「立即开始休息」都走这里：进休息阶段并弹岛。
     */
    /** 主页/磁贴面板「进入休息」：未计时时直接开始休息（Liu 2026-12-12 定，未计时时停止按钮变进入休息） */
    fun enterRestNow(ctx: Context) {
        Prefs.sleepSuspended = false
        Prefs.sleepAwaitingStart = false
        cancelSleepEndAlarm(ctx)
        IslandNotifier.cancelMorning(ctx)
        IslandNotifier.cancelPrompt(ctx)
        resumeFromPause(ctx)
    }

    fun resumeFromPause(ctx: Context) {
        Prefs.pausedUntilWallMs = 0L
        cancelPauseAlarm(ctx)
        Prefs.oneOffWorkSec = 0L
        Prefs.phase = PHASE_REST
        Prefs.accumulatedSec = 0L
        Prefs.running = true
        Prefs.longBreak = isLongBreakRound()
        Prefs.lastTickMs = if (isInteractive(ctx)) SystemClock.elapsedRealtime() else 0L
        TimerService.start(ctx)
        IslandNotifier.showRest(ctx, restTargetSec())
        IslandNotifier.feedbackStart(ctx)
        schedule(ctx)
        TimerTileService.refresh(ctx)
    }

    /** 暂停恢复闹钟触发入口 */
    fun onPauseResume(ctx: Context) {
        if (Prefs.pausedUntilWallMs <= 0L) return
        if (System.currentTimeMillis() >= Prefs.pausedUntilWallMs) {
            resumeFromPause(ctx)
        } else {
            schedulePauseResume(ctx)
        }
    }

    private fun pausePendingIntent(ctx: Context): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_PAUSE_RESUME)
        return PendingIntent.getBroadcast(
            ctx, 1002, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedulePauseResume(ctx: Context) {
        val until = Prefs.pausedUntilWallMs
        if (until <= 0L) return
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pausePendingIntent(ctx)
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        try {
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, until, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, until, pi)
            }
        } catch (e: SecurityException) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, until, pi)
            } catch (e2: Exception) {
            }
        }
    }

    fun cancelPauseAlarm(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pausePendingIntent(ctx))
    }

    /** 排下一次里程碑闹钟（仅亮屏且运行中） */
    fun schedule(ctx: Context) {
        cancelAlarm(ctx)
        if (!Prefs.running) return
        if (!isInteractive(ctx)) return
        if (Prefs.lastTickMs <= 0L) Prefs.lastTickMs = SystemClock.elapsedRealtime()
        val remain = remainingSec(ctx)
        val triggerAtElapsed = SystemClock.elapsedRealtime() + remain * 1000L
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmPendingIntent(ctx)
        // 1.1-beta 重编4：里程碑改走 setAlarmClock——HyperOS 冻结后台应用时会推迟
        // setExactAndAllowWhileIdle 的投递（前台服务 30 秒检查也一起冻住），导致回应用时
        // 直接跳进满时长休息；闹钟时钟闹钟会被系统当作用户闹钟正常投递。代价：计时运行期间
        // 状态栏会出现一个小闹钟图标（点它打开应用）。注意 AlarmClockInfo 用墙钟时间，
        // 不能用 elapsedRealtime。
        try {
            val showPi = PendingIntent.getActivity(
                ctx, 1005, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAtWall = System.currentTimeMillis() + remain * 1000L
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtWall, showPi), pi)
            return
        } catch (e: Exception) {
            // 闹钟时钟不可用时回退精确闹钟
        }
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        try {
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAtElapsed, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAtElapsed, pi)
            }
        } catch (e: SecurityException) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAtElapsed, pi)
            } catch (e2: Exception) {
            }
        }
    }

    private fun alarmPendingIntent(ctx: Context): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_ALARM)
        return PendingIntent.getBroadcast(
            ctx, 1001, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancelAlarm(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(alarmPendingIntent(ctx))
    }

    /**
     * 里程碑检查：闹钟与前台服务兜底共用。防重复推进：
     * 推进后 accumulatedSec 清零，第二次调用不会再次满足条件。
     * @param fromAlarm true 时允许 1 秒取整误差（闹钟按 remain 整秒排定）。
     */
    fun checkMilestone(ctx: Context, source: String, fromAlarm: Boolean = false) {
        if (!Prefs.running) return
        // 询问等点选时计时冻结，里程碑检查不推进也不重排
        if (Prefs.promptPending) return
        freezeIfMissedOff(ctx)
        // 迟到信号：结算前量一下离上次计时点过去了多久（正常 30 秒检查/精确闹钟只有几秒；
        // 应用被冻结/杀掉后回来会是几分钟到几小时），用于迟到推进锚定真实里程碑时刻
        val nowMs = SystemClock.elapsedRealtime()
        val gapSec = if (Prefs.lastTickMs > 0L) (nowMs - Prefs.lastTickMs) / 1000L else 0L
        val trueElapsed = Prefs.accumulatedSec + gapSec
        settle(ctx)
        val target = targetSec()
        val elapsed = elapsedSec(ctx)
        val threshold = if (fromAlarm) target - 1 else target
        val lateOverdue = if (Prefs.phase == PHASE_WORK && gapSec > 120L) (trueElapsed - target).coerceAtLeast(0L) else 0L
        if (elapsed >= threshold || lateOverdue > 0L) {
            advance(ctx, lateOverdue)
        } else if (fromAlarm) {
            schedule(ctx)
        }
    }

    /** 闹钟触发入口 */
    fun onAlarm(ctx: Context) {
        checkMilestone(ctx, "alarm", fromAlarm = true)
    }

    /**
     * @param lateOverdueSec 迟到推进：应用被冻结/杀掉后回来，真实里程碑时刻已过这么多秒
     * （0 表示正常推进）。迟到时按真实时刻锚定，不再从满时长重开休息。
     */
    private fun advance(ctx: Context, lateOverdueSec: Long = 0L) {
        if (Prefs.phase == PHASE_WORK) {
            val restT = restTargetSec()
            val target = targetSec()
            if (lateOverdueSec > 0L) {
                if (lateOverdueSec >= target + restT) {
                    // 错过一整轮以上：干净重开下一轮工作，不弹休息
                    Prefs.phase = PHASE_WORK
                    Prefs.accumulatedSec = 0L
                    Prefs.oneOffWorkSec = 0L
                    Prefs.longBreak = false
                    Prefs.round += 1
                    Prefs.lastTickMs = SystemClock.elapsedRealtime()
                    schedule(ctx)
                    return
                }
                if (lateOverdueSec >= restT) {
                    // 休息已在冻结期间过完：跳过本次休息，进下一轮工作，余量计入新一轮
                    Prefs.phase = PHASE_WORK
                    Prefs.oneOffWorkSec = 0L
                    Prefs.longBreak = false
                    Prefs.round += 1
                    val nextTarget = targetSec()
                    Prefs.accumulatedSec = (lateOverdueSec - restT).coerceIn(0L, (nextTarget - 1L).coerceAtLeast(0L))
                    Prefs.lastTickMs = SystemClock.elapsedRealtime()
                    schedule(ctx)
                    return
                }
                // 休息还没过完：进休息，但把开始时刻往前拨 lateOverdueSec，倒计时显示真实剩余
                Prefs.phase = PHASE_REST
                Prefs.accumulatedSec = 0L
                Prefs.oneOffWorkSec = 0L
                Prefs.longBreak = isLongBreakRound()
                Prefs.lastTickMs = SystemClock.elapsedRealtime() - lateOverdueSec * 1000L
                IslandNotifier.showRest(ctx, restTargetSec())
                IslandNotifier.feedbackStart(ctx)
                schedule(ctx)
                return
            }
            Prefs.phase = PHASE_REST
            Prefs.accumulatedSec = 0L
            Prefs.oneOffWorkSec = 0L // 一次性时长只作用本轮，下一轮恢复自定义时长
            Prefs.longBreak = isLongBreakRound()
            Prefs.lastTickMs = SystemClock.elapsedRealtime()
            IslandNotifier.showRest(ctx, restTargetSec())
            IslandNotifier.feedbackStart(ctx)
            schedule(ctx)
        } else {
            Prefs.phase = PHASE_WORK
            Prefs.accumulatedSec = 0L
            Prefs.longBreak = false
            Prefs.round += 1
            Prefs.lastTickMs = SystemClock.elapsedRealtime()
            IslandNotifier.cancel(ctx)
            IslandNotifier.feedbackEnd(ctx)
            schedule(ctx)
        }
    }

    // ---- 睡眠时段（1.0-beta）----
    /** 墙钟毫秒对应的当天分钟数（0–1439） */
    private fun minutesOfDay(nowMs: Long): Int {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = nowMs
        return cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
    }

    /** 当前是否在睡眠时段内（支持跨午夜，如 23:00–07:00） */
    fun isInSleepWindow(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!Prefs.sleepEnabled) return false
        val start = Prefs.sleepStartMin
        val end = Prefs.sleepEndMin
        if (start == end) return false
        val t = minutesOfDay(nowMs)
        return if (start < end) t in start until end else t >= start || t < end
    }

    /** 下一次睡眠结束时刻（墙钟毫秒） */
    private fun nextSleepEndMs(fromMs: Long): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = fromMs
        cal.set(java.util.Calendar.HOUR_OF_DAY, Prefs.sleepEndMin / 60)
        cal.set(java.util.Calendar.MINUTE, Prefs.sleepEndMin % 60)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= fromMs) cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    /** 最近一次睡眠结束时刻（墙钟毫秒，用于问候去重键） */
    private fun mostRecentSleepEndMs(nowMs: Long): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = nowMs
        cal.set(java.util.Calendar.HOUR_OF_DAY, Prefs.sleepEndMin / 60)
        cal.set(java.util.Calendar.MINUTE, Prefs.sleepEndMin % 60)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        if (cal.timeInMillis > nowMs) cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
        return cal.timeInMillis
    }

    private fun sleepEndDateKey(endMs: Long): String =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            .format(java.util.Date(endMs))

    private fun sleepEndPendingIntent(ctx: Context): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_SLEEP_END)
        return PendingIntent.getBroadcast(
            ctx, 1003, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleSleepEndAlarm(ctx: Context) {
        if (!Prefs.sleepEnabled) return
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = sleepEndPendingIntent(ctx)
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSleepEndMs(System.currentTimeMillis()), pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSleepEndMs(System.currentTimeMillis()), pi)
        } catch (e: SecurityException) {
            try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSleepEndMs(System.currentTimeMillis()), pi) } catch (e2: Exception) { }
        }
    }

    fun cancelSleepEndAlarm(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(sleepEndPendingIntent(ctx))
    }

    /** 下一次睡眠开始时刻（墙钟毫秒，取设置里的开始时间） */
    private fun nextSleepStartMs(fromMs: Long): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = fromMs
        cal.set(java.util.Calendar.HOUR_OF_DAY, Prefs.sleepStartMin / 60)
        cal.set(java.util.Calendar.MINUTE, Prefs.sleepStartMin % 60)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= fromMs) cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    private fun sleepStartPendingIntent(ctx: Context): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_SLEEP_START)
        return PendingIntent.getBroadcast(
            ctx, 1004, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleSleepStartAlarm(ctx: Context) {
        if (!Prefs.sleepEnabled) return
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = sleepStartPendingIntent(ctx)
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSleepStartMs(System.currentTimeMillis()), pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSleepStartMs(System.currentTimeMillis()), pi)
        } catch (e: SecurityException) {
            try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSleepStartMs(System.currentTimeMillis()), pi) } catch (e2: Exception) { }
        }
    }

    fun cancelSleepStartAlarm(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(sleepStartPendingIntent(ctx))
    }

    /** 睡眠起止闹钟一起排（开始闹钟负责到点停表，结束闹钟负责早上问候） */
    fun scheduleSleepAlarms(ctx: Context) {
        scheduleSleepStartAlarm(ctx)
        scheduleSleepEndAlarm(ctx)
    }

    /**
     * 睡眠开始闹钟触发（Liu 2026-12-09 确认的语义）：到时段开始时刻，
     * 无论亮屏还是息屏都直接停止计时、进入睡眠挂起。
     */
    fun onSleepStartAlarm(ctx: Context) {
        if (!Prefs.sleepEnabled) return
        if (!isInSleepWindow()) {
            scheduleSleepStartAlarm(ctx)
            return
        }
        if (Prefs.running) enterSleepSuspend(ctx)
    }

    /**
     * 进入睡眠挂起：结算并停掉一切计时（里程碑闹钟、岛、询问全取消），
     * 本轮状态清零（睡醒后是全新计时）；前台服务保留以便继续监听亮屏，
     * 通知文案切为睡眠态；同时排睡眠结束闹钟（进程被杀时兜底弹问候）。
     */
    fun enterSleepSuspend(ctx: Context, scheduleEndAlarm: Boolean = true) {
        settle(ctx)
        IslandNotifier.cancelPrompt(ctx)
        IslandNotifier.cancel(ctx)
        cancelAlarm(ctx)
        Prefs.running = false
        Prefs.phase = PHASE_WORK
        Prefs.accumulatedSec = 0L
        Prefs.lastTickMs = 0L
        Prefs.oneOffWorkSec = 0L
        Prefs.longBreak = false
        Prefs.round = 1
        Prefs.screenOffAtMs = SystemClock.elapsedRealtime()
        Prefs.sleepSuspended = true
        Prefs.sleepAwaitingStart = false
        Prefs.morningGreetedKey = ""
        if (scheduleEndAlarm) scheduleSleepEndAlarm(ctx)
        TimerService.start(ctx) // 刷新前台通知文案为睡眠态
        // 1.3-beta：进睡眠挂起 running 变 false，磁贴也要同步熄灭（之前漏了刷新）
        TimerTileService.refresh(ctx)
    }

    /** 睡眠结束：清挂起、进「睡后等开始」态，弹一次早上好通知（同天去重） */
    fun showMorningGreetingIfDue(ctx: Context) {
        if (!Prefs.sleepSuspended && !Prefs.sleepAwaitingStart) return
        if (Prefs.sleepEnabled && isInSleepWindow()) return
        val key = sleepEndDateKey(mostRecentSleepEndMs(System.currentTimeMillis()))
        Prefs.sleepSuspended = false
        Prefs.sleepAwaitingStart = true
        if (Prefs.morningGreetedKey == key) return
        Prefs.morningGreetedKey = key
        Prefs.greetingShownAtElapsedMs = SystemClock.elapsedRealtime()
        IslandNotifier.showMorningGreeting(ctx)
    }

    /** 睡眠结束闹钟触发：屏幕还亮着说明用户没睡，不挂起也不问候 */
    fun onSleepEndAlarm(ctx: Context) {
        if (!Prefs.sleepEnabled) return
        if (isInSleepWindow()) {
            scheduleSleepEndAlarm(ctx)
            return
        }
        // 睡前就已息屏、一路睡过时段边界：补进挂起（不再重排闹钟，本次已触发）
        if (Prefs.running && !isInteractive(ctx) && Prefs.screenOffAtMs > 0L) {
            enterSleepSuspend(ctx, scheduleEndAlarm = false)
        }
        showMorningGreetingIfDue(ctx)
        // 排好下一次时段开始闹钟，让每天到点停表能自己续上
        scheduleSleepStartAlarm(ctx)
    }

    /** 睡后全新开始：状态清零后开始第一轮工作计时 */
    fun startFresh(ctx: Context) {
        Prefs.pausedUntilWallMs = 0L
        cancelPauseAlarm(ctx)
        Prefs.sleepSuspended = false
        Prefs.sleepAwaitingStart = false
        cancelSleepEndAlarm(ctx)
        Prefs.phase = PHASE_WORK
        Prefs.accumulatedSec = 0L
        Prefs.oneOffWorkSec = 0L
        Prefs.longBreak = false
        Prefs.round = 1
        Prefs.lastTickMs = 0L
        start(ctx)
    }

    fun onScreenOff(ctx: Context) {
        // 睡眠时段内息屏：第一次进挂起，之后什么都不做
        if (Prefs.sleepEnabled && isInSleepWindow()) {
            if (Prefs.running) enterSleepSuspend(ctx)
            return
        }
        // 睡后等开始：只记息屏起点，不计时（下次亮屏按息屏时长询问）
        if (Prefs.sleepAwaitingStart) {
            Prefs.screenOffAtMs = SystemClock.elapsedRealtime()
            Prefs.lastTickMs = 0L
            return
        }
        if (!Prefs.running) return
        // 睡眠时段已开且计时在跑：即使时段开始前就息屏，也排好睡眠起止闹钟，
        // 否则闹钟永远不会排，早上问候不会来（Liu 2026-12-09 实测：只弹了「已息屏417分钟」）
        if (Prefs.sleepEnabled) scheduleSleepAlarms(ctx)
        settle(ctx)
        Prefs.lastTickMs = 0L
        Prefs.screenOffAtMs = SystemClock.elapsedRealtime()
        cancelAlarm(ctx)
    }

    fun onScreenOn(ctx: Context) {
        // 睡眠时段内亮屏：什么都不做，保持挂起
        if (Prefs.sleepEnabled && isInSleepWindow()) return
        // 睡后第一次亮屏：弹早上好问候，进等开始态（本次息屏不再另弹询问）
        if (Prefs.sleepSuspended) {
            showMorningGreetingIfDue(ctx)
            Prefs.screenOffAtMs = 0L
            Prefs.lastTickMs = 0L
            return
        }
        // 睡后等开始：问候之后的新息屏才按时长询问（问候前的那次息屏不算）
        if (Prefs.sleepAwaitingStart) {
            val offAt = Prefs.screenOffAtMs
            Prefs.screenOffAtMs = 0L
            // 问候是 07:00 闹钟发的、躺在通知栏里：本次亮屏结束的是问候前的那次息屏，
            // 说明这是 07:00 后第一次亮屏，重新弹一次问候，让它弹出来而不是只躺在栏里
            if (offAt > 0L && Prefs.greetingShownAtElapsedMs > 0L && offAt < Prefs.greetingShownAtElapsedMs) {
                IslandNotifier.cancelMorning(ctx)
                IslandNotifier.showMorningGreeting(ctx)
                Prefs.greetingShownAtElapsedMs = SystemClock.elapsedRealtime()
                return
            }
            // 息屏起点在问候弹出之后（同为 elapsedRealtime 时钟），且超过阈值才询问
            if (offAt >= Prefs.greetingShownAtElapsedMs && Prefs.greetingShownAtElapsedMs > 0L) {
                val offSec = (SystemClock.elapsedRealtime() - offAt) / 1000L
                if (offSec >= Prefs.longOffThresholdMin.toLong() * 60L) {
                    IslandNotifier.showLongOffPrompt(ctx, (offSec + 59L) / 60L)
                    return
                }
            }
            return
        }
        if (!Prefs.running) return
        val offAt = Prefs.screenOffAtMs
        Prefs.screenOffAtMs = 0L
        // 0.9.9-beta：询问还在等点选时，再亮屏也不恢复计时——重弹询问等用户选
        if (Prefs.promptPending) {
            val offSec = if (offAt > 0L) (SystemClock.elapsedRealtime() - offAt) / 1000L else 0L
            val minutes = maxOf(Prefs.promptOffMinutes, if (offSec > 0L) (offSec + 59L) / 60L else 0L).coerceAtLeast(1L)
            IslandNotifier.showLongOffPrompt(ctx, minutes)
            return
        }
        if (Prefs.phase == PHASE_REST && offAt > 0L) {
            val offSec = (SystemClock.elapsedRealtime() - offAt) / 1000L
            if (offSec >= restTargetSec()) {
                Prefs.phase = PHASE_WORK
                Prefs.accumulatedSec = 0L
                Prefs.longBreak = false
                Prefs.round += 1
                IslandNotifier.cancel(ctx)
                IslandNotifier.feedbackEnd(ctx)
            }
        }
        // 0.9.2-beta：工作阶段息屏过久（≥阈值）且已有累计时弹岛询问，
        // 先不恢复计时，等用户选继续/重新计时或 15 秒超时默认继续
        if (Prefs.phase == PHASE_WORK && offAt > 0L && Prefs.longOffPrompt && Prefs.accumulatedSec > 0L) {
            val offSec = (SystemClock.elapsedRealtime() - offAt) / 1000L
            if (offSec >= Prefs.longOffThresholdMin.toLong() * 60L) {
                IslandNotifier.showLongOffPrompt(ctx, (offSec + 59L) / 60L)
                return
            }
        }
        Prefs.lastTickMs = SystemClock.elapsedRealtime()
        schedule(ctx)
    }

    /** 息屏询问：继续计时（用户点选或超时默认） */
    fun continueAfterLongOff(ctx: Context) {
        IslandNotifier.cancelPrompt(ctx)
        // 睡后等开始态：之前没在计时，「继续」即全新开始计时
        if (Prefs.sleepAwaitingStart) {
            Prefs.sleepAwaitingStart = false
            startFresh(ctx)
            return
        }
        if (!Prefs.running) return
        if (isInteractive(ctx)) {
            Prefs.lastTickMs = SystemClock.elapsedRealtime()
            schedule(ctx)
        }
        // 息屏中则保持冻结，下次亮屏再按息屏时长重新判断
    }

    /** 息屏询问：重新计时（清零本轮累计，轮次不变） */
    fun restartAfterLongOff(ctx: Context) {
        IslandNotifier.cancelPrompt(ctx)
        // 睡后等开始态：之前没在计时，「重新」也是全新开始计时
        if (Prefs.sleepAwaitingStart) {
            Prefs.sleepAwaitingStart = false
            startFresh(ctx)
            return
        }
        if (!Prefs.running) return
        Prefs.accumulatedSec = 0L
        if (isInteractive(ctx)) {
            Prefs.lastTickMs = SystemClock.elapsedRealtime()
            schedule(ctx)
        }
    }

    /** 息屏询问：进入休息（用户点选）——直接开始休息，本轮计时清零 */
    fun restAfterLongOff(ctx: Context) {
        IslandNotifier.cancelPrompt(ctx)
        // 睡后等开始态：直接进休息（全新一轮）
        if (Prefs.sleepAwaitingStart) {
            Prefs.sleepAwaitingStart = false
            resumeFromPause(ctx)
            return
        }
        if (!Prefs.running) return
        resumeFromPause(ctx)
    }

    /** 时长设置变更后实时生效：重算剩余，已超新目标则立即推进 */
    fun onDurationChanged(ctx: Context) {
        if (!Prefs.running) return
        if (Prefs.promptPending) return
        settle(ctx)
        if (elapsedSec(ctx) >= targetSec()) {
            advance(ctx)
        } else {
            schedule(ctx)
        }
    }

    /**
     * 开机/重开/划卡/时间变更后统一重算，带自愈：
     * running 且亮屏但 lastTickMs==0（SCREEN_ON 丢失）时重置并重排。
     * @param startService 服务自身调用时传 false，避免 onStartCommand→reconcile→start 循环。
     * 1.3-beta：重算完统一刷新控制中心磁贴——重启后系统可能拿缓存的旧状态显示磁贴
     * （计时没在跑却显示打开，Liu 2026-12-11 实测），reconcile 是开机必经之路，
     * 在这里强制磁贴重读真实状态；各提前返回的分支也一并覆盖。
     */
    fun reconcile(ctx: Context, startService: Boolean = true) {
        reconcileInternal(ctx, startService)
        TimerTileService.refresh(ctx)
    }

    private fun reconcileInternal(ctx: Context, startService: Boolean) {
        // beta.12: 暂停N分钟状态优先处理（到期恢复/未到期重排闹钟），不启动计时
        if (Prefs.pausedUntilWallMs > 0L) {
            if (System.currentTimeMillis() >= Prefs.pausedUntilWallMs) {
                resumeFromPause(ctx)
            } else {
                schedulePauseResume(ctx)
            }
            return
        }
        if (!Prefs.running) return
        // 0.9.9-beta：询问等点选时保持冻结，不自愈、不推进
        if (Prefs.promptPending) return
        // 1.0-beta：睡眠挂起中不恢复计时；时段内息屏时不自愈
        if (Prefs.sleepSuspended) return
        // 计时在跑：补排睡眠起止闹钟（兜底，闹钟丢了也能在下次 reconcile 时补回来）
        if (Prefs.sleepEnabled) scheduleSleepAlarms(ctx)
        if (Prefs.sleepEnabled && isInSleepWindow() && !isInteractive(ctx)) return
        freezeIfMissedOff(ctx)
        if (isInteractive(ctx) && Prefs.lastTickMs <= 0L) {
            // 1.1-beta 重编6：亮屏回来才发现之前息屏过——SCREEN_OFF/ON 广播在冻结/被杀时
            // 都丢了，息屏时间是里程碑闹钟（setAlarmClock）在冻结期间补记的。
            // 原来这里直接清掉 screenOffAtMs，询问永远弹不出来（Liu 2026-12-09 午睡实测：
            // 平板实时收到广播、弹了正确的息屏时长询问；手机充上电自然灭屏、没弹）。
            // 先按 onScreenOn 的规则判断要不要弹询问，再清掉记录；弹了就直接返回，等用户选。
            val offAt = Prefs.screenOffAtMs
            Prefs.lastTickMs = SystemClock.elapsedRealtime()
            Prefs.screenOffAtMs = 0L
            if (Prefs.phase == PHASE_WORK && offAt > 0L && Prefs.longOffPrompt && Prefs.accumulatedSec > 0L) {
                val offSec = (SystemClock.elapsedRealtime() - offAt) / 1000L
                if (offSec >= Prefs.longOffThresholdMin.toLong() * 60L) {
                    IslandNotifier.showLongOffPrompt(ctx, (offSec + 59L) / 60L)
                    return
                }
            }
        }
        // 迟到信号（同 checkMilestone）：应用被冻结/杀掉后回来，量一下离上次计时点过了多久
        val nowMs = SystemClock.elapsedRealtime()
        val gapSec = if (Prefs.lastTickMs > 0L) (nowMs - Prefs.lastTickMs) / 1000L else 0L
        val trueElapsed = Prefs.accumulatedSec + gapSec
        settle(ctx)
        val lateOverdue = if (Prefs.phase == PHASE_WORK && gapSec > 120L) (trueElapsed - targetSec()).coerceAtLeast(0L) else 0L
        if (elapsedSec(ctx) >= targetSec() || lateOverdue > 0L) {
            advance(ctx, lateOverdue)
            return
        }
        if (startService) TimerService.start(ctx)
        schedule(ctx)
    }
}
