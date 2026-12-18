package com.charles.a2el

import android.Manifest
import android.app.AlarmManager
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.switch.CouiSwitchDefaults
import com.itos.coui.switch.Switch
import com.itos.coui.theme.CouiTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.util.function.Consumer
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal val Teal = Color(0xFF27897A)
internal val TealDark = Color(0xFF45A08F)
// beta.5: 浅色背景略升饱和度，让磨砂卡片能透出层次（原 F4F8F6/E3F0EA 近白，磨砂看不出透）
private val BgLight = Color(0xFFEBF4EE)
private val BgLight2 = Color(0xFFD3E9DC)
private val BgDark = Color(0xFF101816)
private val BgDark2 = Color(0xFF16241F)
internal val CardLight = Color(0xFFFFFFFF)
internal val CardDark = Color(0xFF1C2622)
internal val TextLight = Color(0xFF16302A)
internal val TextDark = Color(0xFFE6F2EE)
internal val SubLight = Color(0xFF5A7370)
internal val SubDark = Color(0xFF9DB8B1)

/** 自适应分档：紧凑（手机竖屏）/ 中等（横屏与小平板）/ 宽屏（平板） */
private enum class LayoutMode { Compact, Medium, Expanded }

/** 前台标志：粒子动画仅在前台运行 */
object AppForeground {
    @Volatile var resumed: Boolean = false
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Prefs.init(this)
        TimerEngine.reconcile(this)
        setContent { App() }
    }

    override fun onResume() {
        super.onResume()
        AppForeground.resumed = true
        TimerEngine.reconcile(this)
    }

    override fun onPause() {
        AppForeground.resumed = false
        super.onPause()
    }
}

// ---------------- 背景粒子 ----------------

private data class Particle(val x: Float, val y: Float, val r: Float, val speed: Float, val phase: Float)

private fun makeParticles(): List<Particle> {
    val rnd = Random(42)
    return List(32) {
        Particle(
            x = rnd.nextFloat(),
            y = rnd.nextFloat(),
            r = 2f + rnd.nextFloat() * 4f,
            speed = 0.008f + rnd.nextFloat() * 0.02f,
            phase = rnd.nextFloat() * 6.28f
        )
    }
}

@Composable
private fun BackgroundLayer(dark: Boolean, accent: Color, frameTime: Long, particles: List<Particle>) {
    val top = if (dark) BgDark2 else BgLight2
    val bottom = if (dark) BgDark else BgLight
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, bottom)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val tSec = frameTime / 1000f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = if (dark) 0.14f else 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.85f, size.height * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = if (dark) 0.10f else 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.78f),
                    radius = size.width * 0.5f
                ),
                radius = size.width * 0.5f,
                center = Offset(size.width * 0.08f, size.height * 0.78f)
            )
            for (p in particles) {
                val yy = ((p.y + tSec * p.speed) % 1f) * size.height
                val xx = p.x * size.width + sin(tSec * 0.5f + p.phase) * 10f
                val alpha = 0.14f + 0.16f * (0.5f + 0.5f * sin(tSec * 0.8f + p.phase))
                drawCircle(
                    color = accent.copy(alpha = alpha),
                    radius = p.r * density,
                    center = Offset(xx, yy)
                )
            }
        }
    }
}

// ---------------- 卡片（实色 / 磨砂玻璃） ----------------
// beta.5 玻璃路线A（Haze 2.1.0 / haze-blur）：背景层用 hazeSource 录制一次，
// 每张卡片与底栏用 hazeBlur 对其身后的背景做真实逐卡模糊 + 半透明色调，
// 替代 beta.3 的整层背景模糊（非卡片区域也被糊掉、浅色下看不出透、重阴影成灰框）。

/** 全局 Haze 状态：背景层作 source，卡片/底栏作 effect（经 CompositionLocal 下发，避免逐层传参） */
private val LocalHazeState = compositionLocalOf<HazeState?> { null }

/** 磨砂样式：真实背景模糊 + 实色半透明色调（浅色约 0.5、深色约 0.5）+ 轻噪点 */
@Composable
private fun rememberGlassStyle(dark: Boolean): HazeBlurStyle {
    val solid = if (dark) CardDark else CardLight
    return remember(dark) {
        HazeBlurStyle {
            blurRadius(20.dp)
            noiseFactor(0.12f)
            backgroundColor(solid)
            colorEffects(listOf(HazeColorEffect.tint(solid.copy(alpha = 0.5f))))
        }
    }
}

@Composable
private fun CardBox(
    glass: Boolean,
    dark: Boolean,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val solid = if (dark) CardDark else CardLight
    val hazeState = LocalHazeState.current
    val useGlass = glass && hazeState != null
    val glassStyle = rememberGlassStyle(dark)
    Box(
        Modifier.fillMaxWidth()
            .shadow(3.dp, shape, clip = false)
            .clip(shape)
            .then(
                if (useGlass) Modifier.hazeBlur(HazeInput.Sources(hazeState), glassStyle)
                else Modifier.background(solid)
            )
            .border(1.dp, (if (dark) Color.White else Color.Black).copy(alpha = if (useGlass) 0.18f else 0.06f), shape)
    ) {
        Box(Modifier.padding(18.dp)) { content() }
    }
}

// ---------------- 文本层级 ----------------

@Composable
private fun PageTitle(text: String, color: Color) {
    BasicText(text, style = TextStyle(color = color, fontSize = 26.sp, fontWeight = FontWeight.Bold))
}

@Composable
internal fun GroupTitle(text: String, color: Color) {
    BasicText(text, style = TextStyle(color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold))
}

@Composable
private fun ItemTitle(text: String, color: Color) {
    BasicText(text, style = TextStyle(color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
}

@Composable
internal fun BodyText(text: String, color: Color) {
    BasicText(text, style = TextStyle(color = color, fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp))
}

@Composable
private fun HintText(text: String, color: Color) {
    BasicText(text, style = TextStyle(color = color.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 17.sp))
}

@Composable
internal fun PillButton(label: String, bg: Color, fg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(24.dp)).background(bg).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { BasicText(label, style = TextStyle(color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)) }
}

// ---------------- App ----------------

@Composable
private fun App() {
    val ctx = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    var darkMode by remember { mutableIntStateOf(Prefs.darkMode) }
    var glass by remember { mutableStateOf(Prefs.glass) }
    var dynamicBg by remember { mutableStateOf(Prefs.dynamicBg) }
    var language by remember { mutableIntStateOf(Prefs.language) }
    val l = Strings.current(ctx)
    val dark = when (darkMode) { 1 -> false; 2 -> true; else -> systemDark }
    val text = if (dark) TextDark else TextLight
    val sub = if (dark) SubDark else SubLight
    val accent = if (dark) TealDark else Teal

    val pagerState = rememberPagerState(pageCount = { 3 })
    val particles = remember { makeParticles() }
    var frameTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(dynamicBg) {
        if (!dynamicBg) return@LaunchedEffect
        while (true) {
            withFrameMillis { frameTime = it }
            if (!AppForeground.resumed) delay(250)
            delay(33) // 约 30fps
        }
    }

    CouiTheme(darkTheme = dark) {
        val backdrop = rememberCouiBackdrop()
        val hazeState = rememberHazeState()
        CompositionLocalProvider(LocalHazeState provides hazeState, LocalL provides l) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val mode = when {
                maxWidth < 600.dp -> LayoutMode.Compact
                maxWidth < 840.dp -> LayoutMode.Medium
                else -> LayoutMode.Expanded
            }
            // 背景层只渲染一次；玻璃开启时作 Haze source 供卡片/底栏逐卡模糊，同时作 COUI backdrop 源
            Box(
                Modifier.fillMaxSize().couiBackdrop(backdrop)
                    .then(if (glass) Modifier.hazeSource(hazeState) else Modifier)
            ) {
                BackgroundLayer(dark, accent, if (dynamicBg) frameTime else 0L, particles)
            }

            // beta.7: 底栏改高并明显上移，内容底部留白按档同步，避免最后一张卡被底栏遮住
            val bottomPad = when (mode) {
                LayoutMode.Expanded -> 16.dp
                LayoutMode.Medium -> 124.dp
                LayoutMode.Compact -> 116.dp
            }
            val onLanguage: (Int) -> Unit = { v ->
                language = v; Prefs.language = v
                (ctx as? ComponentActivity)?.recreate()
            }
            if (mode == LayoutMode.Expanded) {
                Row(Modifier.fillMaxSize().statusBarsPadding()) {
                    NavRail(pagerState, accent, dark, glass, text, sub)
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        PagePager(pagerState, glass, dark, text, sub, accent, mode, bottomPad, backdrop,
                            darkMode, { darkMode = it; Prefs.darkMode = it },
                            { glass = it; Prefs.glass = it },
                            dynamicBg, { dynamicBg = it; Prefs.dynamicBg = it },
                            language, onLanguage)
                    }
                }
            } else {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
                    PagePager(pagerState, glass, dark, text, sub, accent, mode, bottomPad, backdrop,
                        darkMode, { darkMode = it; Prefs.darkMode = it },
                        { glass = it; Prefs.glass = it },
                        dynamicBg, { dynamicBg = it; Prefs.dynamicBg = it },
                        language, onLanguage)
                    // 悬浮胶囊底栏：覆盖在内容之上，指示器由 Pager 连续偏移驱动，可按住拖动带动页面
                    FloatingBottomBar(
                        pagerState = pagerState,
                        accent = accent, dark = dark, glass = glass, sub = sub, mode = mode,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun PagePager(
    pagerState: PagerState,
    glass: Boolean, dark: Boolean, text: Color, sub: Color, accent: Color,
    mode: LayoutMode, bottomPad: Dp,
    backdrop: com.itos.coui.backdrop.CouiBackdrop,
    darkMode: Int, onDarkMode: (Int) -> Unit,
    onGlass: (Boolean) -> Unit,
    dynamicBg: Boolean, onDynamicBg: (Boolean) -> Unit,
    language: Int, onLanguage: (Int) -> Unit
) {
    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = Modifier.fillMaxSize()
    ) { p ->
        when (p) {
            0 -> HomePage(glass, dark, text, sub, accent, mode, bottomPad)
            1 -> CustomPage(glass, dark, text, sub, accent, mode, bottomPad)
            else -> SettingsPage(
                glass, dark, text, sub, accent, mode, bottomPad,
                backdrop = backdrop,
                darkMode = darkMode, onDarkMode = onDarkMode, onGlass = onGlass,
                dynamicBg = dynamicBg, onDynamicBg = onDynamicBg,
                language = language, onLanguage = onLanguage
            )
        }
    }
}

// ---------------- 悬浮胶囊底栏（指示器与 Pager 同步，可拖动） ----------------

@Composable
private fun FloatingBottomBar(
    pagerState: PagerState,
    accent: Color, dark: Boolean, glass: Boolean, sub: Color, mode: LayoutMode,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val l = LocalL.current
    val labels = listOf(l.navHome, l.navCustomize, l.navSettings)
    val navIcons = listOf(R.drawable.ic_nav_home, R.drawable.ic_nav_custom, R.drawable.ic_nav_settings)
    val solid = if (dark) CardDark else CardLight
    val hazeState = LocalHazeState.current
    val useGlass = glass && hazeState != null
    val glassStyle = rememberGlassStyle(dark)
    // beta.9 按真机参考图（图标在上、文字在下、选中项整块胶囊高亮）再缩小：
    // 高 54dp（容纳图标+文字两行）、限宽 288dp（手机/平板竖屏同宽，居中悬浮，不再近满屏）；
    // 底距沿用 beta.7（平板竖屏 32dp、手机 26dp，叠加 navigationBarsPadding）
    val barHeight = 54.dp
    val barMaxWidth = 288.dp
    val barBottomExtra = if (mode == LayoutMode.Medium) 32.dp else 26.dp
    val barRadius = barHeight / 2
    // 拖动跟手：按 factor = 页宽 / 单项宽 放大，指示器与手指 1:1 同步（滑一个项宽 = 翻一页）。
    // beta.7 方向修正：右滑去右页（beta.6 符号反了，指示器与手指反向），故 scrollBy 取 +delta
    var barWidthPx by remember { mutableIntStateOf(0) }
    val dragState = rememberDraggableState { delta ->
        val pagePx = pagerState.layoutInfo.pageSize
        val itemPx = if (barWidthPx > 0) barWidthPx / labels.size else 0
        val factor = if (pagePx > 0 && itemPx > 0) pagePx.toFloat() / itemPx.toFloat() else 3f
        scope.launch { pagerState.scrollBy(delta * factor) }
    }
    Box(
        modifier.fillMaxWidth().navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = barBottomExtra),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            Modifier.widthIn(max = barMaxWidth).fillMaxWidth().height(barHeight)
                .onSizeChanged { barWidthPx = it.width }
                .shadow(6.dp, RoundedCornerShape(barRadius), clip = false)
                .clip(RoundedCornerShape(barRadius))
                .then(
                    if (useGlass) Modifier.hazeBlur(HazeInput.Sources(hazeState), glassStyle)
                    else Modifier.background(solid)
                )
                .border(1.dp, (if (dark) Color.White else Color.Black).copy(alpha = if (useGlass) 0.18f else 0.08f), RoundedCornerShape(barRadius))
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        // beta.7: 轻滑按手指方向翻页——右滑（正速度）去右页，左滑去左页
                        val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                        val target = when {
                            velocity > 900f -> floor(pos).toInt() + 1
                            velocity < -900f -> ceil(pos).toInt() - 1
                            else -> pos.roundToInt()
                        }.coerceIn(0, labels.lastIndex)
                        scope.launch { pagerState.animateScrollToPage(target) }
                    }
                )
        ) {
            val density = LocalDensity.current
            val itemWidth = maxWidth / labels.size
            val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
            // 滑动指示器：位置直接由 Pager 连续偏移驱动，与页面滑动实时同步
            Box(
                Modifier.offset {
                    IntOffset(with(density) { (itemWidth * pos).roundToPx() }, 0)
                }
                    .width(itemWidth).fillMaxHeight().padding(4.dp)
                    .clip(RoundedCornerShape(barRadius - 4.dp)).background(accent)
            )
            Row(Modifier.fillMaxSize()) {
                labels.forEachIndexed { i, label ->
                    val selected = pagerState.currentPage == i
                    val fg = if (selected) Color.White else sub
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            // 无 indication：按压不闪灰（beta.5）
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { scope.launch { pagerState.animateScrollToPage(i) } },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Image(
                                painterResource(navIcons[i]),
                                contentDescription = label,
                                modifier = Modifier.size(19.dp),
                                colorFilter = ColorFilter.tint(fg)
                            )
                            BasicText(
                                label,
                                style = TextStyle(
                                    color = fg,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------- 宽屏左侧导航轨（指示器与 Pager 同步） ----------------

@Composable
private fun NavRail(
    pagerState: PagerState,
    accent: Color, dark: Boolean, glass: Boolean, text: Color, sub: Color
) {
    val scope = rememberCoroutineScope()
    val l = LocalL.current
    val labels = listOf(l.navHome, l.navCustomize, l.navSettings)
    val solid = if (dark) CardDark else CardLight
    val hazeState = LocalHazeState.current
    val useGlass = glass && hazeState != null
    val glassStyle = rememberGlassStyle(dark)
    val itemHeight = 64.dp
    // beta.7: 与底栏同理——下滑去下页（正 delta 正 scrollBy），且按 页宽/单项高 放大跟手，
    // 旧 1:1 时手指滑一个项高页面只动一小截、方向还反
    val railDensity = LocalDensity.current
    val itemHeightPx = with(railDensity) { itemHeight.roundToPx() }
    val dragState = rememberDraggableState { delta ->
        val pagePx = pagerState.layoutInfo.pageSize
        val factor = if (pagePx > 0 && itemHeightPx > 0) pagePx.toFloat() / itemHeightPx.toFloat() else 3f
        scope.launch { pagerState.scrollBy(delta * factor) }
    }
    Box(
        Modifier.fillMaxHeight().padding(start = 16.dp, top = 16.dp, bottom = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.width(92.dp).height(itemHeight * labels.size + 10.dp)
                .shadow(6.dp, RoundedCornerShape(30.dp), clip = false)
                .clip(RoundedCornerShape(30.dp))
                .then(
                    if (useGlass) Modifier.hazeBlur(HazeInput.Sources(hazeState), glassStyle)
                    else Modifier.background(solid)
                )
                .border(1.dp, (if (dark) Color.White else Color.Black).copy(alpha = if (useGlass) 0.18f else 0.08f), RoundedCornerShape(30.dp))
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity ->
                        // beta.7: 下滑（正速度）去下页，上滑去上页
                        val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                        val target = when {
                            velocity > 900f -> floor(pos).toInt() + 1
                            velocity < -900f -> ceil(pos).toInt() - 1
                            else -> pos.roundToInt()
                        }.coerceIn(0, labels.lastIndex)
                        scope.launch { pagerState.animateScrollToPage(target) }
                    }
                )
                .padding(5.dp)
        ) {
            val density = LocalDensity.current
            val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
            Box(
                Modifier.offset {
                    IntOffset(0, with(density) { (itemHeight * pos).roundToPx() })
                }
                    .fillMaxWidth().height(itemHeight)
                    .clip(RoundedCornerShape(25.dp)).background(accent)
            )
            Column(Modifier.fillMaxSize()) {
                labels.forEachIndexed { i, label ->
                    val selected = pagerState.currentPage == i
                    Box(
                        Modifier.fillMaxWidth().height(itemHeight)
                            // 无 indication：按压不闪灰（beta.5）
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { scope.launch { pagerState.animateScrollToPage(i) } },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            label,
                            style = TextStyle(
                                color = if (selected) Color.White else sub,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    }
                }
            }
        }
    }
}

// ---------------- 自适应卡片排布：紧凑单列 / 中宽双列 ----------------

@Composable
private fun AdaptiveCards(mode: LayoutMode, cards: List<@Composable () -> Unit>) {
    if (mode == LayoutMode.Compact) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            cards.forEach { it() }
        }
    } else {
        // 1.1-beta 重编：LPT 瀑布流——按高度从大到小，把每张卡放到当前较矮的一列。
        // 顺序贪心会让最高的圆环卡独占左列、其余四张全挤到右列（主页横屏实测仍不平衡）；
        // LPT 让矮卡补到高卡下方，列内再按原顺序显示。高度未测出前按 320dp 估算；
        // 两列等宽，卡片高度与所在列无关，测一次即收敛。
        val density = LocalDensity.current
        val heights = remember { mutableStateMapOf<Int, Int>() }
        val spacingPx = with(density) { 16.dp.roundToPx() }
        val defaultH = with(density) { 320.dp.roundToPx() }
        val leftIdx = ArrayList<Int>()
        val rightIdx = ArrayList<Int>()
        var leftH = 0
        var rightH = 0
        cards.indices.sortedByDescending { heights[it] ?: defaultH }.forEach { idx ->
            val h = heights[idx] ?: defaultH
            if (leftH <= rightH) {
                leftIdx.add(idx); leftH += h + spacingPx
            } else {
                rightIdx.add(idx); rightH += h + spacingPx
            }
        }
        leftIdx.sort()
        rightIdx.sort()
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                leftIdx.forEach { idx ->
                    Box(Modifier.onSizeChanged { heights[idx] = it.height }) { cards[idx]() }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                rightIdx.forEach { idx ->
                    Box(Modifier.onSizeChanged { heights[idx] = it.height }) { cards[idx]() }
                }
            }
        }
    }
}

@Composable
private fun PageScaffold(mode: LayoutMode, bottomPad: Dp, content: @Composable () -> Unit) {
    val maxW = when (mode) {
        LayoutMode.Compact -> Dp.Unspecified
        LayoutMode.Medium -> 760.dp
        LayoutMode.Expanded -> 980.dp
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = maxW).fillMaxWidth().fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            content()
            Spacer(Modifier.height(bottomPad))
        }
    }
}

// ---------------- 主页 ----------------

@Composable
private fun HomePage(
    glass: Boolean, dark: Boolean, text: Color, sub: Color, accent: Color,
    mode: LayoutMode, bottomPad: Dp
) {
    val ctx = LocalContext.current
    val l = LocalL.current
    var remainSec by remember { mutableLongStateOf(TimerEngine.remainingSec(ctx)) }
    var phase by remember { mutableIntStateOf(Prefs.phase) }
    var round by remember { mutableIntStateOf(Prefs.round) }
    var running by remember { mutableStateOf(Prefs.running) }
    var targetSec by remember { mutableLongStateOf(TimerEngine.targetSec()) }
    var pauseMinutes by remember { mutableIntStateOf(Prefs.pauseMinutes) }
    var longBreakEnabled by remember { mutableStateOf(Prefs.longBreakEnabled) }
    var longBreakEvery by remember { mutableIntStateOf(Prefs.longBreakEvery) }
    var longBreakSeconds by remember { mutableIntStateOf(Prefs.longBreakSecondsCustom) }
    var pausedFor by remember { mutableStateOf(TimerEngine.isPausedFor()) }
    var pauseRemainMin by remember { mutableLongStateOf(TimerEngine.pauseRemainingMinutes()) }
    // 0.9.3-beta：主页未启动时计时器数字可直接编辑（一次性本轮时长），只作用接下来这一轮
    var oneOffMinText by remember { mutableStateOf("%02d".format(if (Prefs.oneOffWorkSec > 0) (Prefs.oneOffWorkSec / 60).toInt() else Prefs.workMinutes)) }
    var oneOffSecText by remember { mutableStateOf("%02d".format(if (Prefs.oneOffWorkSec > 0) (Prefs.oneOffWorkSec % 60).toInt() else 0)) }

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
            pauseRemainMin = TimerEngine.pauseRemainingMinutes()
            delay(250)
        }
    }

    val elapsed = (targetSec - remainSec).coerceAtLeast(0)
    val progress = if (targetSec > 0) (elapsed.toFloat() / targetSec).coerceIn(0f, 1f) else 0f
    val animProgress by animateFloatAsState(progress, tween(400), label = "ring")
    val ringSize = when (mode) {
        LayoutMode.Compact -> 220.dp
        LayoutMode.Medium -> 260.dp
        LayoutMode.Expanded -> 300.dp
    }

    val ringCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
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
                            // 未启动：计时器数字直接可编辑（一次性本轮时长）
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
                if (mode == LayoutMode.Compact) {
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PillButton(if (running) l.pause else l.start, accent, Color.White, Modifier.weight(1f)) {
                            if (running) {
                                TimerEngine.pause(ctx)
                                running = Prefs.running
                                remainSec = TimerEngine.remainingSec(ctx)
                            } else startWithOneOff()
                        }
                        // 计时中是停止，未计时（没开始/已停止/暂停）变进入休息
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
            }
        }
    }
    val controlCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GroupTitle(l.timerControl, text)
                PillButton(if (running) l.pause else l.start, accent, Color.White, Modifier.fillMaxWidth()) {
                    if (running) {
                        TimerEngine.pause(ctx)
                        running = Prefs.running
                        remainSec = TimerEngine.remainingSec(ctx)
                    } else startWithOneOff()
                }
                // 计时中是停止，未计时变进入休息（与主页 Compact/面板同步）
                PillButton(if (running) l.stop else l.restNow, sub.copy(alpha = 0.25f), text, Modifier.fillMaxWidth()) {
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
                BodyText(l.statusLine(if (phase == TimerEngine.PHASE_WORK) l.phaseWork else l.phaseRest, round, if (running) l.stateRunning else l.stateStopped), sub)
            }
        }
    }
    // beta.12: 暂停N分钟卡（主页可调时长；暂停中显示自动恢复倒计时与立即恢复）
    val pauseCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GroupTitle(l.pauseTitle, text)
                if (pausedFor) {
                    BodyText(l.pausedIn(pauseRemainMin), sub)
                    PillButton(l.resumeNow, accent, Color.White, Modifier.fillMaxWidth()) {
                        TimerEngine.resumeFromPause(ctx)
                        pausedFor = false
                        running = Prefs.running
                        remainSec = TimerEngine.remainingSec(ctx)
                    }
                } else {
                    NumberInputRow(l.pauseDurationLabel, pauseMinutes, l.unitMinute, 1..480, text, sub, accent) { v ->
                        pauseMinutes = v
                        Prefs.pauseMinutes = v
                    }
                    PillButton(l.pauseForMin(pauseMinutes), accent, Color.White, Modifier.fillMaxWidth()) {
                        TimerEngine.pauseFor(ctx, pauseMinutes)
                        pausedFor = TimerEngine.isPausedFor()
                        pauseRemainMin = TimerEngine.pauseRemainingMinutes()
                        running = Prefs.running
                        remainSec = TimerEngine.remainingSec(ctx)
                        phase = Prefs.phase
                        round = Prefs.round
                    }
                    BodyText(l.pauseHint, sub)
                }
            }
        }
    }
    val longBreakCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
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
    }
    val infoCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GroupTitle(l.howItWorks, text)
                BodyText(
                    l.howItWorksText(Prefs.workMinutes, Prefs.restSeconds.toInt()),
                    sub
                )
            }
        }
    }

    PageScaffold(mode, bottomPad) {
        PageTitle("A2EL", text)
        BodyText(l.appSubtitle, sub)
        if (mode == LayoutMode.Compact) {
            ringCard()
            pauseCard()
            longBreakCard()
            infoCard()
        } else {
            // 1.1-beta 重编4：主页横屏之前是写死的左圆环、右四卡（根本没走 AdaptiveCards），
            // 所以 LPT 瀑布流改了也没用，左边永远只有计时器；改走 AdaptiveCards，
            // LPT 会把矮卡补到圆环下面
            AdaptiveCards(mode, listOf(ringCard, controlCard, pauseCard, longBreakCard, infoCard))
        }
    }
}

// ---------------- 数字输入（时长编辑） ----------------

@Composable
internal fun NumberInputRow(
    label: String, value: Int, unit: String, range: IntRange,
    text: Color, sub: Color, accent: Color,
    step: Int = 1,
    onSave: (Int) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var input by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    // 未编辑时跟随外部值（步进器加减、其他入口改动）；编辑中不打断输入
    LaunchedEffect(value, focused) { if (!focused) input = value.toString() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ItemTitle(label, text)
        Spacer(Modifier.weight(1f))
        // 一体的胶囊步进器：同高 48dp、单边框、内部分隔线
        Row(
            Modifier.height(48.dp).clip(RoundedCornerShape(24.dp))
                .background(sub.copy(alpha = 0.14f))
                .border(1.dp, sub.copy(alpha = 0.35f), RoundedCornerShape(24.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepButton("−", text) { onSave((value - step).coerceIn(range)) }
            Box(Modifier.width(1.dp).height(24.dp).background(sub.copy(alpha = 0.25f)))
            Box(Modifier.width(56.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                BasicTextField(
                    value = input,
                    onValueChange = { v ->
                        input = v.filter { c -> c.isDigit() }.take(4)
                        // 即时保存：输入落在范围内就立刻生效，不用失焦或点完成
                        //（Liu 2026-12-12 定，提示语与完成按钮一并删掉）
                        val n = input.toIntOrNull()
                        if (n != null && n in range && n != value) onSave(n)
                    },
                    textStyle = TextStyle(color = text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().onFocusChanged {
                        focused = it.isFocused
                        // 失焦时把显示恢复为已保存的值（空输入/超范围输入不保存）
                        if (!it.isFocused) input = value.toString()
                    }
                )
            }
            Box(Modifier.width(1.dp).height(24.dp).background(sub.copy(alpha = 0.25f)))
            StepButton("+", text) { onSave((value + step).coerceIn(range)) }
        }
        Spacer(Modifier.width(8.dp))
        // 单位单行不换行、宽度按内容自适应（英文 "rounds"/"sec" 不会被压成竖排）
        BasicText(
            unit,
            style = TextStyle(color = sub, fontSize = 13.sp, fontWeight = FontWeight.Normal),
            maxLines = 1, softWrap = false,
            modifier = Modifier.widthIn(min = 28.dp)
        )
    }
}

/** 胶囊步进器两侧的加减区：定宽 44dp、满高、无独立底色（与容器一体） */
@Composable
private fun StepButton(label: String, text: Color, onClick: () -> Unit) {
    Box(
        Modifier.width(40.dp).fillMaxHeight().clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { BasicText(label, style = TextStyle(color = text, fontSize = 20.sp, fontWeight = FontWeight.Bold)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetChips(presets: List<Int>, current: Int, suffix: String, text: Color, sub: Color, accent: Color, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { p ->
            val sel = current == p
            Box(
                Modifier.clip(RoundedCornerShape(16.dp))
                    .background(if (sel) accent else sub.copy(alpha = 0.18f))
                    .clickable { onPick(p) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                BasicText("$p$suffix", style = TextStyle(color = if (sel) Color.White else text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

@Composable
private fun TextChips(labels: List<String>, selected: Int, text: Color, sub: Color, accent: Color, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, label ->
            val sel = selected == i
            Box(
                Modifier.clip(RoundedCornerShape(16.dp))
                    .background(if (sel) accent else sub.copy(alpha = 0.18f))
                    .clickable { onPick(i) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                BasicText(label, style = TextStyle(color = if (sel) Color.White else text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

/** 内置短铃声预设（均 ≤1 秒，res/raw 合成音；用 R.raw 引用防资源收缩误删；名称在 L.soundPresetNames 里本地化） */
private val BUNDLED_SOUND_RES = listOf(
    R.raw.snd_dingdong, R.raw.snd_drop, R.raw.snd_chime, R.raw.snd_wood,
    R.raw.snd_harp, R.raw.snd_bird, R.raw.snd_pluck, R.raw.snd_bowl
)

@Composable
private fun SmallTestChip(label: String, text: Color, sub: Color, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(14.dp))
            .background(sub.copy(alpha = 0.18f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        BasicText(label, style = TextStyle(color = text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
    }
}

/** 提醒反馈一组设置（休息开始/结束共用）：振动开关+预设+自定义节奏，铃声开关+预设+系统选择 */
@Composable
private fun FeedbackSection(
    title: String,
    vibOn: Boolean, onVib: (Boolean) -> Unit,
    preset: Int, onPreset: (Int) -> Unit,
    custom: String, onCustom: (String) -> Unit,
    soundOn: Boolean, onSound: (Boolean) -> Unit,
    soundUri: String, onSoundUri: (String) -> Unit,
    sounds: List<Pair<String, String>>,
    onPickCustomSound: () -> Unit,
    soundVolume: Int, onSoundVolume: (Int) -> Unit,
    text: Color, sub: Color, accent: Color, dark: Boolean
) {
    val ctx = LocalContext.current
    val l = LocalL.current
    var customText by remember(custom) { mutableStateOf(custom) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ItemTitle(title, text)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BodyText(l.vibrate, text)
            }
            Switch(checked = vibOn, onCheckedChange = onVib, colors = CouiSwitchDefaults.colors(accent, dark))
        }
        if (vibOn) {
            val labels = l.vibPresetNames + l.vibCustom
            val sel = if (preset in IslandNotifier.VIB_PRESETS.indices) preset else labels.lastIndex
            TextChips(labels, sel, text, sub, accent) { i ->
                onPreset(if (i == labels.lastIndex) -1 else i)
            }
            if (preset == -1) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(sub.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    BasicTextField(
                        value = customText,
                        onValueChange = { v -> customText = v.filter { it.isDigit() || it == ',' }.take(40) },
                        textStyle = TextStyle(color = text, fontSize = 15.sp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (IslandNotifier.parsePattern(customText) != null) onCustom(customText) else customText = custom
                        }),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.fillMaxWidth().onFocusChanged {
                            if (!it.isFocused) {
                                if (IslandNotifier.parsePattern(customText) != null) onCustom(customText) else customText = custom
                            }
                        }
                    )
                }
                HintText(l.vibCustomHint, sub)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SmallTestChip(l.testVibrate, text, sub) {
                    IslandNotifier.vibratePattern(ctx, IslandNotifier.patternFor(preset, if (preset == -1) customText else custom))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BodyText(l.sound, text)
            }
            Switch(checked = soundOn, onCheckedChange = onSound, colors = CouiSwitchDefaults.colors(accent, dark))
        }
        if (soundOn) {
            val labels = listOf(l.soundDefault) + sounds.map { it.first } + l.soundCustom
            val sel = when {
                soundUri.isEmpty() -> 0
                sounds.any { it.second == soundUri } -> sounds.indexOfFirst { it.second == soundUri } + 1
                else -> labels.lastIndex
            }
            TextChips(labels, sel, text, sub, accent) { i ->
                when {
                    i == 0 -> onSoundUri("")
                    i == labels.lastIndex -> onPickCustomSound()
                    else -> onSoundUri(sounds[i - 1].second)
                }
            }
            // 1.1-beta 重编：提示音独立音量（0–150%，步进 10%，可手输）；试听即按此音量放
            NumberInputRow(l.soundVolumeLabel, soundVolume, "%", 0..150, text, sub, accent, onSave = onSoundVolume, step = 10)
            HintText(l.soundVolumeHint, sub)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SmallTestChip(l.testSound, text, sub) {
                    IslandNotifier.playSound(ctx, soundUri)
                }
            }
        }
    }
}

// ---------------- 岛模拟预览 ----------------

/**
 * 系统图标芯片预览：青绿圆 + 深色四角星剪影（与真机小图标芯片一致，单色着色）。
 */
@Composable
private fun IslandIconPreview(sizeDp: Dp) {
    Box(
        Modifier.size(sizeDp).clip(CircleShape).background(Color(0xFF27897A)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painterResource(R.drawable.ic_stat_eye), LocalL.current.cdSystemIcon,
            Modifier.size(sizeDp * 0.66f),
            colorFilter = ColorFilter.tint(Color(0xFF14302A))
        )
    }
}

/**
 * 自定义彩色图标预览（beta.14）：展开态右侧大图标位，与 IslandNotifier.islandIcon 同源四种选择；
 * 纯文字无图。小米授予超级岛后同一图标还会经岛 pic 槽位在左侧显示。
 */
@Composable
private fun CustomIconPreview(iconChoice: Int, emoji: String, galleryTick: Int, sizeDp: Dp) {
    val ctx = LocalContext.current
    when (iconChoice) {
        1 -> {
            val bmp = remember(emoji) { IslandNotifier.emojiBitmap(emoji.trim()) }
            if (bmp != null) {
                Image(bmp.asImageBitmap(), LocalL.current.cdEmojiIcon, Modifier.size(sizeDp).clip(RoundedCornerShape(10.dp)))
            } else {
                BasicText(emoji.ifBlank { "👀" }, style = TextStyle(fontSize = (sizeDp.value * 0.6f).sp))
            }
        }
        2 -> { /* 纯文字：无图标 */ }
        3 -> {
            val bmp = remember(galleryTick) {
                val f = IslandNotifier.galleryIconFile(ctx)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            }
            if (bmp != null) {
                Image(bmp.asImageBitmap(), LocalL.current.cdGalleryIcon, Modifier.size(sizeDp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
            } else {
                Image(painterResource(R.drawable.ic_island_eye), LocalL.current.cdDefaultIcon, Modifier.size(sizeDp).clip(RoundedCornerShape(10.dp)))
            }
        }
        else -> Image(painterResource(R.drawable.ic_island_eye), LocalL.current.cdDefaultIcon, Modifier.size(sizeDp).clip(RoundedCornerShape(10.dp)))
    }
}

/**
 * 岛模拟预览：按真机实际渲染绘制（Liu 2026-12-03 收尾对齐）。
 * 胶囊：黑底白四角星 + 提示语。展开：深色卡，左青绿芯片（四角星）+ 两行字
 * （标题 / 「看向 6 米外 · 剩余 0:XX」），右侧圆角方形自定义图标，
 * 灰色进度线，跳过/暂停并列按钮。字段与 IslandNotifier 实际发送同源。
 */
@Composable
private fun IslandPreview(
    prompt: String, emoji: String, iconChoice: Int, galleryTick: Int,
    effectiveRestSec: Long, text: Color, sub: Color
) {
    // 与 IslandNotifier.displayTitle() 同源（beta.9）：标题只用提示语，emoji 只进左侧图标位
    val l = LocalL.current
    val title = prompt.ifBlank { l.defaultPrompt }
    // 与 IslandNotifier.showRest 的 text 同源（真机内容行带小倒计时，每秒走字；预览显示满格）
    val content = l.restContent(l.restTip(Prefs.round), effectiveRestSec)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupTitle(l.islandPreviewTitle, text)
        // 胶囊态（小岛，beta.12 左右分侧）：图标在左、提示语在右
        HintText(l.capsuleLabel, sub)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
                .background(Color(0xFF111111).copy(alpha = 0.92f))
                .height(38.dp).padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // 真机胶囊：白色四角星直接压黑底（无青绿圆）
                Image(painterResource(R.drawable.ic_stat_eye), LocalL.current.cdCapsuleIcon, Modifier.size(22.dp), colorFilter = ColorFilter.tint(Color.White))
                Spacer(Modifier.weight(1f))
                BasicText(IslandNotifier.capsuleText(0), style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
            }
        }
        // 展开态：按真机展开卡形状——左图标+两行字，进度线，整宽跳过按钮，右侧无图标
        HintText(l.expandedLabel, sub)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF1A1A1A).copy(alpha = 0.95f))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IslandIconPreview(44.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        BasicText(title, style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                        BasicText(content, style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp))
                    }
                    // 右侧大图标位（彩色自定义图标，真机为圆角方形）
                    CustomIconPreview(iconChoice, emoji, galleryTick, 44.dp)
                }
                // 真机灰色进度线（系统模板轨道，粗细不可改）
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF8A8A8A)))
                // 并列按钮（beta.12：跳过休息+暂停N分钟；真机按钮文字色跟随系统，预览用白色）
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(20.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(l.skipRest, style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium))
                    }
                    Box(
                        Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(20.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(l.pauseForMin(Prefs.pauseMinutes), style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium))
                    }
                }
            }
        }
        HintText(l.previewHint, sub)
    }
}

// ---------------- 自定义页 ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomPage(
    glass: Boolean, dark: Boolean, text: Color, sub: Color, accent: Color,
    mode: LayoutMode, bottomPad: Dp
) {
    val ctx = LocalContext.current
    val l = LocalL.current
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf(Prefs.islandPrompt) }
    var vibrate by remember { mutableStateOf(Prefs.vibrate) }
    var restEndVibrate by remember { mutableStateOf(Prefs.restEndVibrate) }
    var restStartSound by remember { mutableStateOf(Prefs.restStartSound) }
    var restEndSound by remember { mutableStateOf(Prefs.restEndSound) }
    var vibPresetStart by remember { mutableIntStateOf(Prefs.vibPresetStart) }
    var vibPresetEnd by remember { mutableIntStateOf(Prefs.vibPresetEnd) }
    var vibCustomStart by remember { mutableStateOf(Prefs.vibCustomStart) }
    var vibCustomEnd by remember { mutableStateOf(Prefs.vibCustomEnd) }
    var soundUriStart by remember { mutableStateOf(Prefs.soundUriStart) }
    var soundUriEnd by remember { mutableStateOf(Prefs.soundUriEnd) }
    var soundVolumePct by remember { mutableStateOf(Prefs.soundVolumePct) }
    val sysSounds = l.soundPresetNames.zip(BUNDLED_SOUND_RES) { name, res -> name to "android.resource://com.charles.a2el/$res" }

    fun ringtonePickerIntent(existing: String): android.content.Intent {
        val intent = android.content.Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER)
        intent.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_NOTIFICATION)
        intent.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, l.ringtonePickerTitle)
        intent.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        intent.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
        if (existing.isNotEmpty()) {
            intent.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, android.net.Uri.parse(existing))
        }
        return intent
    }
    val soundPickerStart = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        @Suppress("DEPRECATION")
        val uri = result.data?.getParcelableExtra<android.net.Uri>(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (uri != null) { soundUriStart = uri.toString(); Prefs.soundUriStart = soundUriStart }
    }
    val soundPickerEnd = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        @Suppress("DEPRECATION")
        val uri = result.data?.getParcelableExtra<android.net.Uri>(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (uri != null) { soundUriEnd = uri.toString(); Prefs.soundUriEnd = soundUriEnd }
    }
    var iconChoice by remember { mutableIntStateOf(Prefs.islandIconChoice) }
    var emoji by remember { mutableStateOf(Prefs.islandEmoji) }
    var workMinutes by remember { mutableIntStateOf(Prefs.workMinutes) }
    var restSeconds by remember { mutableIntStateOf(Prefs.restSecondsCustom) }
    var galleryTick by remember { mutableIntStateOf(0) }
    var galleryMsg by remember { mutableStateOf<String?>(null) }
    var kaomojiOpen by remember { mutableStateOf(false) }
    val presets = l.promptPresets // 用户数据，保持原样

    val pickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { saveGalleryIcon(ctx, uri) }
                if (ok) {
                    iconChoice = 3
                    Prefs.islandIconChoice = 3
                    galleryTick++
                    galleryMsg = l.gallerySaved
                } else {
                    galleryMsg = l.galleryFailed
                }
            }
        }
    }

    val previewCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IslandPreview(prompt, emoji, iconChoice, galleryTick, restSeconds.toLong(), text, sub)
                // 0.9-beta：测试弹岛入口从设置诊断卡移到自定义页（与预览同卡）
                PillButton(l.testIsland, accent, Color.White, Modifier.fillMaxWidth()) {
                    IslandNotifier.showTest(ctx)
                }
            }
        }
    }
    val durationCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GroupTitle(l.durationTitle, text)
                NumberInputRow(l.workDuration, workMinutes, l.unitMinute, 1..120, text, sub, accent) { v ->
                    workMinutes = v; Prefs.workMinutes = v; TimerEngine.onDurationChanged(ctx)
                }
                PresetChips(listOf(15, 20, 25, 30), workMinutes, l.unitMinute, text, sub, accent) { v ->
                    workMinutes = v; Prefs.workMinutes = v; TimerEngine.onDurationChanged(ctx)
                }
                NumberInputRow(l.restDuration, restSeconds, l.unitSecond, 5..300, text, sub, accent) { v ->
                    restSeconds = v; Prefs.restSecondsCustom = v; TimerEngine.onDurationChanged(ctx)
                }
                PresetChips(listOf(10, 20, 30, 60), restSeconds, l.unitSecond, text, sub, accent) { v ->
                    restSeconds = v; Prefs.restSecondsCustom = v; TimerEngine.onDurationChanged(ctx)
                }
                HintText(l.durationHint, sub)
            }
        }
    }
    val promptCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle(l.promptTitle, text)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { p ->
                        val sel = prompt == p
                        Box(
                            Modifier.clip(RoundedCornerShape(16.dp))
                                .background(if (sel) accent else sub.copy(alpha = 0.18f))
                                .clickable { prompt = p; Prefs.islandPrompt = p }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            BasicText(p, style = TextStyle(color = if (sel) Color.White else text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
                HintText(l.promptHint, sub)
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .border(1.dp, sub.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(12.dp)
                ) {
                    BasicTextField(
                        value = prompt,
                        onValueChange = { val v = it.take(60); prompt = v; Prefs.islandPrompt = v },
                        textStyle = TextStyle(color = text, fontSize = 15.sp)
                    )
                }
                // 颜文字与符号预设：默认折叠，点开弹出面板点选追加（beta.5）
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable { kaomojiOpen = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ItemTitle(l.kaomojiTitle, text)
                    Spacer(Modifier.weight(1f))
                    BodyText(l.expand, accent)
                }
            }
        }
    }
    val iconCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle(l.iconTitle, text)
                val options = listOf(l.iconDefault, l.iconEmoji, l.iconTextOnly, l.iconGallery)
                options.forEachIndexed { i, label ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (iconChoice == i) accent.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable { iconChoice = i; Prefs.islandIconChoice = i }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(18.dp).clip(CircleShape)
                                .border(2.dp, accent, CircleShape)
                                .background(if (iconChoice == i) accent else Color.Transparent)
                        )
                        Spacer(Modifier.size(10.dp))
                        ItemTitle(label, text)
                    }
                }
                if (iconChoice == 1) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .border(1.dp, sub.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(12.dp)
                    ) {
                        BasicTextField(
                            value = emoji,
                            onValueChange = { emoji = it; Prefs.islandEmoji = it },
                            textStyle = TextStyle(color = text, fontSize = 18.sp)
                        )
                    }
                    HintText(l.iconEmojiHint, sub)
                }
                if (iconChoice == 2) {
                    HintText(l.iconTextHint, sub)
                }
                if (iconChoice == 3) {
                    val bmp = remember(galleryTick) {
                        val f = IslandNotifier.galleryIconFile(ctx)
                        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = LocalL.current.cdGalleryIcon,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                    .background(sub.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) { BodyText(l.noImage, sub) }
                        }
                        PillButton(l.pickFromGallery, accent, Color.White, Modifier.weight(1f)) {
                            pickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    }
                    galleryMsg?.let { HintText(it, accent) }
                    HintText(l.galleryHint, sub)
                }
            }
        }
    }
    val feedbackCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GroupTitle(l.soundTitle, text)
                FeedbackSection(
                    title = l.feedbackStartTitle,
                    vibOn = vibrate, onVib = { vibrate = it; Prefs.vibrate = it },
                    preset = vibPresetStart, onPreset = { vibPresetStart = it; Prefs.vibPresetStart = it },
                    custom = vibCustomStart, onCustom = { vibCustomStart = it; Prefs.vibCustomStart = it },
                    soundOn = restStartSound, onSound = { restStartSound = it; Prefs.restStartSound = it },
                    soundUri = soundUriStart, onSoundUri = { soundUriStart = it; Prefs.soundUriStart = it },
                    sounds = sysSounds,
                    onPickCustomSound = { soundPickerStart.launch(ringtonePickerIntent(soundUriStart)) },
                    soundVolume = soundVolumePct, onSoundVolume = { soundVolumePct = it; Prefs.soundVolumePct = it },
                    text = text, sub = sub, accent = accent, dark = dark
                )
                FeedbackSection(
                    title = l.feedbackEndTitle,
                    vibOn = restEndVibrate, onVib = { restEndVibrate = it; Prefs.restEndVibrate = it },
                    preset = vibPresetEnd, onPreset = { vibPresetEnd = it; Prefs.vibPresetEnd = it },
                    custom = vibCustomEnd, onCustom = { vibCustomEnd = it; Prefs.vibCustomEnd = it },
                    soundOn = restEndSound, onSound = { restEndSound = it; Prefs.restEndSound = it },
                    soundUri = soundUriEnd, onSoundUri = { soundUriEnd = it; Prefs.soundUriEnd = it },
                    sounds = sysSounds,
                    onPickCustomSound = { soundPickerEnd.launch(ringtonePickerIntent(soundUriEnd)) },
                    soundVolume = soundVolumePct, onSoundVolume = { soundVolumePct = it; Prefs.soundVolumePct = it },
                    text = text, sub = sub, accent = accent, dark = dark
                )
            }
        }
    }

    PageScaffold(mode, bottomPad) {
        PageTitle(l.navCustomize, text)
        previewCard()
        AdaptiveCards(mode, listOf(durationCard, promptCard, iconCard, feedbackCard))
        HintText(l.settingsAppliedHint, sub)
    }

    // 颜文字与符号面板：点选追加到提示语末尾（上限 60 字，英文短句+颜文字也够），可连续点选，岛预览实时同步
    if (kaomojiOpen) {
        Dialog(onDismissRequest = { kaomojiOpen = false }) {
            Box(
                Modifier.clip(RoundedCornerShape(20.dp))
                    .background(if (dark) CardDark else CardLight)
                    .padding(18.dp)
            ) {
                // beta.7: 预设拓展后条目变多，面板限高可滚动，避免溢出屏幕
                Column(
                    Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GroupTitle(l.kaomojiTitle, text)
                    HintText(l.kaomojiDialogHint, sub)
                    ItemTitle(l.kaomojiLabel, text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KAOMOJI_PRESETS.forEach { item ->
                            Box(
                                Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(sub.copy(alpha = 0.18f))
                                    .clickable {
                                        val v = (prompt + item).take(60)
                                        prompt = v; Prefs.islandPrompt = v
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                BasicText(item, style = TextStyle(color = text, fontSize = 14.sp))
                            }
                        }
                    }
                    ItemTitle(l.symbolLabel, text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SYMBOL_PRESETS.forEach { item ->
                            Box(
                                Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(sub.copy(alpha = 0.18f))
                                    .clickable {
                                        val v = (prompt + item).take(60)
                                        prompt = v; Prefs.islandPrompt = v
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                BasicText(item, style = TextStyle(color = text, fontSize = 16.sp))
                            }
                        }
                    }
                    BodyText(l.currentPrompt(prompt), sub)
                    PillButton(l.done, accent, Color.White, Modifier.fillMaxWidth()) { kaomojiOpen = false }
                }
            }
        }
    }
}

/**
 * 颜文字预设（beta.7 拓展：前段为 beta.5 的护眼/放松/元气向，后段补 X岛/A岛揭示板经典款——
 * 参考揭示板常用颜文字（´・ω・`、ﾟ∀ﾟ、´∀`、・∀・、´_ゝ` 等 2ch 系）与躺平/睡颜，
 * 长度均控制在约 10 字内，方便拼进 60 字提示语上限）
 */
private val KAOMOJI_PRESETS = listOf(
    "(´꒳`)",
    "(๑•̀ㅂ•́)و✧",
    "(◕‿◕)",
    "(˶ᵔᵕᵔ˶)",
    "(•̀ᴗ•́)و",
    "(´▽`)",
    "(◡‿◡)",
    "(¬‿¬)",
    "(✿◠‿◠)",
    "(๑˃̵ᴗ˂̵)و",
    "(˘▽˘)",
    "(◠‿◠)",
    "(≧▽≦)",
    "(๑•̀ω•́)",
    // —— 揭示板经典款（beta.7 新增）——
    "(´・ω・`)",
    "(ﾟ∀ﾟ)",
    "(´∀`)",
    "(・∀・)",
    "(´ω`)",
    "(´∀｀)",
    "(´ー`)",
    "(´-ω-`)",
    "( ˘ω˘)",
    "( ˘ω˘)ｽﾔｧ",
    "(´_ゝ`)",
    "(｀・ω・´)",
    "(´･ω･`)",
    "(´・_・`)",
    "(ゝ∀･)",
    "(σﾟ∀ﾟ)σ",
    "(´艸`)",
    "(´ﾟдﾟ`)",
    "(;´Д`)",
    "(´д`)",
    "(´Д`)",
    "(ﾟДﾟ)",
    "(´；ω；`)",
    "(´・∀・`)",
    "(｀∀´)",
    "(・ω・)",
    "(´ω｀)",
    "_( :з」∠)_"
)

/** 符号预设（单字符号，beta.7 拓展；beta.8 删雪花 ❄——真机上被渲染成彩色 emoji，与其余单色符号不一致） */
private val SYMBOL_PRESETS = listOf(
    "★", "☆", "✧", "✦", "♡", "♥", "♪", "♫",
    "☀", "☾", "✿", "❀", "◉", "◎", "❁", "✺",
    "✩", "☁", "☂", "♨", "❧", "◐", "◑",
    "●", "○", "◆", "◇", "♠", "♣", "♦", "❖"
)

private fun saveGalleryIcon(ctx: Context, uri: Uri): Boolean {
    return try {
        val input = ctx.contentResolver.openInputStream(uri) ?: return false
        val src = input.use { BitmapFactory.decodeStream(it) } ?: return false
        val side = minOf(src.width, src.height)
        val cropped = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, 256, 256, true)
        FileOutputStream(IslandNotifier.galleryIconFile(ctx)).use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        true
    } catch (e: Exception) {
        false
    }
}

// ---------------- 设置页 ----------------

@Composable
private fun SettingsPage(
    glass: Boolean, dark: Boolean, text: Color, sub: Color, accent: Color,
    mode: LayoutMode, bottomPad: Dp,
    backdrop: com.itos.coui.backdrop.CouiBackdrop,
    darkMode: Int, onDarkMode: (Int) -> Unit,
    onGlass: (Boolean) -> Unit,
    dynamicBg: Boolean, onDynamicBg: (Boolean) -> Unit,
    language: Int, onLanguage: (Int) -> Unit
) {
    val ctx = LocalContext.current
    val l = LocalL.current
    var rootEnhance by remember { mutableStateOf(Prefs.rootEnhance) }
    var longOffPrompt by remember { mutableStateOf(Prefs.longOffPrompt) }
    var longOffThresholdMin by remember { mutableIntStateOf(Prefs.longOffThresholdMin) }
    // 睡眠时段（1.0-beta）
    var sleepEnabled by remember { mutableStateOf(Prefs.sleepEnabled) }
    var sleepStartHour by remember { mutableIntStateOf(Prefs.sleepStartMin / 60) }
    var sleepStartMinute by remember { mutableIntStateOf(Prefs.sleepStartMin % 60) }
    var sleepEndHour by remember { mutableIntStateOf(Prefs.sleepEndMin / 60) }
    var sleepEndMinute by remember { mutableIntStateOf(Prefs.sleepEndMin % 60) }
    // 全屏悬浮提醒（1.0.1）
    var overlayEnabled by remember { mutableStateOf(Prefs.overlayEnabled) }
    var overlaySizeDp by remember { mutableIntStateOf(Prefs.overlaySizeDp) }
    var overlayIconMode by remember { mutableIntStateOf(Prefs.overlayIconMode) }
    // 🍊彩蛋：关于页版本号连点 10 次（2 秒内）掉落；orangeRainKey 变化即重播一次
    var versionTaps by remember { mutableIntStateOf(0) }
    var lastVersionTapMs by remember { mutableLongStateOf(0L) }
    var orangeRainKey by remember { mutableIntStateOf(0) }
    var bootAutoStart by remember { mutableStateOf(Prefs.bootAutoStart) }
    var tileMsg by remember { mutableStateOf<String?>(null) }
    var rootState by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    // beta.11: 从系统设置页返回（ON_RESUME）时刷新权限状态，避免要切页才显示「已允许」
    var permTick by remember { mutableIntStateOf(0) }
    DisposableEffect(ctx) {
        val owner = ctx as? ComponentActivity
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permTick++
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(Prefs.exportJson().toByteArray()) }
                msg = l.backupExported
            } catch (e: Exception) { msg = l.backupExportFailed }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val s = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                val restored = Prefs.importJson(s)
                msg = if (restored) l.restoreOk() else l.backupBadFormat
                if (restored) TimerEngine.onDurationChanged(ctx)
            } catch (e: Exception) { msg = l.backupImportFailed }
        }
    }

    val appearanceCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GroupTitle(l.appearance, text)
                SegmentedControl(
                    modifier = Modifier.fillMaxWidth(),
                    labels = listOf(l.themeSystem, l.themeLight, l.themeDark),
                    selectedIndex = darkMode,
                    onSelected = onDarkMode,
                    backdrop = backdrop,
                    dark = dark,
                    indicatorColor = accent,
                    themeTint = accent
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        ItemTitle(l.frostedGlass, text)
                        BodyText(l.frostedGlassDesc, sub)
                    }
                    Switch(checked = glass, onCheckedChange = onGlass, colors = CouiSwitchDefaults.colors(accent, dark))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        ItemTitle(l.dynamicBg, text)
                        BodyText(l.dynamicBgDesc, sub)
                    }
                    Switch(checked = dynamicBg, onCheckedChange = onDynamicBg, colors = CouiSwitchDefaults.colors(accent, dark))
                }
            }
        }
    }
    val languageCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GroupTitle(l.languageTitle, text)
                SegmentedControl(
                    modifier = Modifier.fillMaxWidth(),
                    labels = listOf(l.langSystem, l.langZh, l.langEn),
                    selectedIndex = language,
                    onSelected = onLanguage,
                    backdrop = backdrop,
                    dark = dark,
                    indicatorColor = accent,
                    themeTint = accent
                )
            }
        }
    }
    val permCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle(l.permissions, text)
                // 读取 permTick 使 ON_RESUME 后重组并重读各权限状态（beta.11）
                @Suppress("UNUSED_VARIABLE") val refreshTick = permTick
                PermRow(ctx, l.permNotifications, notifGranted(ctx), text, sub, accent) {
                    if (Build.VERSION.SDK_INT >= 33) {
                        (ctx as? ComponentActivity)?.requestPermissions(
                            arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                    } else openAppSettings(ctx)
                }
                PermRow(ctx, l.permExactAlarm, exactAlarmGranted(ctx), text, sub, accent) {
                    if (Build.VERSION.SDK_INT >= 31) {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:${ctx.packageName}")))
                    }
                }
                PermRow(ctx, l.permBattery, batteryOk(ctx), text, sub, accent) {
                    try {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${ctx.packageName}")))
                    } catch (e: Exception) { openAppSettings(ctx) }
                }
                // beta.17 收尾：焦点通知与实时通知合并为一行（平板无岛硬件也不冗余）
                PermRow(ctx, l.permIsland, promotedGranted(ctx), text, sub, accent) { openNotifSettings(ctx) }
                PermRow(ctx, l.permAppSettings, null, text, sub, accent) { openAppSettings(ctx) }
                HintText(l.permHint, sub)
            }
        }
    }
    val enhanceCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle(l.enhance, text)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        ItemTitle(l.rootEnhance, text)
                        BodyText(l.rootEnhanceDesc, sub)
                    }
                    Switch(checked = rootEnhance, onCheckedChange = {
                        rootEnhance = it; Prefs.rootEnhance = it
                        if (!it) { bootAutoStart = false; Prefs.bootAutoStart = false }
                        if (it) {
                            rootState = l.checking
                            Thread {
                                val r = Privilege.hasRoot()
                                val s = Privilege.hasShizuku(ctx)
                                rootState = l.rootStatus(r, s)
                            }.start()
                        }
                    }, colors = CouiSwitchDefaults.colors(accent, dark))
                }
                rootState?.let { HintText(it, sub) }
                // beta.8: 开机自动开始计时——仅 root 增强开启时可打开（关增强时整行变灰且自动关闭本开关）
                Row(
                    Modifier.fillMaxWidth().alpha(if (rootEnhance) 1f else 0.4f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        ItemTitle(l.bootAutoStart, text)
                        BodyText(
                            if (rootEnhance) l.bootAutoStartOn else l.bootAutoStartOff,
                            sub
                        )
                    }
                    Switch(checked = bootAutoStart && rootEnhance, onCheckedChange = {
                        if (rootEnhance) { bootAutoStart = it; Prefs.bootAutoStart = it }
                    }, colors = CouiSwitchDefaults.colors(accent, dark))
                }
            }
        }
    }
    val longOffCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle(l.longOffTitle, text)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        ItemTitle(l.longOffPrompt, text)
                        BodyText(l.longOffPromptDesc, sub)
                    }
                    Switch(checked = longOffPrompt, onCheckedChange = {
                        longOffPrompt = it; Prefs.longOffPrompt = it
                    }, colors = CouiSwitchDefaults.colors(accent, dark))
                }
                if (longOffPrompt) {
                    NumberInputRow(l.longOffThreshold, longOffThresholdMin, l.unitMinute, 1..30, text, sub, accent) { v ->
                        longOffThresholdMin = v; Prefs.longOffThresholdMin = v
                    }
                    HintText(l.longOffHint, sub)
                }
            }
        }
    }
    val sleepCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle(l.sleepTitle, text)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        // 1.1-beta：删掉与卡片组标题重复的「Sleep window」行标题，只留说明
                        BodyText(l.sleepDesc, sub)
                    }
                    Switch(checked = sleepEnabled, onCheckedChange = {
                        sleepEnabled = it; Prefs.sleepEnabled = it
                        if (!it) {
                            // 关闭睡眠时段：清睡眠态、取消睡眠结束闹钟与问候通知；
                            // 计时不自动恢复，需手动开始
                            Prefs.sleepSuspended = false
                            Prefs.sleepAwaitingStart = false
                            TimerEngine.cancelSleepEndAlarm(ctx)
                            IslandNotifier.cancelMorning(ctx)
                        }
                    }, colors = CouiSwitchDefaults.colors(accent, dark))
                }
                if (sleepEnabled) {
                    TimeInputRow(l.sleepStartLabel, sleepStartHour, sleepStartMinute, text, sub) { h, m ->
                        sleepStartHour = h; sleepStartMinute = m; Prefs.sleepStartMin = h * 60 + m
                    }
                    TimeInputRow(l.sleepEndLabel, sleepEndHour, sleepEndMinute, text, sub) { h, m ->
                        sleepEndHour = h; sleepEndMinute = m; Prefs.sleepEndMin = h * 60 + m
                    }
                    HintText(l.sleepHint, sub)
                }
            }
        }
    }
    val overlayCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle(l.overlayTitle, text)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        BodyText(l.overlayDesc, sub)
                    }
                    Switch(checked = overlayEnabled, onCheckedChange = {
                        overlayEnabled = it; Prefs.overlayEnabled = it
                        if (it && !Settings.canDrawOverlays(ctx)) {
                            try {
                                ctx.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:" + ctx.packageName)
                                    )
                                )
                            } catch (e: Exception) { }
                        }
                        if (!it) OverlayReminder.hide(ctx)
                    }, colors = CouiSwitchDefaults.colors(accent, dark))
                }
                if (overlayEnabled) {
                    // permTick 变化（从系统设置返回）时重读权限状态
                    val hasPerm = remember(permTick) { Settings.canDrawOverlays(ctx) }
                    if (!hasPerm) HintText(l.overlayPermNeeded, accent)
                    NumberInputRow(l.overlaySize, overlaySizeDp, "dp", 120..220, text, sub, accent, step = 10) { v ->
                        overlaySizeDp = v; Prefs.overlaySizeDp = v
                    }
                    SegmentedControl(
                        modifier = Modifier.fillMaxWidth(),
                        labels = listOf(l.overlayIconBg, l.overlayIconBeside, l.overlayIconHidden),
                        selectedIndex = overlayIconMode,
                        onSelected = { overlayIconMode = it; Prefs.overlayIconMode = it },
                        backdrop = backdrop,
                        dark = dark,
                        indicatorColor = accent,
                        themeTint = accent
                    )
                    PillButton(l.overlayResetPos, sub.copy(alpha = 0.25f), text, Modifier.fillMaxWidth()) {
                        OverlayReminder.resetPosition(ctx)
                    }
                    HintText(l.overlayHint, sub)
                }
            }
        }
    }
    val tileCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle(l.tileTitle, text)
                BodyText(l.tileDesc, sub)
                PillButton(l.addTile, accent, Color.White, Modifier.fillMaxWidth()) {
                    if (Build.VERSION.SDK_INT >= 33) {
                        try {
                            val sbm = ctx.getSystemService(Context.STATUS_BAR_SERVICE) as StatusBarManager
                            sbm.requestAddTileService(
                                ComponentName(ctx, TimerTileService::class.java),
                                l.tileLabel,
                                Icon.createWithResource(ctx, R.drawable.ic_stat_eye),
                                ContextCompat.getMainExecutor(ctx),
                                object : Consumer<Int> {
                                    override fun accept(result: Int) {
                                        tileMsg = when (result) {
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> l.tileAlready
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> l.tileAdded
                                            else -> l.tileNotAdded
                                        }
                                    }
                                }
                            )
                        } catch (e: Exception) {
                            tileMsg = l.tileAddFailed
                        }
                    } else {
                        tileMsg = l.tileAddManual
                    }
                }
                tileMsg?.let { BodyText(it, accent) }
            }
        }
    }
    val backupCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle(l.backupTitle, text)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillButton(l.exportBackup, accent, Color.White, Modifier.weight(1f)) { exportLauncher.launch("a2el-backup.json") }
                    PillButton(l.importBackup, sub.copy(alpha = 0.25f), text, Modifier.weight(1f)) {
                        importLauncher.launch(arrayOf("application/json", "text/plain"))
                    }
                }
                msg?.let { BodyText(it, accent) }
            }
        }
    }
    val aboutCard: @Composable () -> Unit = {
        CardBox(glass, dark) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GroupTitle(l.aboutTitle, text)
                ItemTitle("A2EL（A 20-20-20 Eye Land）", text)
                BodyText(l.aboutDesc, sub)
                // 作者（点头像打开 GitHub 主页）
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable {
                            try {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Charles-or")))
                            } catch (e: Exception) { /* 无浏览器时忽略 */ }
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painterResource(R.drawable.author_avatar), LocalL.current.cdAuthorAvatar,
                        Modifier.size(48.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Column {
                        ItemTitle("Charles", text)
                        BodyText(l.authorLine, sub)
                    }
                }
                // 🍊彩蛋：2 秒内连点版本号 10 次掉落橘子
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).clickable {
                        val now = System.currentTimeMillis()
                        if (now - lastVersionTapMs > 2000L) versionTaps = 0
                        lastVersionTapMs = now
                        versionTaps++
                        if (versionTaps >= 10) {
                            versionTaps = 0
                            orangeRainKey++
                        }
                    }) {
                        HintText(
                            l.versionLine(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, BuildConfig.BUILD_DATE),
                            sub
                        )
                    }
                    // 检查更新：跳浏览器打开 GitHub Releases 页（Liu 2026-12-12 定，
                    // 不加 INTERNET 权限保零联网，应用内不直接查版本）
                    BasicText(
                        l.checkUpdate(),
                        style = TextStyle(
                            color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        ),
                        modifier = Modifier.clickable {
                            try {
                                ctx.startActivity(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse("https://github.com/Charles-or/A2EL/releases")
                                    )
                                )
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(ctx, l.updateNotYet(), android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        PageScaffold(mode, bottomPad) {
            PageTitle(l.navSettings, text)
            AdaptiveCards(mode, listOf(appearanceCard, languageCard, permCard, longOffCard, sleepCard, overlayCard, tileCard, enhanceCard, backupCard, aboutCard))
        }
        if (orangeRainKey > 0) OrangeRain(key = orangeRainKey) { orangeRainKey = 0 }
    }
}

/**
 * 时间输入行（1.1-beta）：按时钟读法显示「02 : 00」，不带 h/min 单位——
 * 带单位会被读成时长（2 小时），而不是时刻（2 点）；步进到头尾回绕。
 */
@Composable
private fun TimeInputRow(
    label: String, hour: Int, minute: Int,
    text: Color, sub: Color, onChange: (Int, Int) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ItemTitle(label, text)
        Spacer(Modifier.weight(1f))
        TimeStepper(hour, 0..23, null, text, sub) { h -> onChange(h, minute) }
        BasicText(
            ":",
            style = TextStyle(color = text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        TimeStepper(minute, 0..59, null, text, sub) { m -> onChange(hour, m) }
    }
}

@Composable
private fun TimeStepper(value: Int, range: IntRange, unit: String?, text: Color, sub: Color, onChange: (Int) -> Unit) {
    Row(
        Modifier.height(48.dp).clip(RoundedCornerShape(24.dp))
            .background(sub.copy(alpha = 0.14f))
            .border(1.dp, sub.copy(alpha = 0.35f), RoundedCornerShape(24.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepButton("−", text) { onChange(if (value - 1 < range.first) range.last else value - 1) }
        Box(Modifier.width(1.dp).height(24.dp).background(sub.copy(alpha = 0.25f)))
        Box(Modifier.width(40.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            BasicText(
                value.toString().padStart(2, '0'),
                style = TextStyle(color = text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            )
        }
        Box(Modifier.width(1.dp).height(24.dp).background(sub.copy(alpha = 0.25f)))
        StepButton("+", text) { onChange(if (value + 1 > range.last) range.first else value + 1) }
    }
    if (unit != null) {
        Spacer(Modifier.width(6.dp))
        BasicText(
            unit,
            style = TextStyle(color = sub, fontSize = 13.sp, fontWeight = FontWeight.Normal),
            maxLines = 1, softWrap = false,
            modifier = Modifier.widthIn(min = 20.dp)
        )
    }
}

private data class OrangeSpec(
    val xFrac: Float, val sizeDp: Int, val delayMs: Int, val durationMs: Int, val yFrac: Float
)

/**
 * 🍊彩蛋：28 个橘子从屏幕顶部掉落，堆在底部 88%–97% 高度区（同一水平线）。
 * 轻量：每个橘子一个一次性 Animatable，落地即停，无循环、无每秒重组；
 * 8 秒后整层撤掉，不留常驻开销。
 * 1.2-beta：重编6 试过放宽落地带 + 弹簧回弹 + 旋转滚动，Liu 说太奇怪、还不如一开始，
 * 改回最初的样子——只落到同一水平线。
 */
@Composable
private fun OrangeRain(key: Int, onDone: () -> Unit) {
    val oranges = remember(key) {
        val rnd = kotlin.random.Random(key * 7919 + 13)
        List(28) {
            OrangeSpec(
                xFrac = rnd.nextFloat(),
                sizeDp = 26 + rnd.nextInt(20),
                delayMs = rnd.nextInt(900),
                durationMs = 900 + rnd.nextInt(700),
                yFrac = 0.88f + rnd.nextFloat() * 0.09f
            )
        }
    }
    LaunchedEffect(key) { delay(8000L); onDone() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth
        val hPx = constraints.maxHeight
        oranges.forEach { spec -> OrangeDrop(spec, wPx, hPx) }
    }
}

@Composable
private fun OrangeDrop(spec: OrangeSpec, wPx: Int, hPx: Int) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(spec) {
        delay(spec.delayMs.toLong())
        progress.animateTo(1f, tween(spec.durationMs, easing = FastOutLinearInEasing))
    }
    val p = progress.value
    val startY = -90f
    val endY = hPx * spec.yFrac
    val y = startY + (endY - startY) * p
    Box(Modifier.offset { IntOffset((wPx * spec.xFrac).toInt(), y.toInt()) }) {
        BasicText("🍊", style = TextStyle(fontSize = spec.sizeDp.sp))
    }
}

@Composable
private fun PermRow(
    ctx: Context, label: String, granted: Boolean?,
    text: Color, sub: Color, accent: Color, onClick: () -> Unit
) {
    val l = LocalL.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            ItemTitle(label, text)
            BodyText(
                when (granted) { true -> l.permGranted; false -> l.permNotGranted; null -> l.permOpen },
                if (granted == true) accent else sub
            )
        }
        BasicText("›", style = TextStyle(color = sub, fontSize = 20.sp))
    }
}

private fun notifGranted(ctx: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun exactAlarmGranted(ctx: Context): Boolean =
    Build.VERSION.SDK_INT < 31 ||
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

private fun batteryOk(ctx: Context): Boolean =
    (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(ctx.packageName)

/** Android 16+ 实时通知（Live Update）升格权限；低版本返回 null（不适用） */
private fun promotedGranted(ctx: Context): Boolean? =
    if (Build.VERSION.SDK_INT >= 36) {
        try {
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager)
                .canPostPromotedNotifications()
        } catch (e: Exception) { null }
    } else null

private fun openNotifSettings(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) { openAppSettings(ctx) }
}

private fun openAppSettings(ctx: Context) {
    ctx.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
