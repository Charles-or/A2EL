package com.charles.a2el

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * 前台服务（specialUse）：划卡后继续运行、动态注册亮/息屏监听。
 * 双保险：精确闹钟之外，服务存活期间每 30 秒做一次里程碑兜底检查
 * （仅一次状态读取+比较，耗电可忽略；不做每秒轮询）。
 */
class TimerService : Service() {
    private var screenReceiver: BroadcastReceiver? = null
    private val handler = Handler(Looper.getMainLooper())
    private val checkRunnable = object : Runnable {
        override fun run() {
            try {
                if (Prefs.running) {
                    // 自愈：亮屏但 lastTickMs==0（SCREEN_ON 丢失）时恢复累计；
                    // 0.9.9-beta：询问等点选时不自愈，计时保持冻结等用户选
                    if (!Prefs.promptPending && TimerEngine.isInteractive(this@TimerService) && Prefs.lastTickMs <= 0L) {
                        Prefs.lastTickMs = android.os.SystemClock.elapsedRealtime()
                        Prefs.screenOffAtMs = 0L
                        TimerEngine.schedule(this@TimerService)
                    }
                    TimerEngine.checkMilestone(this@TimerService, "fgs30s")
                }
            } catch (e: Exception) {
            }
            handler.postDelayed(this, 30_000L)
        }
    }
    // beta.16 重编3: 休息阶段每秒重发岛通知，推进内容行「剩余 0:XX」小倒计时（仅亮屏时）
    private val restTickRunnable = object : Runnable {
        override fun run() {
            try {
                if (Prefs.running && Prefs.phase == TimerEngine.PHASE_REST && TimerEngine.isInteractive(this@TimerService)) {
                    IslandNotifier.updateProgress(this@TimerService)
                }
            } catch (e: Exception) {
            }
            handler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            Prefs.init(this)
        } catch (e: Exception) {
        }
        try {
            ensureChannel()
            startForeground(FGS_ID, buildFgsNotification())
        } catch (e: Exception) {
        }
        try {
            registerScreenReceiver()
        } catch (e: Exception) {
        }
        handler.removeCallbacks(checkRunnable)
        handler.postDelayed(checkRunnable, 30_000L)
        handler.removeCallbacks(restTickRunnable)
        handler.postDelayed(restTickRunnable, 1_000L)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 1.0-beta：每次 start 都重建前台通知——睡眠挂起时文案切为睡眠态，
        // 恢复计时时切回来；startForeground 重复调用即更新通知
        try { startForeground(FGS_ID, buildFgsNotification()) } catch (e: Exception) { }
        // 服务自身调用 reconcile 时不再重复 startService，避免循环
        TimerEngine.reconcile(this, startService = false)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        TimerEngine.schedule(this)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        handler.removeCallbacks(checkRunnable)
        handler.removeCallbacks(restTickRunnable)
        screenReceiver?.let { try { unregisterReceiver(it) } catch (e: Exception) { } }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerScreenReceiver() {
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> TimerEngine.onScreenOff(context)
                    Intent.ACTION_SCREEN_ON -> TimerEngine.onScreenOn(context)
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        registerReceiver(r, filter)
        screenReceiver = r
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(FGS_CHANNEL) == null) {
            val l = Strings.current(this)
            val ch = NotificationChannel(FGS_CHANNEL, l.fgsChannelName, NotificationManager.IMPORTANCE_MIN)
            ch.description = l.fgsChannelDesc
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildFgsNotification(): Notification {
        val l = Strings.current(this)
        // 1.0-beta：睡眠挂起时前台通知文案切为睡眠态，不再显示「计时中」
        val sleep = Prefs.sleepSuspended
        return Notification.Builder(this, FGS_CHANNEL)
            // beta.8: 与岛通知统一单色小图标（全彩 PNG 只取 alpha 会被系统染成整块色块）
            .setSmallIcon(R.drawable.ic_stat_eye)
            .setContentTitle(if (sleep) l.fgsSleepTitle else l.fgsTitle)
            .setContentText(if (sleep) l.fgsSleepText else l.fgsText)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val FGS_CHANNEL = "a2el_fgs"
        private const val FGS_ID = 202021

        fun start(ctx: Context) {
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, TimerService::class.java))
            } catch (e: Exception) {
            }
        }

        fun stop(ctx: Context) {
            try { ctx.stopService(Intent(ctx, TimerService::class.java)) } catch (e: Exception) { }
        }
    }
}
