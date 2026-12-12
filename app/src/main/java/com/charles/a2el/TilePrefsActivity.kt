package com.charles.a2el

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.switch.CouiSwitchDefaults
import com.itos.coui.switch.Switch
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 控制中心磁贴长按面板（1.3-beta，Liu 2026-12-11 要求）：
 * 长按磁贴弹出不覆盖全屏的悬浮面板：主页同款圆环计时器 + 开始/停止，
 * 计时时长与长休息两个设置，右上角三点菜单可进入应用，点面板外关闭。
 * 走安卓标准 QS_TILE_PREFERENCES 入口；独立 taskAffinity，
 * A2EL 本体挂后台时长按也不会把本体界面带到前台再叠面板。
 * 弹出/收起带缩放淡入淡出动画，面板外背景走系统窗口模糊（FLAG_BLUR_BEHIND）。
 * 注：查过 COUI 仓库，COUI 有 Dialog/BottomSheet，但其材质模糊只糊窗口内内容、
 * 糊不了控制中心，且 Dialog 围绕标题/按钮行设计；这里直接实现动画与系统模糊，
 * 保持 A2EL 自己的设计。
 */
class TilePrefsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        // 面板外背景模糊（系统跨窗口模糊，minSdk 31 起可用；系统关了模糊时自动只剩压暗）
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.apply { blurBehindRadius = 72 }
        setContent {
            CompositionLocalProvider(LocalL provides Strings.current(this)) {
            TilePrefsPanel(
                onDismiss = { finish() },
                onOpenApp = {
                    startActivity(
                        Intent(this, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    )
                    finish()
                }
            )
            }
        }
    }
}

@Composable
private fun TilePrefsPanel(onDismiss: () -> Unit, onOpenApp: () -> Unit) {
    val ctx = LocalContext.current
    val l = Strings.current(ctx)
    val systemDark = isSystemInDarkTheme()
    val dark = when (Prefs.darkMode) { 1 -> false; 2 -> true; else -> systemDark }
    val text = if (dark) TextDark else TextLight
    val sub = if (dark) SubDark else SubLight
    val accent = if (dark) TealDark else Teal
    val card = if (dark) CardDark else CardLight
    val borderColor = (if (dark) Color.White else Color.Black).copy(alpha = 0.08f)

    // 计时状态（与主页一样 250ms 轮询，圆环实时走）
    var remainSec by remember { mutableLongStateOf(TimerEngine.remainingSec(ctx)) }
    var phase by remember { mutableIntStateOf(Prefs.phase) }
    var round by remember { mutableIntStateOf(Prefs.round) }
    var running by remember { mutableStateOf(Prefs.running) }
    var targetSec by remember { mutableLongStateOf(TimerEngine.targetSec()) }
    var pausedFor by remember { mutableStateOf(TimerEngine.isPausedFor()) }
    // 未启动时圆环数字可编辑（一次性本轮时长，与主页同语义）
    var oneOffMinText by remember { mutableStateOf("%02d".format(if (Prefs.oneOffWorkSec > 0) (Prefs.oneOffWorkSec / 60).toInt() else Prefs.workMinutes)) }
    var oneOffSecText by remember { mutableStateOf("%02d".format(if (Prefs.oneOffWorkSec > 0) (Prefs.oneOffWorkSec % 60).toInt() else 0)) }

    var workMinutes by remember { mutableIntStateOf(Prefs.workMinutes) }
    var restSeconds by remember { mutableIntStateOf(Prefs.restSecondsCustom) }
    var longBreakEnabled by remember { mutableStateOf(Prefs.longBreakEnabled) }
    var longBreakEvery by remember { mutableIntStateOf(Prefs.longBreakEvery) }
    var longBreakSeconds by remember { mutableIntStateOf(Prefs.longBreakSecondsCustom) }
    var menuOpen by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    var viewportH by remember { mutableIntStateOf(0) }

    fun commitOneOff() {
        val m = (oneOffMinText.toIntOrNull() ?: 0).coerceIn(0, 120)
        val s = (oneOffSecText.toIntOrNull() ?: 0).coerceIn(0, 59)
        oneOffMinText = "%02d".format(m)
        oneOffSecText = "%02d".format(s)
    }

    fun startWithOneOff() {
        commitOneOff()
        val total = oneOffMinText.toLong() * 60L + oneOffSecText.toLong()
        Prefs.oneOffWorkSec = if (total > 0L && total != Prefs.workSeconds) total else 0L
        TimerEngine.start(ctx)
        running = Prefs.running
        remainSec = TimerEngine.remainingSec(ctx)
        targetSec = TimerEngine.targetSec()
    }

    LaunchedEffect(Unit) {
        while (true) {
            remainSec = TimerEngine.remainingSec(ctx)
            phase = Prefs.phase
            round = Prefs.round
            running = Prefs.running
            targetSec = TimerEngine.targetSec()
            pausedFor = TimerEngine.isPausedFor()
            delay(250)
        }
    }

    // 弹出/收起动画：先播退场动画再真正关闭窗口
    var visible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun dismiss() {
        if (!visible) return
        visible = false
        scope.launch { delay(130); onDismiss() }
    }
    LaunchedEffect(Unit) { visible = true }
    BackHandler { dismiss() }

    val elapsed = (targetSec - remainSec).coerceAtLeast(0)
    val progress = if (targetSec > 0) (elapsed.toFloat() / targetSec).coerceIn(0f, 1f) else 0f
    val animProgress by animateFloatAsState(progress, tween(400), label = "ring")
    val scrimAlpha by animateFloatAsState(if (visible) 0.35f else 0f, tween(160), label = "scrim")

    // 点面板外关闭（压暗层随动画淡入淡出，模糊由窗口 FLAG_BLUR_BEHIND 负责）
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { dismiss() },
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(200)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.95f, animationSpec = tween(120))
        ) {
            Box(Modifier.fillMaxWidth(0.88f).widthIn(max = 420.dp)) {
                Column(
                    Modifier.fillMaxWidth()
                        .heightIn(max = 350.dp)
                        .onSizeChanged { viewportH = it.height }
                        .shadow(12.dp, RoundedCornerShape(24.dp), clip = false)
                        .clip(RoundedCornerShape(24.dp))
                        .background(card)
                        .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                        // 面板内的点按不穿透到外层关闭区；顺手收起三点菜单
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { menuOpen = false }
                        .verticalScroll(scrollState)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 标题行：护眼计时 + 右上角三点菜单
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            l.tileLabel,
                            style = TextStyle(color = text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier.size(40.dp).clip(CircleShape)
                                .clickable { menuOpen = !menuOpen },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                repeat(3) {
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(sub))
                                }
                            }
                        }
                    }
                    // 主页同款圆环计时器
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        val ringSize = 200.dp
                        Box(Modifier.size(ringSize), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(ringSize)) {
                                drawArc(color = sub.copy(alpha = 0.2f), startAngle = -90f, sweepAngle = 360f,
                                    useCenter = false, style = Stroke(width = 14f, cap = StrokeCap.Round),
                                    topLeft = Offset(14f, 14f), size = Size(size.width - 28f, size.height - 28f))
                                drawArc(color = accent, startAngle = -90f, sweepAngle = 360f * animProgress,
                                    useCenter = false, style = Stroke(width = 14f, cap = StrokeCap.Round),
                                    topLeft = Offset(14f, 14f), size = Size(size.width - 28f, size.height - 28f))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                BodyText(if (phase == TimerEngine.PHASE_WORK) l.phaseWork else l.phaseRest, sub)
                                if (!running && !pausedFor && phase == TimerEngine.PHASE_WORK) {
                                    // 未启动：计时器数字直接可编辑（一次性本轮时长，与主页一致）
                                    val timeStyle = TextStyle(color = text, fontSize = 44.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        BasicTextField(
                                            value = oneOffMinText,
                                            onValueChange = { v -> oneOffMinText = v.filter { it.isDigit() }.take(3) },
                                            textStyle = timeStyle,
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { commitOneOff() }),
                                            cursorBrush = SolidColor(accent),
                                            modifier = Modifier.width(72.dp).onFocusChanged { if (!it.isFocused) commitOneOff() }
                                        )
                                        BasicText(":", style = timeStyle)
                                        BasicTextField(
                                            value = oneOffSecText,
                                            onValueChange = { v -> oneOffSecText = v.filter { it.isDigit() }.take(2) },
                                            textStyle = timeStyle,
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { commitOneOff() }),
                                            cursorBrush = SolidColor(accent),
                                            modifier = Modifier.width(72.dp).onFocusChanged { if (!it.isFocused) commitOneOff() }
                                        )
                                    }
                                } else {
                                    BasicText(
                                        "%02d:%02d".format(remainSec / 60, remainSec % 60),
                                        style = TextStyle(color = text, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                                BodyText(l.round(round), sub)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        // 开始/暂停 + 停止（主页 Compact 同款按钮行）
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PillButton(if (running) l.pause else l.start, accent, Color.White, Modifier.weight(1f)) {
                                if (running) {
                                    TimerEngine.pause(ctx)
                                    running = Prefs.running
                                    remainSec = TimerEngine.remainingSec(ctx)
                                } else startWithOneOff()
                            }
                            // 计时中是停止，未计时变进入休息（与主页同步）
                            PillButton(if (running) l.stop else l.restNow, sub.copy(alpha = 0.25f), text, Modifier.weight(1f)) {
                                if (running) {
                                    TimerEngine.stop(ctx)
                                    running = false
                                } else {
                                    TimerEngine.enterRestNow(ctx)
                                    running = Prefs.running
                                }
                                remainSec = TimerEngine.remainingSec(ctx)
                                phase = Prefs.phase
                                round = Prefs.round
                            }
                        }
                    }
                    // 计时时长（与自定义页同一张卡的设置，实时生效）
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        GroupTitle(l.durationTitle, text)
                        NumberInputRow(l.workDuration, workMinutes, l.unitMinute, 1..120, text, sub, accent) { v ->
                            workMinutes = v; Prefs.workMinutes = v; TimerEngine.onDurationChanged(ctx)
                        }
                        NumberInputRow(l.restDuration, restSeconds, l.unitSecond, 5..300, text, sub, accent) { v ->
                            restSeconds = v; Prefs.restSecondsCustom = v; TimerEngine.onDurationChanged(ctx)
                        }
                    }
                    // 长休息（与主页同一张卡的设置）
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { GroupTitle(l.longBreakTitle, text) }
                            Switch(checked = longBreakEnabled, onCheckedChange = {
                                longBreakEnabled = it; Prefs.longBreakEnabled = it
                            }, colors = CouiSwitchDefaults.colors(accent, dark))
                        }
                        if (longBreakEnabled) {
                            NumberInputRow(l.longBreakEveryLabel, longBreakEvery, l.longBreakRoundsUnit, 2..10, text, sub, accent) { v ->
                                longBreakEvery = v; Prefs.longBreakEvery = v
                            }
                            NumberInputRow(l.longBreakDurationLabel, longBreakSeconds, l.unitSecond, 10..600, text, sub, accent) { v ->
                                longBreakSeconds = v; Prefs.longBreakSecondsCustom = v
                            }
                        }
                    }
                }
                // 显性滚动条：提示下面还有计时时长与长休息可下滑
                PanelScrollbar(scrollState, viewportH, sub, Modifier.align(Alignment.CenterEnd))
                // 三点下拉菜单：进入应用
                if (menuOpen) {
                    Box(
                        Modifier.align(Alignment.TopEnd)
                            .padding(top = 54.dp, end = 10.dp)
                            .shadow(8.dp, RoundedCornerShape(14.dp), clip = false)
                            .clip(RoundedCornerShape(14.dp))
                            .background(card)
                            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    ) {
                        BasicText(
                            l.morningOpen,
                            style = TextStyle(color = text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.clickable { onOpenApp() }
                                .padding(horizontal = 20.dp, vertical = 13.dp)
                        )
                    }
                }
            }
        }
    }
}

/** 面板右侧显性滚动条（始终可见）：固定轨道高度（面板 350dp 上下各留 14dp），
 *  不参与面板尺寸计算，避免把面板容器撑成全屏高。滑块位置与长度按滚动比例。 */
@Composable
private fun PanelScrollbar(scrollState: ScrollState, viewportH: Int, color: Color, modifier: Modifier = Modifier) {
    val maxScroll = scrollState.maxValue
    if (viewportH <= 0 || maxScroll <= 0 || maxScroll == Int.MAX_VALUE) return
    val contentH = viewportH + maxScroll
    val thumbFrac = viewportH.toFloat() / contentH
    val topFrac = scrollState.value.toFloat() / contentH
    val trackH = 322.dp
    val thumbH = maxOf(trackH * thumbFrac, 32.dp)
    val thumbTop = minOf(trackH * topFrac, trackH - thumbH)
    Box(modifier.padding(end = 5.dp).width(4.dp).height(trackH)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = 0.18f)))
        Box(
            Modifier.offset(y = thumbTop).fillMaxWidth().height(thumbH)
                .clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = 0.55f))
        )
    }
}
