package com.charles.a2el

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Prefs.init(context)
        if (intent.action == TimerEngine.ACTION_PAUSE_RESUME) {
            TimerEngine.onPauseResume(context)
        } else if (intent.action == TimerEngine.ACTION_SLEEP_END) {
            TimerEngine.onSleepEndAlarm(context)
        } else if (intent.action == TimerEngine.ACTION_SLEEP_START) {
            TimerEngine.onSleepStartAlarm(context)
        } else {
            TimerEngine.onAlarm(context)
        }
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Prefs.init(context)
        if (intent.action == IslandNotifier.ACTION_TEST_CANCEL) {
            // 测试岛自动取消；若正处于真实休息阶段则不误清
            if (!(Prefs.running && Prefs.phase == TimerEngine.PHASE_REST)) {
                IslandNotifier.cancel(context)
            }
            return
        }
        if (intent.action == IslandNotifier.ACTION_LONG_OFF_CONTINUE ||
            intent.action == IslandNotifier.ACTION_LONG_OFF_TIMEOUT) {
            TimerEngine.continueAfterLongOff(context)
            return
        }
        if (intent.action == IslandNotifier.ACTION_LONG_OFF_RESTART) {
            TimerEngine.restartAfterLongOff(context)
            return
        }
        if (intent.action == IslandNotifier.ACTION_LONG_OFF_REST) {
            TimerEngine.restAfterLongOff(context)
            return
        }
        if (intent.action == IslandNotifier.ACTION_MORNING_TIMEOUT) {
            // 早上好 60 秒无操作：自动重新开始（与息屏询问超时自动继续同规则，Liu 2026-12-12 定）
            if (Prefs.sleepAwaitingStart) {
                IslandNotifier.cancelMorning(context)
                Prefs.sleepAwaitingStart = false
                TimerEngine.startFresh(context)
            }
            return
        }
        if (intent.action == IslandNotifier.ACTION_MORNING_START) {
            // 早上好通知：开始计时（全新一轮）
            IslandNotifier.cancelMorning(context)
            Prefs.sleepAwaitingStart = false
            TimerEngine.startFresh(context)
            return
        }
        if (intent.action == IslandNotifier.ACTION_PAUSE_FOR) {
            // 暂停N分钟（beta.12）：岛并列按钮触发，时长用主页可调的 Prefs.pauseMinutes
            TimerEngine.pauseFor(context, Prefs.pauseMinutes)
            return
        }
        if (intent.action == IslandNotifier.ACTION_SKIP_REST) {
            // 跳过休息：直接进下一轮工作
            Prefs.phase = TimerEngine.PHASE_WORK
            Prefs.accumulatedSec = 0L
            Prefs.round += 1
            Prefs.lastTickMs = android.os.SystemClock.elapsedRealtime()
            IslandNotifier.cancel(context)
            TimerEngine.schedule(context)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Prefs.init(context)
        // beta.8 开机自动开始：仅当 root 增强与开机自启开关都开时（设置页已做门控），
        // BOOT_COMPLETED 后直接开始计时（start 对已运行状态是恢复语义，不清累计）。
        // 不在开机时再跑 su 检测：root 可用性在开启增强时已检测，开机弹授权框反而会卡住广播。
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && Prefs.rootEnhance && Prefs.bootAutoStart &&
            Prefs.pausedUntilWallMs <= 0L) {
            TimerEngine.start(context)
        } else {
            TimerEngine.reconcile(context)
        }
        // 1.3-beta：重启后控制中心磁贴可能显示缓存的旧状态（计时没在跑却显示打开），
        // 开机后强制磁贴重读真实状态
        TimerTileService.refresh(context)
    }
}
