package com.charles.a2el

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import org.json.JSONObject
import java.io.File

/**
 * 一条通知、同一 ID 的三层适配：
 * 1) HyperOS：extras 写 miui.focus.param（param_v2 模板）+ miui.focus.pics + miui.focus.actions，
 *    系统呈现超级岛/焦点通知；字段依据小米超级岛开发指南（阿里云 EMAS 转载的官方模板示例核对，
 *    2026-11-26 查阅）与 HyperIsland 模板的 textInfo 键名核对。
 * 2) 通用安卓 Android 16+：Live Update（ProgressStyle + setRequestPromotedOngoing，
 *    运行时检查 canPostPromotedNotifications）；HyperOS 3.1+ 超级岛即基于此原生路线，
 *    未经小米开发者平台注册/证书白名单的应用只能走此路线（beta.13 查证官方流程）。
 *    beta.11/12 的自定义视图路线已被真机证伪：HyperOS 岛/焦点渲染绕过自定义视图，
 *    只剩 baseInfo 两行，图标与按钮全丢，故 beta.13 恢复本层。
 * 3) 回退：标准通知。
 * 岛只在休息提醒时弹出，休息结束 cancel。
 *
 * beta.3 修复：三层文案统一使用自定义提示语（标准通知 title / baseInfo / 岛 textInfo 同源），
 * emoji 选择生成 emoji 位图作岛图（beta.9 起不再拼进标题，改走左侧图标位），纯文字选择不带岛图；

 * 进程被杀后闹钟仍能清掉测试岛（真实休息阶段不误清，见 ActionReceiver）。
 *
 * beta.6（Pad 真机截图）：展开卡实际为左小图标+两行字+进度线+跳过按钮，右侧曾出现自定义图标。
 * 根因：setLargeIcon 与 bigIslandArea B 区 picInfo 都会在右侧渲染；小图标用全彩 PNG 只取 alpha 染成黑方块。
 * 修复：去掉 largeIcon 与 B 区/小岛顶层 picInfo，自定义图标只进左侧 pic 槽位；小图标改单色剪影
 * ic_stat_eye（圆环+右上星）并设通知色青绿；通知文案为标题+「看向 6 米外 · 剩余 0:XX」两行。
 */
object IslandNotifier {
    const val CHANNEL_ID = "a2el_rest"
    const val NOTIF_ID = 202020
    const val ACTION_SKIP_REST = "com.charles.a2el.SKIP_REST"
    const val ACTION_PAUSE_FOR = "com.charles.a2el.PAUSE_FOR"
    const val ACTION_OPEN = "com.charles.a2el.OPEN"
    const val ACTION_TEST_CANCEL = "com.charles.a2el.TEST_CANCEL"
    const val ACTION_LONG_OFF_CONTINUE = "com.charles.a2el.LONG_OFF_CONTINUE"
    const val ACTION_LONG_OFF_RESTART = "com.charles.a2el.LONG_OFF_RESTART"
    const val ACTION_LONG_OFF_REST = "com.charles.a2el.LONG_OFF_REST"
    const val ACTION_LONG_OFF_TIMEOUT = "com.charles.a2el.LONG_OFF_TIMEOUT"
    const val PROMPT_NOTIF_ID = 202022
    const val ACTION_MORNING_START = "com.charles.a2el.MORNING_START"
    const val ACTION_MORNING_TIMEOUT = "com.charles.a2el.MORNING_TIMEOUT"
    const val MORNING_NOTIF_ID = 202023

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val l = Strings.current(ctx)
            val ch = NotificationChannel(CHANNEL_ID, l.notifChannelName, NotificationManager.IMPORTANCE_HIGH)
            ch.description = l.notifChannelDesc
            nm.createNotificationChannel(ch)
        }
    }

    /** 相册自定义岛图标文件（内部存储，选图时已裁正方形压缩） */
    fun galleryIconFile(ctx: Context): File = File(ctx.filesDir, "island_icon.png")

    /**
     * 当前自定义标题（beta.9）：只用提示语本身，不再把 emoji 拼进标题——
     * 真机反馈自定义图标应只显示在展开卡左侧图标位，不要出现在提示语前面。
     * 自定义图标走岛 pic 左侧槽位（见 islandIcon）；小图标统一单色眼睛（beta.10）。
     */
    fun displayTitle(): String = Prefs.islandPrompt.ifBlank { Strings.defaultPrompt() }

    /**
     * 长提示语滚动（0.9.5-beta 重编）：系统胶囊不支持跑马灯，借休息期间每秒重发
     * 按码点轮转标题实现滚动；短提示语不轮转。
     */
    fun scrollingTitle(progressSec: Long): String {
        val title = displayTitle()
        val count = title.codePointCount(0, title.length)
        if (count <= 8) return title
        val offset = (progressSec % count).toInt()
        if (offset == 0) return title
        val idx = title.offsetByCodePoints(0, offset)
        return title.substring(idx) + " · " + title.substring(0, idx)
    }

    /** 码点显示宽度估算：全角=2，半角=1 */
    private fun cpWidth(cp: Int): Int = when {
        cp >= 0x1100 && (
            cp <= 0x115F || cp == 0x2329 || cp == 0x232A ||
                (cp in 0x2E80..0x303E) || (cp in 0x3040..0xA4CF) ||
                (cp in 0xAC00..0xD7A3) || (cp in 0xF900..0xFAFF) ||
                (cp in 0xFE10..0xFE19) || (cp in 0xFE30..0xFE6F) ||
                (cp in 0xFF00..0xFF60) || (cp in 0xFFE0..0xFFE6) ||
                (cp in 0x1F300..0x1FAFF) || (cp in 0x20000..0x3FFFD)
            ) -> 2
        else -> 1
    }

    /**
     * 胶囊专用滚动窗（0.9.5-beta 重编3 定宽）：按显示宽度取字凑满 12 单位，
     * 窗口宽度恒定、胶囊长度不跳；逐秒滑动一位。展开态仍用完整标题。
     */
    fun capsuleText(progressSec: Long): String {
        val title = displayTitle()
        val cps = mutableListOf<Int>()
        var i = 0
        while (i < title.length) {
            val cp = title.codePointAt(i)
            cps.add(cp)
            i += Character.charCount(cp)
        }
        if (cps.sumOf { cpWidth(it) } <= 12) return title
        // 最后一个能凑满窗口的起始位（不回绕，只完整滚一遍后停在末尾）
        var maxStart = 0
        for (s in cps.indices) {
            var w = 0
            for (j in s until cps.size) {
                if (w + cpWidth(cps[j]) > 12) break
                w += cpWidth(cps[j])
            }
            if (w >= 10) maxStart = s
        }
        // 每秒向左滑 2 个字符（Liu 2026-12-12 定）：英文长提示语 20 秒休息内能滚完
        val offset = minOf(progressSec.toInt() * 2, maxStart)
        val sb = StringBuilder()
        var width = 0
        for (j in offset until cps.size) {
            val w = cpWidth(cps[j])
            if (width + w > 12) break
            sb.appendCodePoint(cps[j])
            width += w
        }
        return sb.toString()
    }

    /** 把 emoji 画成 192px 位图（青绿圆底 + emoji 居中），用作岛图 */
    fun emojiBitmap(emoji: String): Bitmap? {
        return try {
            val size = 192
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF27897A.toInt() }
            canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 110f
                textAlign = Paint.Align.CENTER
            }
            val fm = paint.fontMetrics
            val baseline = size / 2f - (fm.ascent + fm.descent) / 2f
            canvas.drawText(emoji.ifBlank { "👀" }, size / 2f, baseline, paint)
            bmp
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 岛图标（可空）：
     * 0 默认眼睛资源；1 emoji 位图；2 纯文字返回 null（不带岛图）；3 相册位图（失败回退默认）。
     */
    fun islandIcon(ctx: Context): Icon? {
        return when (Prefs.islandIconChoice) {
            1 -> emojiBitmap(Prefs.islandEmoji.trim())?.let { Icon.createWithBitmap(it) }
                ?: Icon.createWithResource(ctx, R.drawable.ic_island_eye)
            2 -> null
            3 -> {
                try {
                    val f = galleryIconFile(ctx)
                    if (f.exists()) {
                        val bmp = BitmapFactory.decodeFile(f.absolutePath)
                        if (bmp != null) return Icon.createWithBitmap(bmp)
                    }
                } catch (e: Exception) {
                }
                Icon.createWithResource(ctx, R.drawable.ic_island_eye)
            }
            else -> Icon.createWithResource(ctx, R.drawable.ic_island_eye)
        }
    }

    /** 全屏悬浮卡图标位图（1.0.1）：与岛图标同源；纯文字选择返回 null */
    fun overlayIconBitmap(ctx: Context): Bitmap? {
        return try {
            when (Prefs.islandIconChoice) {
                1 -> emojiBitmap(Prefs.islandEmoji.trim())
                2 -> null
                3 -> {
                    val f = galleryIconFile(ctx)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)
                    else BitmapFactory.decodeResource(ctx.resources, R.drawable.ic_island_eye)
                }
                else -> BitmapFactory.decodeResource(ctx.resources, R.drawable.ic_island_eye)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun iconSourceName(): String = when (Prefs.islandIconChoice) {
        1 -> "emoji-bitmap"
        2 -> "text-only"
        3 -> "gallery"
        else -> "default-eye"
    }

    fun showRest(ctx: Context, restTotalSec: Long, progressSec: Long = 0L, overlayForce: Boolean = false) {
        ensureChannel(ctx)
        val l = Strings.current(ctx)
        // 0.9.7-beta：长休息时标题前缀「长休息」，胶囊窗口同样以前缀开头（只滚一遍）
        val title = if (Prefs.longBreak) "${l.longBreakTitle} · ${scrollingTitle(progressSec)}" else scrollingTitle(progressSec)
        val capsule = if (Prefs.longBreak) "${l.longBreakTitle} · ${capsuleText(progressSec)}" else capsuleText(progressSec)
        // beta.16 重编3: 内容行带小倒计时「剩余 0:XX」（每秒由 updateProgress 重发推进），
        // 不用 MetricStyle 大倒计时；预览同源显示同一行
        val remainSec = (restTotalSec - progressSec).coerceAtLeast(0L)
        val text = l.restContent(l.restTip(Prefs.round), remainSec)
        val icon = islandIcon(ctx)

        val openIntent = Intent(ctx, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(
            ctx, 2001, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val skipIntent = Intent(ctx, ActionReceiver::class.java).setAction(ACTION_SKIP_REST)
        val skipPi = PendingIntent.getBroadcast(
            ctx, 2002, skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // beta.12: 暂停N分钟并列按钮（时长用主页可调的 Prefs.pauseMinutes）
        val pauseIntent = Intent(ctx, ActionReceiver::class.java).setAction(ACTION_PAUSE_FOR)
        val pausePi = PendingIntent.getBroadcast(
            ctx, 2004, pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val pauseLabel = l.pauseForMin(Prefs.pauseMinutes)
        // beta.6: 小图标改单色眼睛剪影（旧全彩 PNG 只取 alpha 会染成黑方块，见真机截图左上角）；
        // 动作图标同样用单色资源，避免彩色图标出现在按钮/右侧位置
        val actionIcon = Icon.createWithResource(ctx, R.drawable.ic_stat_eye)

        // beta.13: 去掉自定义视图，恢复标准模板 + ProgressStyle 升格路线。
        // 真机证实（beta.11/12）：带自定义视图时 HyperOS 岛/焦点渲染只剩 baseInfo 两行，
        // 图标与按钮全丢；而 beta.10 以前的标准模板+ProgressStyle 能完整渲染
        // 图标芯片+进度线+按钮。小米超级岛大岛渲染需开发者平台注册+证书指纹白名单+
        // 场景审核（IT之家/EMAS 官方流程），未注册应用只能走 Android 16 Live Update
        // 原生路线（HyperOS 3.1+ 超级岛即基于此），miui.focus.param 保留待授予后生效。
        // beta.15 重编3: 小图标固定应用眼睛（展开左侧=应用图标、胶囊同为眼睛轮廓）；
        // 自定义彩色图在右侧大图标位，胶囊/展开左彩色需小米岛授予后经岛 pic 显示
        val builder = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_eye)
            .setColor(0xFF27897A.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            // 标准动作按钮（跳过休息+暂停N分钟并列）；岛模板走 bigIslandArea.actions 引用
            .addAction(Notification.Action.Builder(actionIcon, l.skipRest, skipPi).build())
            .addAction(Notification.Action.Builder(actionIcon, pauseLabel, pausePi).build())
        // 胶囊短文本用滚动窗（短窗逐秒滑动），供 Live Update 芯片取用
        if (Build.VERSION.SDK_INT >= 36) {
            try { builder.setShortCriticalText(capsule) } catch (e: Exception) { }
        }
        // beta.14: 彩色自定义图标放大图标位（展开态右侧渲染）。左侧位是系统单色芯片，
        // 未获小米超级岛授予时彩色图只能走右侧大图标位（Liu 2026-12-02 确认此方案）；
        // 纯文字选择 islandIcon 返回 null 则不设。岛 pic 槽位仍同源发送，授予后左侧生效。
        islandIcon(ctx)?.let { builder.setLargeIcon(it) }

        // ---- 层2：Android 16+ Live Update（HyperOS 3.1+ 超级岛原生路线）----
        var promoted = false
        if (Build.VERSION.SDK_INT >= 36) {
            try {
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.canPostPromotedNotifications()) {
                    // beta.16 重编4：不要大倒计时（MetricStyle 弃用），保右侧自定义图标；
                    // 段色全透明被 HyperOS 回退成系统主题色（粉条，Liu 实测），改 alpha=1 近透明试
                    val style = Notification.ProgressStyle()
                        .setProgress(0)
                        .setStyledByProgress(false)
                        .setProgressSegments(listOf(Notification.ProgressStyle.Segment(restTotalSec.toInt().coerceAtLeast(1)).setColor(0x01000000)))
                    builder.setStyle(style)
                    builder.setRequestPromotedOngoing(true)
                    promoted = true
                }
            } catch (e: Exception) {
                // 低版本/ROM 不支持则回退标准通知
            }
        }

        val notification = builder.build()

        // ---- 层1：HyperOS 超级岛/焦点通知 extras ----
        try {
            val picKey = "miui.focus.pic_imageText"
            val hasPic = icon != null
            val param = JSONObject().apply {
                put("param_v2", JSONObject().apply {
                    put("protocol", 1)
                    put("business", "eye_care")
                    put("enableFloat", true)
                    // beta.11: 按 EMAS 官方示例补 islandFirstFloat（首次出现即展开态）
                    put("islandFirstFloat", true)
                    put("updatable", true)
                    put("ticker", capsule)
                    if (hasPic) put("tickerPic", picKey)
                    put("aodTitle", title)
                    if (hasPic) put("aodPic", picKey)
                    put("param_island", JSONObject().apply {
                        put("islandProperty", 1)
                        put("bigIslandArea", JSONObject().apply {
                            // beta.6: 只保留 A 区（左图标+文字），去掉 B 区顶层 picInfo ——
                            // B 区 pic 会在展开卡右侧渲染（真机截图右上角的图标即来自此处/largeIcon）。
                            // textInfo 与通知 title/text、baseInfo 三处对齐为同两行
                            // （标题 / 看向 6 米外，放松 X 秒），与真机展开卡实际显示一致；
                            // frontTitle 与 useHighLight/showHighlightColor 两种键名都带上，兼容不同模板解析
                            put("imageTextInfoLeft", JSONObject().apply {
                                put("type", 1)
                                if (hasPic) {
                                    put("picInfo", JSONObject().apply {
                                        put("type", 1); put("pic", picKey)
                                    })
                                }
                                val textObj = JSONObject().apply {
                                    put("frontTitle", title)
                                    put("title", title)
                                    put("content", text)
                                    put("useHighLight", false)
                                    put("showHighlightColor", false)
                                }
                                put("textInfo", textObj)
                                // beta.11: EMAS 官方示例在此处用键名 miui.focus.paramtextInfo，
                                // 与 textInfo 双写同一对象，兼容不同模板解析
                                put("miui.focus.paramtextInfo", textObj)
                            })
                            // beta.12: 大岛底部并列按钮（跳过休息+暂停N分钟），引用 miui.focus.actions 字典
                            put("actions", org.json.JSONArray().apply {
                                put(JSONObject().apply { put("action", "miui.focus.action_skip") })
                                put(JSONObject().apply { put("action", "miui.focus.action_pause") })
                            })
                        })
                        // 小岛（胶囊态，beta.12 左右分侧）：A 区只放图标（左），B 区放提示语（右），
                        // 避免图标与提示语挤在同一侧（真机反馈胶囊态图标文字同侧观感怪）。
                        // 纯文字选择无图时 A 区为空，B 区文字仍显示。
                        put("smallIslandArea", JSONObject().apply {
                            put("imageTextInfoLeft", JSONObject().apply {
                                put("type", 1)
                                if (hasPic) {
                                    put("picInfo", JSONObject().apply {
                                        put("type", 1); put("pic", picKey)
                                    })
                                }
                            })
                            put("imageTextInfoRight", JSONObject().apply {
                                put("type", 2)
                                put("textInfo", JSONObject().apply {
                                    put("frontTitle", capsule)
                                    put("title", capsule)
                                })
                            })
                        })
                    })
                    put("baseInfo", JSONObject().apply {
                        put("title", title)
                        put("content", text)
                        put("colorTitle", "#27897A")
                        put("type", 2)
                    })
                })
            }
            if (hasPic) {
                val pics = Bundle()
                pics.putParcelable(picKey, icon)
                notification.extras.putBundle("miui.focus.pics", pics)
            }

            val actions = Bundle()
            actions.putParcelable(
                "miui.focus.action_skip",
                Notification.Action.Builder(
                    actionIcon, l.skipRest, skipPi
                ).build()
            )
            actions.putParcelable(
                "miui.focus.action_pause",
                Notification.Action.Builder(
                    actionIcon, pauseLabel, pausePi
                ).build()
            )
            notification.extras.putBundle("miui.focus.actions", actions)
            notification.extras.putString("miui.focus.param", param.toString())
            // beta.12: 全量参数日志，便于真机对照模板解析（展开态图标/按钮问题定位）
            // 参数摘要：方便与自定义页岛预览逐项对照（beta.6: 图标只在左侧，右侧无图标源）
        } catch (e: Exception) {
            // 非 HyperOS 设备忽略 extras，标准通知仍可显示
        }

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // 审计修复（1.0-beta）：通知权限被关时 notify 会抛 SecurityException，包一层不让调用方崩掉
        try { nm.notify(NOTIF_ID, notification) } catch (e: Exception) { }
        // 1.0.1 全屏悬浮提醒：与岛同步浮出/更新（每秒重发时只更新倒计时）
        OverlayReminder.showOrUpdate(ctx, remainSec, force = overlayForce)
    }

    /** beta.16 重编3: 休息小倒计时每秒更新（重发同 ID，内容行「剩余」走字） */
    fun updateProgress(ctx: Context) {
        if (!Prefs.running || Prefs.phase != TimerEngine.PHASE_REST) return
        val total = TimerEngine.restTargetSec()
        val elapsed = TimerEngine.elapsedSec(ctx).coerceIn(0L, total)
        showRest(ctx, total, elapsed)
    }

    /**
     * 测试弹岛（0.9-beta 起入口在自定义页）：先 cancel 再 show（避免同 ID 更新被系统吞掉重渲染），
     * 并用 AlarmManager 安排 restSeconds 后自动取消；若届时正处于真实休息阶段，接收端不会误清。
     */
    fun showTest(ctx: Context) {
        cancel(ctx)
        showRest(ctx, TimerEngine.restTargetSec(), overlayForce = true)
        feedbackStart(ctx)
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(ctx, ActionReceiver::class.java).setAction(ACTION_TEST_CANCEL)
            val pi = PendingIntent.getBroadcast(
                ctx, 2003, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + TimerEngine.restTargetSec() * 1000L,
                pi
            )
        } catch (e: Exception) { /* 自动取消失败不影响测试本身 */ }
    }

    /**
     * 息屏过久询问岛（0.9.2-beta）：亮屏时弹，问继续计时还是重新计时。
     * 15 秒不点自动按「继续」走（ACTION_LONG_OFF_TIMEOUT 闹钟）。
     */
    fun showLongOffPrompt(ctx: Context, offMinutes: Long) {
        ensureChannel(ctx)
        // 睡后问候若还在，询问弹出时一并收掉，避免两条通知并存
        cancelMorning(ctx)
        // 0.9.9-beta：记下询问等待态，供自愈/重算识别（不再靠 lastTickMs==0 猜）
        Prefs.promptPending = true
        Prefs.promptOffMinutes = offMinutes
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        fun actionPi(action: String, code: Int): PendingIntent {
            val intent = Intent(ctx, ActionReceiver::class.java).setAction(action)
            return PendingIntent.getBroadcast(ctx, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val openIntent = Intent(ctx, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(ctx, 2010, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val actionIcon = Icon.createWithResource(ctx, R.drawable.ic_stat_eye)
        val l = Strings.current(ctx)
        val title = l.screenOffMinutes(offMinutes)
        val content = l.screenOffQuestion()
        val builder = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_eye)
            .setColor(0xFF27897A.toInt())
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(actionIcon, l.continueTiming, actionPi(ACTION_LONG_OFF_CONTINUE, 2011)).build())
            .addAction(Notification.Action.Builder(actionIcon, l.restartTiming, actionPi(ACTION_LONG_OFF_RESTART, 2012)).build())
            .addAction(Notification.Action.Builder(actionIcon, l.restNow, actionPi(ACTION_LONG_OFF_REST, 2014)).build())
        // 0.9.6-beta：询问也走 Live Update（超级岛/焦点通知）——15 秒超时进度线 + 升格
        if (Build.VERSION.SDK_INT >= 36) {
            try {
                val nm2 = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm2.canPostPromotedNotifications()) {
                    builder.setStyle(
                        Notification.ProgressStyle()
                            .setProgress(0)
                            .setStyledByProgress(false)
                            .setProgressSegments(listOf(Notification.ProgressStyle.Segment(15).setColor(0x01000000)))
                    )
                    builder.setRequestPromotedOngoing(true)
                    builder.setShortCriticalText(title)
                }
            } catch (e: Exception) { /* 不支持则回退标准通知 */ }
        }
        val notif = builder.build()
        // HyperOS 超级岛/焦点通知 extras（与休息岛同模板形状）
        try {
            val icon = islandIcon(ctx)
            val picKey = "miui.focus.pic_imageText"
            val hasPic = icon != null
            val param = JSONObject().apply {
                put("param_v2", JSONObject().apply {
                    put("protocol", 1)
                    put("business", "eye_care")
                    put("enableFloat", true)
                    put("islandFirstFloat", true)
                    put("updatable", true)
                    put("ticker", title)
                    if (hasPic) put("tickerPic", picKey)
                    put("aodTitle", title)
                    if (hasPic) put("aodPic", picKey)
                    put("param_island", JSONObject().apply {
                        put("islandProperty", 1)
                        put("bigIslandArea", JSONObject().apply {
                            put("imageTextInfoLeft", JSONObject().apply {
                                put("type", 1)
                                if (hasPic) {
                                    put("picInfo", JSONObject().apply {
                                        put("type", 1); put("pic", picKey)
                                    })
                                }
                                val textObj = JSONObject().apply {
                                    put("frontTitle", title)
                                    put("title", title)
                                    put("content", content)
                                }
                                put("textInfo", textObj)
                                put("miui.focus.paramtextInfo", textObj)
                            })
                            put("actions", org.json.JSONArray().apply {
                                put(JSONObject().apply { put("action", "miui.focus.action_continue") })
                                put(JSONObject().apply { put("action", "miui.focus.action_restart") })
                                put(JSONObject().apply { put("action", "miui.focus.action_rest") })
                            })
                        })
                        put("smallIslandArea", JSONObject().apply {
                            put("imageTextInfoLeft", JSONObject().apply {
                                put("type", 1)
                                if (hasPic) {
                                    put("picInfo", JSONObject().apply {
                                        put("type", 1); put("pic", picKey)
                                    })
                                }
                            })
                            put("imageTextInfoRight", JSONObject().apply {
                                put("type", 2)
                                put("textInfo", JSONObject().apply {
                                    put("frontTitle", title)
                                    put("title", title)
                                })
                            })
                        })
                    })
                    put("baseInfo", JSONObject().apply {
                        put("title", title)
                        put("content", content)
                        put("colorTitle", "#27897A")
                        put("type", 2)
                    })
                })
            }
            if (hasPic) {
                val pics = Bundle()
                pics.putParcelable(picKey, icon)
                notif.extras.putBundle("miui.focus.pics", pics)
            }
            val actions = Bundle()
            actions.putParcelable(
                "miui.focus.action_continue",
                Notification.Action.Builder(actionIcon, l.continueTiming, actionPi(ACTION_LONG_OFF_CONTINUE, 2011)).build()
            )
            actions.putParcelable(
                "miui.focus.action_restart",
                Notification.Action.Builder(actionIcon, l.restartTiming, actionPi(ACTION_LONG_OFF_RESTART, 2012)).build()
            )
            actions.putParcelable(
                "miui.focus.action_rest",
                Notification.Action.Builder(actionIcon, l.restNow, actionPi(ACTION_LONG_OFF_REST, 2014)).build()
            )
            notif.extras.putBundle("miui.focus.actions", actions)
            notif.extras.putString("miui.focus.param", param.toString())
        } catch (e: Exception) { /* extras 失败不影响标准通知 */ }
        // 审计修复（1.0-beta）：通知权限被关时 notify 会抛 SecurityException
        try { nm.notify(PROMPT_NOTIF_ID, notif) } catch (e: Exception) { }
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 15_000L,
                actionPi(ACTION_LONG_OFF_TIMEOUT, 2013)
            )
        } catch (e: Exception) { /* 超时闹钟失败不影响询问本身 */ }
    }

    /**
     * 早上好问候（1.0-beta）：睡眠时段结束后的第一次亮屏弹出，问是否开始计时。
     * 两个按钮：开始计时 / 进入应用。
     * 1.0.1：与息屏询问同规则——亮屏弹出后 60 秒无操作自动重新开始（Liu 定 60 秒），
     * 不再一直挂着。息屏时由睡眠结束闹钟先发出的那条不带超时，第一次亮屏重发时才开始倒计时。
     * 与息屏询问同模板形状（焦点通知 + Live Update 升格 + 超级岛 extras）。
     */
    fun showMorningGreeting(ctx: Context) {
        ensureChannel(ctx)
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val l = Strings.current(ctx)
        val title = l.morningTitle
        val content = l.morningText
        val openIntent = Intent(ctx, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(ctx, 2017, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val startIntent = Intent(ctx, ActionReceiver::class.java).setAction(ACTION_MORNING_START)
        val startPi = PendingIntent.getBroadcast(ctx, 2016, startIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val actionIcon = Icon.createWithResource(ctx, R.drawable.ic_stat_eye)
        val builder = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_eye)
            .setColor(0xFF27897A.toInt())
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(actionIcon, l.morningStart, startPi).build())
            .addAction(Notification.Action.Builder(actionIcon, l.morningOpen, openPi).build())
        // 1.0.1：60 秒超时倒计时进度线（仅亮屏时；息屏先发的那条等亮屏重发再倒计时）
        val interactive = try {
            (ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).isInteractive
        } catch (e: Exception) { false }
        if (Build.VERSION.SDK_INT >= 36) {
            try {
                if (nm.canPostPromotedNotifications()) {
                    if (interactive) {
                        builder.setStyle(
                            Notification.ProgressStyle()
                                .setProgress(0)
                                .setStyledByProgress(false)
                                .setProgressSegments(listOf(Notification.ProgressStyle.Segment(60).setColor(0x01000000)))
                        )
                    }
                    builder.setRequestPromotedOngoing(true)
                    builder.setShortCriticalText(title)
                }
            } catch (e: Exception) { /* 不支持则回退标准通知 */ }
        }
        val notif = builder.build()
        try {
            val icon = islandIcon(ctx)
            val picKey = "miui.focus.pic_imageText"
            val hasPic = icon != null
            val param = JSONObject().apply {
                put("param_v2", JSONObject().apply {
                    put("protocol", 1)
                    put("business", "eye_care")
                    put("enableFloat", true)
                    put("islandFirstFloat", true)
                    put("updatable", true)
                    put("ticker", title)
                    if (hasPic) put("tickerPic", picKey)
                    put("aodTitle", title)
                    if (hasPic) put("aodPic", picKey)
                    put("param_island", JSONObject().apply {
                        put("islandProperty", 1)
                        put("bigIslandArea", JSONObject().apply {
                            put("imageTextInfoLeft", JSONObject().apply {
                                put("type", 1)
                                if (hasPic) {
                                    put("picInfo", JSONObject().apply {
                                        put("type", 1); put("pic", picKey)
                                    })
                                }
                                val textObj = JSONObject().apply {
                                    put("frontTitle", title)
                                    put("title", title)
                                    put("content", content)
                                }
                                put("textInfo", textObj)
                                put("miui.focus.paramtextInfo", textObj)
                            })
                            put("actions", org.json.JSONArray().apply {
                                put(JSONObject().apply { put("action", "miui.focus.action_morning_start") })
                                put(JSONObject().apply { put("action", "miui.focus.action_morning_open") })
                            })
                        })
                        put("smallIslandArea", JSONObject().apply {
                            put("imageTextInfoLeft", JSONObject().apply {
                                put("type", 1)
                                if (hasPic) {
                                    put("picInfo", JSONObject().apply {
                                        put("type", 1); put("pic", picKey)
                                    })
                                }
                            })
                            put("imageTextInfoRight", JSONObject().apply {
                                put("type", 2)
                                put("textInfo", JSONObject().apply {
                                    put("frontTitle", title)
                                    put("title", title)
                                })
                            })
                        })
                    })
                    put("baseInfo", JSONObject().apply {
                        put("title", title)
                        put("content", content)
                        put("colorTitle", "#27897A")
                        put("type", 2)
                    })
                })
            }
            if (hasPic) {
                val pics = Bundle()
                pics.putParcelable(picKey, icon)
                notif.extras.putBundle("miui.focus.pics", pics)
            }
            val actions = Bundle()
            actions.putParcelable(
                "miui.focus.action_morning_start",
                Notification.Action.Builder(actionIcon, l.morningStart, startPi).build()
            )
            actions.putParcelable(
                "miui.focus.action_morning_open",
                Notification.Action.Builder(actionIcon, l.morningOpen, openPi).build()
            )
            notif.extras.putBundle("miui.focus.actions", actions)
            notif.extras.putString("miui.focus.param", param.toString())
        } catch (e: Exception) { /* extras 失败不影响标准通知 */ }
        // 审计修复（1.0-beta）：通知权限被关时 notify 会抛 SecurityException，包一层不让接收器崩掉
        try { nm.notify(MORNING_NOTIF_ID, notif) } catch (e: Exception) { }
        if (interactive) {
            try {
                val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val timeoutIntent = Intent(ctx, ActionReceiver::class.java).setAction(ACTION_MORNING_TIMEOUT)
                val timeoutPi = PendingIntent.getBroadcast(ctx, 2018, timeoutIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                am.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 60_000L,
                    timeoutPi
                )
            } catch (e: Exception) { /* 超时闹钟失败不影响问候本身 */ }
        }
    }

    fun cancelMorning(ctx: Context) {
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(MORNING_NOTIF_ID)
        } catch (e: Exception) { }
        // 1.0.1：连带取消 60 秒超时闹钟
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val timeoutIntent = Intent(ctx, ActionReceiver::class.java).setAction(ACTION_MORNING_TIMEOUT)
            val timeoutPi = PendingIntent.getBroadcast(ctx, 2018, timeoutIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.cancel(timeoutPi)
        } catch (e: Exception) { }
    }

    fun cancelPrompt(ctx: Context) {
        Prefs.promptPending = false
        Prefs.promptOffMinutes = 0L
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try { nm.cancel(PROMPT_NOTIF_ID) } catch (e: Exception) { }
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(ctx, ActionReceiver::class.java).setAction(ACTION_LONG_OFF_TIMEOUT)
            val pi = PendingIntent.getBroadcast(ctx, 2013, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.cancel(pi)
        } catch (e: Exception) { /* 忽略 */ }
    }

    fun cancel(ctx: Context) {
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIF_ID)
        } catch (e: Exception) { }
        OverlayReminder.hide(ctx)
    }

    /** 振动预设波形（毫秒，首位为延迟）；名称在 L.vibPresetNames 里本地化 */
    val VIB_PRESETS: List<LongArray> = listOf(
        longArrayOf(0, 100),
        longArrayOf(0, 200, 100, 200),
        longArrayOf(0, 80, 80, 80),
        longArrayOf(0, 500),
        longArrayOf(0, 100, 60, 150, 60, 220)
    )

    /** 解析自定义振动节奏 "0,200,100,200"；非法返回 null */
    fun parsePattern(text: String): LongArray? {
        val parts = text.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.size > 11) return null
        val values = parts.map { it.toLongOrNull() ?: return null }
        if (values.any { it < 0L || it > 2000L }) return null
        if (values.none { it > 0L }) return null
        return values.toLongArray()
    }

    fun patternFor(preset: Int, custom: String): LongArray =
        if (preset in VIB_PRESETS.indices) VIB_PRESETS[preset]
        else parsePattern(custom) ?: VIB_PRESETS[1]

    fun vibratePattern(ctx: Context, pattern: LongArray) {
        try {
            val vib = if (Build.VERSION.SDK_INT >= 31) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vib.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } catch (e: Exception) { }
    }

    fun vibrate(ctx: Context) = vibratePattern(ctx, patternFor(Prefs.vibPresetStart, Prefs.vibCustomStart))

    @Volatile
    private var currentPlayer: android.media.MediaPlayer? = null

    // 提示音独立音量（1.1-beta 重编，Liu 2026-12-09）：0–150%，100% 即系统音量；
    // ≤100% 用 MediaPlayer.setVolume 衰减，>100% 再用 LoudnessEnhancer 增益
    // （setVolume 最高只到 1.0，超过系统音量只能靠响度增强；不支持的设备会抛异常，需捕获回退）
    private var loudnessEnhancer: android.media.audiofx.LoudnessEnhancer? = null

    private fun releaseEnhancer() {
        try { loudnessEnhancer?.release() } catch (e: Exception) { }
        loudnessEnhancer = null
    }

    private fun applySoundVolume(mp: android.media.MediaPlayer, ctx: Context) {
        val pct = Prefs.soundVolumePct
        val gain = (pct / 100f).coerceIn(0f, 1f)
        try { mp.setVolume(gain, gain) } catch (e: Exception) { }
        releaseEnhancer()
        if (pct > 100) {
            try {
                val le = android.media.audiofx.LoudnessEnhancer(mp.audioSessionId)
                le.setTargetGain((20 * kotlin.math.log10(pct / 100f) * 100).toInt())
                le.enabled = true
                loudnessEnhancer = le
            } catch (e: Exception) { /* 不支持增益就只用 setVolume=1.0 */ }
        }
    }

    /**
     * 播放短通知音（uriStr 为空用系统默认通知音），先停掉上一个。
     * 路由：连着有线/无线耳机等外接音响设备时只走该设备，不走手机扬声器
     * （MediaPlayer.setPreferredDevice）；没连外接设备时走扬声器。
     */
    private var currentFocusRequest: android.media.AudioFocusRequest? = null

    private fun abandonFocus(ctx: Context) {
        try {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            currentFocusRequest?.let { am.abandonAudioFocusRequest(it) }
        } catch (e: Exception) { }
        currentFocusRequest = null
    }

    // 1.0-beta 重编2：放音会话号——新一次放音会使待播/待归还的旧回调失效，避免串音
    @Volatile
    private var playSession = 0

    /**
     * 提示音入口（1.0-beta 重编2，Liu 2026-12-08）：温和闪避 + 前后无声垫场，只响一遍。
     * 闪避淡出要 200–500ms 才压到位，短提示音若立即响起音会被盖住：
     * 先拿焦点、等 400ms 再播（起音干净），播完晚 400ms 再归还焦点（尾音不被回升盖住）。
     */
    fun playSound(ctx: Context, uriStr: String) {
        playSession++
        val session = playSession
        // 先停掉上一个，避免叠音
        currentPlayer?.let { try { it.stop() } catch (e: Exception) { }; it.release() }
        currentPlayer = null
        releaseEnhancer()
        abandonFocus(ctx)
        try {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val req = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAcceptsDelayedFocusGain(false)
                .setWillPauseWhenDucked(false)
                .build()
            am.requestAudioFocus(req)
            currentFocusRequest = req
        } catch (e: Exception) { /* 焦点拿不到也不影响放音 */ }
        Handler(Looper.getMainLooper()).postDelayed({
            if (session == playSession) playSoundInternal(ctx, uriStr, session)
        }, 400L)
    }

    private fun playSoundInternal(ctx: Context, uriStr: String, session: Int) {
        try {
            currentPlayer?.let { try { it.stop() } catch (e: Exception) { }; it.release() }
            currentPlayer = null
            releaseEnhancer()
            val uri = if (uriStr.isNotEmpty()) Uri.parse(uriStr)
                else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val mp = android.media.MediaPlayer()
            // Liu 2026-12-09：提示音走媒体音渠道，不走通知/闹钟渠道——
            // 跟媒体音量走、按音量键调媒体音量时就能调它，不受勿扰的通知静音影响
            mp.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(ctx, uri)
            applySoundVolume(mp, ctx)
            // 外接输出设备（耳机/音响等）优先，只走它
            try {
                val am = ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                val external = am.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { d ->
                    d.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        d.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        d.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        d.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        d.type == android.media.AudioDeviceInfo.TYPE_USB_HEADSET ||
                        d.type == android.media.AudioDeviceInfo.TYPE_HDMI
                }
                if (external != null) mp.setPreferredDevice(external)
            } catch (e: Exception) { /* 设备检测失败走默认路由 */ }
            mp.setOnCompletionListener {
                it.release(); if (currentPlayer === it) currentPlayer = null
                releaseEnhancer()
                // 尾音留 400ms 再归还焦点；期间若有新放音，会话号已变则不归还（新放音持有焦点）
                Handler(Looper.getMainLooper()).postDelayed({
                    if (session == playSession) abandonFocus(ctx)
                }, 400L)
            }
            mp.setOnErrorListener { p, _, _ -> p.release(); if (currentPlayer === p) currentPlayer = null; releaseEnhancer(); abandonFocus(ctx); true }
            currentPlayer = mp
            mp.prepareAsync()
            mp.setOnPreparedListener { it.start() }
        } catch (e: Exception) { }
    }

    /**
     * 休息开始反馈：振动与铃声按设置可同时开。
     * 1.1-beta 重编5：提示音放音前要等 400ms（闪避淡出），振动原来是立刻震，
     * 两者差 400ms、先震后响；提示音开着时振动也晚 400ms 再震，跟提示音同时开始
     * 才同步。只开振动不开提示音时，振动仍立刻震（没东西要对齐）。
     */
    fun feedbackStart(ctx: Context) {
        if (Prefs.vibrate) {
            val pattern = patternFor(Prefs.vibPresetStart, Prefs.vibCustomStart)
            if (Prefs.restStartSound) {
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ vibratePattern(ctx, pattern) }, 400L)
            } else {
                vibratePattern(ctx, pattern)
            }
        }
        if (Prefs.restStartSound) playSound(ctx, Prefs.soundUriStart)
    }

    /** 休息结束反馈：振动与铃声按设置可同时开（同步逻辑同开始反馈） */
    fun feedbackEnd(ctx: Context) {
        if (Prefs.restEndVibrate) {
            val pattern = patternFor(Prefs.vibPresetEnd, Prefs.vibCustomEnd)
            if (Prefs.restEndSound) {
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ vibratePattern(ctx, pattern) }, 400L)
            } else {
                vibratePattern(ctx, pattern)
            }
        }
        if (Prefs.restEndSound) playSound(ctx, Prefs.soundUriEnd)
    }
}
