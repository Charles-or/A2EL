package com.charles.a2el

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * 全屏悬浮提醒（1.0.1，Liu 2026-12-18 定）：
 * 全屏（游戏/视频）时岛被盖住，只能听到声音和振动，故休息阶段在屏幕上浮一张方形小卡：
 * 计时器为主体，图标可作背景水印或放在提示语旁（也可隐藏），提示语与按钮在下方。
 * 默认右上角、150dp；可拖动改位置（横竖屏分别记），大小在设置里调（120-220dp）。
 * 默认关，需悬浮窗权限；只在 A2EL 不在前台时浮出，避免与岛重复。
 * 深浅色跟随应用内深色模式设置。
 */
object OverlayReminder {
    private var root: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var timerText: TextView? = null
    private var promptText: TextView? = null
    private var promptRow: LinearLayout? = null
    private var tipText: TextView? = null // 单行模式副提示层（与主提示语叠放交叉淡化）
    private var signature: String = ""
    private val scrollHandler = Handler(Looper.getMainLooper())
    private var scrollRunnable: Runnable? = null
    // 小卡单行模式（<180dp，Liu 2026-12-18）：副提示先显示 3 秒，淡入淡出切主提示语
    private var singleLine = false
    private var promptPhase = 1 // 0=副提示 1=主提示语
    private var mainPrompt = ""
    private var switchRunnable: Runnable? = null
    // 状态栏判定（Liu 2026-12-18）：状态栏可见=岛看得见，不浮卡；全屏隐藏才浮
    private var statusBarVisible = true
    private var forceShow = false
    private var pendingHideRunnable: Runnable? = null

    private fun dp(ctx: Context, v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics).toInt()

    private fun isDark(ctx: Context): Boolean = when (Prefs.darkMode) {
        1 -> false
        2 -> true
        else -> (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }

    private fun isLandscape(ctx: Context): Boolean =
        ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    @Volatile private var rootFullscreen: Boolean? = null
    @Volatile private var lastRootCheckMs = 0L
    @Volatile private var rootCheckRunning = false

    /** root 全屏检测节流：只在休息期间查，3 秒一次（20 秒休息约查 7 次，单次几十至一两百毫秒）；失败后 60 秒内不重试。 */
    private fun maybeCheckFullscreenViaRoot() {
        if (!Prefs.rootEnhance || rootCheckRunning) return
        val now = System.currentTimeMillis()
        val interval = if (rootFullscreen == null && lastRootCheckMs > 0) 60_000L else 3_000L
        if (now - lastRootCheckMs < interval) return
        lastRootCheckMs = now
        rootCheckRunning = true
        Thread {
            rootFullscreen = Privilege.isFullscreenViaRoot()
            rootCheckRunning = false
        }.start()
    }

    /** 休息岛每次重发（每秒）时调用：浮层不存在则创建，存在则只更新倒计时与提示语。 */
    fun showOrUpdate(ctx: Context, remainSec: Long, force: Boolean = false) {
        try {
            if (!Prefs.overlayEnabled) { hide(ctx); return }
            if (!Settings.canDrawOverlays(ctx)) { hide(ctx); return }
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isInteractive) { hide(ctx); return }
            if (!force && AppForeground.resumed) { hide(ctx); return }
            // 浮出判定（Liu 2026-12-18）：避免与岛重复提醒。
            // root 增强开启时用 dumpsys 真全屏检测（任意方向），结果未知/失败时回退横屏土办法。
            if (!force) {
                maybeCheckFullscreenViaRoot()
                val fs = rootFullscreen
                val show = if (Prefs.rootEnhance && fs != null) fs else isLandscape(ctx)
                if (!show) { hide(ctx); return }
            }
            forceShow = force
            val sig = "${Prefs.overlaySizeDp}|${Prefs.overlayIconMode}|${isDark(ctx)}|${Prefs.islandIconChoice}|${Prefs.language}"
            if (root == null || sig != signature) {
                hide(ctx)
                build(ctx)
                signature = sig
            }
            timerText?.text = "%d:%02d".format(remainSec / 60, remainSec % 60)
            val l = Strings.current(ctx)
            val title = IslandNotifier.displayTitle()
            val full = if (Prefs.longBreak) "${l.longBreakTitle} · $title" else title
            mainPrompt = full
            // 单行模式副提示阶段不覆盖；滚动中文本是「原文+间隔+原文」，原文未变时不重设
            if (!singleLine || promptPhase == 1) {
                val cur = promptText?.text?.toString() ?: ""
                if (cur != full && !cur.startsWith(full)) {
                    promptText?.text = full
                    startPromptScroll()
                }
            }
        } catch (e: Exception) {
            // 悬浮窗被系统拒绝等情况静默失败，不影响岛提醒本身
        }
    }

    fun hide(ctx: Context) {
        scrollRunnable?.let { scrollHandler.removeCallbacks(it) }; scrollRunnable = null
        switchRunnable?.let { scrollHandler.removeCallbacks(it) }; switchRunnable = null
        pendingHideRunnable?.let { scrollHandler.removeCallbacks(it) }; pendingHideRunnable = null
        val view = root ?: return
        root = null; params = null; timerText = null; promptText = null; promptRow = null; tipText = null; signature = ""
        // 消失动画：淡出 + 轻微缩小后移除（Liu 2026-12-18）
        try {
            view.animate().alpha(0f).scaleX(0.92f).scaleY(0.92f).setDuration(160L)
                .withEndAction {
                    try {
                        (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(view)
                    } catch (e: Exception) {
                    }
                }.start()
        } catch (e: Exception) {
            try {
                (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(view)
            } catch (e2: Exception) {
            }
        }
    }

    /** 提示语手动横滚：文本宽于行宽时以「原文 + 间隔 + 原文」循环左移，短文本居中静止。 */
    private fun startPromptScroll(target: TextView? = null) {
        val tv = target ?: promptText ?: return
        scrollRunnable?.let { scrollHandler.removeCallbacks(it) }; scrollRunnable = null
        tv.scrollTo(0, 0)
        tv.post {
            val viewW = tv.width
            if (viewW <= 0) return@post
            val original = tv.text?.toString() ?: return@post
            val textW = tv.paint.measureText(original)
            if (textW <= viewW) {
                tv.gravity = Gravity.CENTER
                return@post
            }
            val gap = "      "
            val loopText = original + gap + original
            tv.text = loopText
            tv.gravity = Gravity.START
            val loopW = tv.paint.measureText(original + gap)
            var offset = 0f
            val r = object : Runnable {
                override fun run() {
                    if (root == null) return
                    offset += 1.6f
                    if (offset >= loopW) offset -= loopW
                    tv.scrollTo(offset.toInt(), 0)
                    scrollHandler.postDelayed(this, 32L)
                }
            }
            scrollRunnable = r
            scrollHandler.postDelayed(r, 600L)
        }
    }

    /** 状态栏可见性变化：隐藏→立刻浮卡；显示→防抖 1 秒后收卡（全屏下滑临时唤出不闪）。 */
    private fun onStatusBarVisibility(visible: Boolean) {
        if (visible == statusBarVisible && root != null) {
            // 状态未变也同步一次显隐（初次 insets 到达）
        }
        statusBarVisible = visible
        val view = root ?: return
        if (forceShow) return
        if (!visible) {
            pendingHideRunnable?.let { scrollHandler.removeCallbacks(it) }; pendingHideRunnable = null
            if (view.visibility != View.VISIBLE) {
                view.visibility = View.VISIBLE
                view.alpha = 0f; view.scaleX = 0.9f; view.scaleY = 0.9f
                view.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200L).start()
            }
        } else if (view.visibility == View.VISIBLE && pendingHideRunnable == null) {
            val r = Runnable {
                pendingHideRunnable = null
                if (statusBarVisible && !forceShow) root?.visibility = View.INVISIBLE
            }
            pendingHideRunnable = r
            scrollHandler.postDelayed(r, 1000L)
        }
    }

    fun resetPosition(ctx: Context) {
        Prefs.overlayPosPortraitX = -1; Prefs.overlayPosPortraitY = -1
        Prefs.overlayPosLandscapeX = -1; Prefs.overlayPosLandscapeY = -1
        hide(ctx)
    }

    private fun build(ctx: Context) {
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dark = isDark(ctx)
        val teal = if (dark) 0xFF45A08F.toInt() else 0xFF27897A.toInt()
        val cardColor = if (dark) 0xF21C1E22.toInt() else 0xF2FFFFFF.toInt()
        val textColor = if (dark) 0xFFF5F5F7.toInt() else 0xFF1C1C1E.toInt()
        val subColor = if (dark) 0xFFAAAAb2.toInt() else 0xFF6E6E76.toInt()
        val sizeDp = Prefs.overlaySizeDp
        singleLine = sizeDp < 180
        promptPhase = if (singleLine) 0 else 1
        val sizePx = dp(ctx, sizeDp.toFloat())
        val scale = sizeDp / 150f
        val l = Strings.current(ctx)

        val frame = FrameLayout(ctx).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(ctx, 24f * scale).toFloat()
                setColor(cardColor)
                setStroke(dp(ctx, 1f), if (dark) 0x33FFFFFF else 0x1A000000)
            }
            elevation = dp(ctx, 10f).toFloat()
        }

        // 图标：背景水印模式（0）大图压在计时器后；纯文字图标选择时无图
        val iconBmp = IslandNotifier.overlayIconBitmap(ctx)
        if (Prefs.overlayIconMode == 0 && iconBmp != null) {
            val wmSize = (sizePx * 0.66f).toInt()
            val iv = ImageView(ctx).apply {
                setImageBitmap(iconBmp)
                alpha = 0.20f
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            frame.addView(iv, FrameLayout.LayoutParams(wmSize, wmSize).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = dp(ctx, 10f * scale)
            })
        }

        val column = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(ctx, 12f * scale), dp(ctx, 12f * scale), dp(ctx, 12f * scale), dp(ctx, 12f * scale))
        }

        timerText = TextView(ctx).apply {
            text = "0:20"
            setTextColor(textColor)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, (if (singleLine) 44f else 38f) * scale)
            gravity = Gravity.CENTER
            includeFontPadding = true
        }
        column.addView(timerText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { gravity = Gravity.CENTER })

        // 提示语行：图标在提示语旁模式（1）时小图标在文字左侧
        val promptRow = LinearLayout(ctx).apply {
            this@OverlayReminder.promptRow = this
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        if (Prefs.overlayIconMode == 1 && iconBmp != null) {
            val iv = ImageView(ctx).apply {
                setImageBitmap(iconBmp)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            val s = dp(ctx, 20f * scale)
            promptRow.addView(iv, LinearLayout.LayoutParams(s, s).apply {
                rightMargin = dp(ctx, 6f * scale)
            })
        }
        fun promptLabel(color: Int): TextView = TextView(ctx).apply {
            setTextColor(color)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f * scale)
            gravity = Gravity.CENTER
            maxLines = 1
            // 提示语过长手动滚动（Liu 2026-12-18）：系统跑马灯在无焦点浮层不滚，改 scrollX 推进
            ellipsize = null
            setHorizontallyScrolling(true)
        }
        promptText = promptLabel(textColor)
        // 单行模式：副提示与主提示语叠放，切换时两层同时交叉淡化；图标不参与动画
        val promptStack = FrameLayout(ctx)
        promptStack.addView(promptText, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        if (singleLine) {
            promptText?.alpha = 0f
            tipText = promptLabel(subColor).apply { text = l.restTip(Prefs.round) }
            promptStack.addView(tipText, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        promptRow.addView(promptStack, LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        ))
        column.addView(promptRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        if (!singleLine) {
        val tip = TextView(ctx).apply {
            text = l.restTip(Prefs.round)
            setTextColor(subColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f * scale)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        column.addView(tip, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(ctx, 4f * scale) })
        }

        // 按钮行：跳过 / 暂停N分钟，与岛按钮同语义
        val btnRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        fun pill(label: String, action: String): TextView = TextView(ctx).apply {
            text = label
            setTextColor(teal)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f * scale)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            background = GradientDrawable().apply {
                cornerRadius = dp(ctx, 999f).toFloat()
                setColor(Color.TRANSPARENT)
                setStroke(dp(ctx, 1.5f), teal)
            }
            setOnClickListener {
                try {
                    ctx.sendBroadcast(Intent(ctx, ActionReceiver::class.java).setAction(action))
                } catch (e: Exception) {
                }
                hide(ctx)
            }
        }
        val btnH = dp(ctx, 34f * scale)
        btnRow.addView(pill(l.skipRestShort, IslandNotifier.ACTION_SKIP_REST),
            LinearLayout.LayoutParams(0, btnH, 1f))
        btnRow.addView(pill(l.pauseForMinShort(Prefs.pauseMinutes), IslandNotifier.ACTION_PAUSE_FOR),
            LinearLayout.LayoutParams(0, btnH, 1f).apply { leftMargin = dp(ctx, 8f * scale) })
        column.addView(btnRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(ctx, 8f * scale) })

        frame.addView(column, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val landscape = isLandscape(ctx)
        val savedX = if (landscape) Prefs.overlayPosLandscapeX else Prefs.overlayPosPortraitX
        val savedY = if (landscape) Prefs.overlayPosLandscapeY else Prefs.overlayPosPortraitY
        val metrics = ctx.resources.displayMetrics
        val lp = WindowManager.LayoutParams(
            sizePx, sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (savedX >= 0) savedX else metrics.widthPixels - sizePx - dp(ctx, 12f)
            y = if (savedY >= 0) savedY else dp(ctx, 48f)
        }

        // 拖动改位置（按钮自己消费触摸，不触发拖动）；松手保存，横竖屏分别记
        var downRawX = 0f; var downRawY = 0f; var startX = 0; var startY = 0; var dragging = false
        frame.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = ev.rawX; downRawY = ev.rawY
                    startX = lp.x; startY = lp.y; dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - downRawX; val dy = ev.rawY - downRawY
                    if (!dragging && abs(dx) + abs(dy) > dp(ctx, 6f)) dragging = true
                    if (dragging) {
                        lp.x = (startX + dx).toInt().coerceIn(0, (metrics.widthPixels - sizePx).coerceAtLeast(0))
                        lp.y = (startY + dy).toInt().coerceIn(0, (metrics.heightPixels - sizePx).coerceAtLeast(0))
                        try { wm.updateViewLayout(frame, lp) } catch (e: Exception) { }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        if (isLandscape(ctx)) {
                            Prefs.overlayPosLandscapeX = lp.x; Prefs.overlayPosLandscapeY = lp.y
                        } else {
                            Prefs.overlayPosPortraitX = lp.x; Prefs.overlayPosPortraitY = lp.y
                        }
                    }
                    true
                }
                else -> false
            }
        }

        // 状态栏 insets 判定真机失败（2026-12-18）：HyperOS 浮层窗口边衬恒报状态栏可见，
        // 全屏也不浮卡。回退为休息时直接浮出。
        wm.addView(frame, lp)
        root = frame
        params = lp
        // 出现动画：淡入 + 轻微放大（Liu 2026-12-18）
        frame.alpha = 0f
        frame.scaleX = 0.9f; frame.scaleY = 0.9f
        frame.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200L).start()
        startPromptScroll(if (singleLine) tipText else promptText)
        if (singleLine) {
            // 副提示显示 3 秒后淡出，换主提示语淡入（Liu 2026-12-18）
            val r = Runnable {
                if (root == null) return@Runnable
                promptPhase = 1
                // 双层同时交叉淡化（Liu 2026-12-18）：图标固定不动，只淡文字层
                // 切换开始先停副提示滚动、主提示语重置到开头静止，淡入结束后再开始滚动
                // 副提示在当前位置静止淡出，不重置（重置会跳一下）
                scrollRunnable?.let { scrollHandler.removeCallbacks(it) }; scrollRunnable = null
                promptText?.text = mainPrompt
                promptText?.scrollTo(0, 0)
                tipText?.animate()?.alpha(0f)?.setDuration(420L)
                    ?.setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
                    ?.withEndAction { tipText?.visibility = View.GONE }?.start()
                promptText?.animate()?.alpha(1f)?.setDuration(420L)
                    ?.setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
                    ?.withEndAction { startPromptScroll(promptText) }?.start()
            }
            switchRunnable = r
            scrollHandler.postDelayed(r, 3000L)
        }
    }
}
