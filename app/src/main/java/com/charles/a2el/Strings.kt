package com.charles.a2el

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import java.util.Locale

/**
 * 全 UI 文案本地化（中文/英文）。
 * - data class L：全部用户可见字符串；纯文本为字段，带参数的为方法。
 * - zh / en 两个实例；英文标签尽量短，避免界面溢出。
 * - 颜文字、符号预设、提示语预设内容本身是用户数据，不在这里翻译。
 * - 语言选择：Prefs.language（0=跟随系统，1=中文，2=英文）；
 *   跟随系统时系统语言以 en 开头用英文，否则中文。
 */
data class L(
    val isEnglish: Boolean,
    // 导航
    val navHome: String,
    val navCustomize: String,
    val navSettings: String,
    val appSubtitle: String,
    // 主页
    val phaseWork: String,
    val phaseRest: String,
    val stateRunning: String,
    val stateStopped: String,
    val start: String,
    val pause: String,
    val stop: String,
    val timerControl: String,
    val pauseTitle: String,
    val pauseHint: String,
    val longBreakTitle: String,
    val longBreakEveryLabel: String,
    val longBreakDurationLabel: String,
    val longBreakRoundsUnit: String,
    val resumeNow: String,
    val pauseDurationLabel: String,
    val unitMinute: String,
    val unitSecond: String,
    val howItWorks: String,
    // 自定义页
    val testIsland: String,
    val durationTitle: String,
    val workDuration: String,
    val restDuration: String,
    val durationHint: String,
    val promptTitle: String,
    val promptHint: String,
    val kaomojiTitle: String,
    val expand: String,
    val iconTitle: String,
    val iconDefault: String,
    val iconEmoji: String,
    val iconTextOnly: String,
    val iconGallery: String,
    val iconEmojiHint: String,
    val iconTextHint: String,
    val noImage: String,
    val pickFromGallery: String,
    val galleryHint: String,
    val gallerySaved: String,
    val galleryFailed: String,
    val soundTitle: String,
    val feedbackStartTitle: String,
    val feedbackEndTitle: String,
    val vibrate: String,
    val vibCustom: String,
    val vibCustomHint: String,
    val testVibrate: String,
    val sound: String,
    val soundDefault: String,
    val soundCustom: String,
    val testSound: String,
    val soundVolumeLabel: String,
    val soundVolumeHint: String,
    val islandPreviewTitle: String,
    val capsuleLabel: String,
    val expandedLabel: String,
    val previewHint: String,
    val settingsAppliedHint: String,
    val kaomojiDialogHint: String,
    val kaomojiLabel: String,
    val symbolLabel: String,
    val done: String,
    // 设置页
    val appearance: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val frostedGlass: String,
    val frostedGlassDesc: String,
    val dynamicBg: String,
    val dynamicBgDesc: String,
    val permissions: String,
    val permNotifications: String,
    val permExactAlarm: String,
    val permBattery: String,
    val permIsland: String,
    val permAppSettings: String,
    val permHint: String,
    val enhance: String,
    val rootEnhance: String,
    val rootEnhanceDesc: String,
    val checking: String,
    val bootAutoStart: String,
    val bootAutoStartOn: String,
    val bootAutoStartOff: String,
    val longOffTitle: String,
    val longOffPrompt: String,
    val longOffPromptDesc: String,
    val longOffThreshold: String,
    val longOffHint: String,
    // 睡眠时段（1.0-beta）
    val sleepTitle: String,
    val sleepDesc: String,
    val sleepStartLabel: String,
    val sleepEndLabel: String,
    val sleepHint: String,
    // 全屏悬浮提醒（1.0.1）
    val overlayTitle: String,
    val overlayDesc: String,
    val overlaySize: String,
    val overlayIconBg: String,
    val overlayIconBeside: String,
    val overlayIconHidden: String,
    val overlayResetPos: String,
    val overlayHint: String,
    val overlayPermNeeded: String,
    val unitHour: String,
    val unitMinShort: String,
    // 早上好通知（1.0-beta）
    val morningTitle: String,
    val morningText: String,
    val morningStart: String,
    val morningOpen: String,
    val tileTitle: String,
    val tileDesc: String,
    val addTile: String,
    val tileAlready: String,
    val tileAdded: String,
    val tileNotAdded: String,
    val tileAddFailed: String,
    val tileAddManual: String,
    val backupTitle: String,
    val exportBackup: String,
    val importBackup: String,
    val backupExported: String,
    val backupExportFailed: String,
    val backupImportFailed: String,
    val backupBadFormat: String,
    val aboutTitle: String,
    val aboutDesc: String,
    val authorLine: String,
    val languageTitle: String,
    val langSystem: String,
    val langZh: String,
    val langEn: String,
    val permGranted: String,
    val permNotGranted: String,
    val permOpen: String,
    // 通知 / 磁贴 / 前台服务
    val defaultPrompt: String,
    val skipRest: String,
    val skipRestShort: String,
    val continueTiming: String,
    val restartTiming: String,
    val restNow: String,
    val fgsChannelName: String,
    val fgsChannelDesc: String,
    val fgsTitle: String,
    val fgsText: String,
    val fgsSleepTitle: String,
    val fgsSleepText: String,
    val notifChannelName: String,
    val notifChannelDesc: String,
    val tileLabel: String,
    val tileRunning: String,
    val tilePaused: String,
    val ringtonePickerTitle: String,
    // 无障碍描述
    val cdSystemIcon: String,
    val cdEmojiIcon: String,
    val cdGalleryIcon: String,
    val cdDefaultIcon: String,
    val cdCapsuleIcon: String,
    val cdAuthorAvatar: String,
    // 预设名称（振动 / 通知音）
    val vibPresetNames: List<String>,
    val soundPresetNames: List<String>,
    // 提示语预设：用户数据，保持原样（不翻译）
    val promptPresets: List<String>
) {
    // ---- 带参数的文案 ----
    fun round(n: Int): String = if (isEnglish) "Round $n" else "第 $n 轮"
    fun statusLine(phaseLabel: String, round: Int, stateLabel: String): String =
        if (isEnglish) "$phaseLabel · Round $round · $stateLabel" else "当前：$phaseLabel · 第 $round 轮 · $stateLabel"
    fun pausedIn(min: Long): String =
        if (isEnglish) "Paused — rest starts in about $min min" else "已暂停，约 $min 分钟后开始休息"
    fun pauseForMin(min: Int): String =
        if (isEnglish) "Pause $min min" else "暂停 $min 分钟"
    /** 悬浮卡小按钮专用短标签（1.0.1）：150dp 卡半宽放不下全称 */
    fun pauseForMinShort(min: Int): String =
        if (isEnglish) "+$min\u2032" else "+${min}分"
    fun restContent(tip: String, remainSec: Long): String =
        if (isEnglish) "$tip · ${remainSec / 60}:${(remainSec % 60).toString().padStart(2, '0')} left"
        else "$tip · 剩余 ${remainSec / 60}:${(remainSec % 60).toString().padStart(2, '0')}"

    /** 每轮换一条眼睛放松提示（按轮次轮换） */
    fun restTip(round: Int): String {
        val tips = if (isEnglish) listOf(
            "Look 6 m away",
            "Roll your eyes clockwise, slowly",
            "Roll your eyes counterclockwise, slowly",
            "Blink hard a few times",
            "Warm-compress your eyes when you can",
            "Move your eyes slowly up, down, left, right",
            "Close your eyes and breathe deeply",
            "Gaze at the farthest thing outside"
        ) else listOf(
            "看向 6 米外",
            "顺时针慢慢转眼球",
            "逆时针慢慢转眼球",
            "用力眨眨眼睛",
            "有空热敷一下眼睛",
            "眼球上下左右慢慢移动",
            "闭上眼睛深呼吸",
            "眺望窗外最远处"
        )
        return tips[((round - 1).coerceAtLeast(0)) % tips.size]
    }
    fun numberRangeError(first: Int, last: Int): String =
        if (isEnglish) "Enter an integer from $first to $last" else "请输入 $first–$last 的整数"
    fun numberRangeHint(first: Int, last: Int, unit: String): String =
        if (isEnglish) "Range $first–$last $unit; saves on blur or Done" else "范围 $first–$last$unit，失焦或点完成保存"
    fun howItWorksText(workMin: Int, restSec: Int): String =
        if (isEnglish) "Only screen-on time counts. After $workMin min of screen-on time an island reminder pops up; after a $restSec s rest the next round starts automatically. Screen-off pauses, screen-on resumes."
        else "只统计亮屏时间。亮屏满 $workMin 分钟弹出岛式提醒，休息 $restSec 秒后自动进入下一轮。息屏自动暂停，亮屏自动恢复。"
    fun currentPrompt(prompt: String): String =
        if (prompt.isBlank()) {
            if (isEnglish) "Current prompt: (empty — the island falls back to “Eye rest”)"
            else "当前提示语：（空，弹岛时用默认「护眼休息」）"
        } else if (isEnglish) "Current prompt: $prompt" else "当前提示语：$prompt"
    fun screenOffMinutes(min: Long): String =
        if (isEnglish) "Screen off for $min min" else "已息屏 $min 分钟"
    fun screenOffQuestion(): String =
        if (isEnglish) "Resume, restart, or rest?" else "继续计时、重新计时还是进入休息？"
    fun restoreOk(): String =
        if (isEnglish) "Restored — takes effect after reopening the page (gallery icon isn't restored)"
        else "恢复成功，重启页面后生效（相册图片本身不随备份恢复）"
    fun rootStatus(rootOk: Boolean, shizukuOk: Boolean): String =
        if (isEnglish) "root: ${if (rootOk) "available" else "unavailable"} · Shizuku: ${if (shizukuOk) "installed" else "not installed"}"
        else "root: ${if (rootOk) "可用" else "不可用"} · Shizuku: ${if (shizukuOk) "已安装" else "未安装"}"
    fun versionLine(versionName: String, versionCode: Int, buildDate: String): String =
        if (isEnglish) "Version $versionName ($versionCode) · Build $buildDate"
        else "版本 $versionName（$versionCode）· 构建 $buildDate"
    fun doneLabel(): String = if (isEnglish) "Done" else "完成"
    fun checkUpdate(): String = if (isEnglish) "Check for updates" else "检查更新"
    fun updateNotYet(): String =
        if (isEnglish) "Official release isn't published yet — this is the latest test build"
        else "正式版尚未发布，当前已是最新测试版"
    fun tileDescRunning(): String =
        if (isEnglish) "Eye timer running, tap to pause" else "护眼计时运行中，点按暂停"
    fun tileDescPaused(): String =
        if (isEnglish) "Eye timer paused, tap to start" else "护眼计时已暂停，点按开始"
}

// 提示语预设（1.1-beta 起按语言本地化：英文界面点预设即写入英文提示语；
// 用户自己输入的提示语仍原样保存，切换语言不改写）
private val promptPresetsZh = listOf("护眼休息", "看向远处", "闭上眼睛", "放松一下")
private val promptPresetsEn = listOf("Eye rest", "Look far away", "Close your eyes", "Relax")

val LZh = L(
    isEnglish = false,
    navHome = "主页", navCustomize = "自定义", navSettings = "设置",
    appSubtitle = "20-20-20 护眼计时",
    phaseWork = "用眼阶段", phaseRest = "休息阶段",
    stateRunning = "运行中", stateStopped = "已停止",
    start = "开始", pause = "暂停", stop = "停止",
    timerControl = "计时控制",
    pauseTitle = "暂停计时",
    pauseHint = "暂停期间不计亮屏时间，到时直接开始休息提醒；休息中暂停视为本次休息完成。岛上也有同名按钮。",
    longBreakTitle = "长休息",
    longBreakEveryLabel = "每几轮长休息一次",
    longBreakDurationLabel = "长休息时长",
    longBreakRoundsUnit = "轮",
    resumeNow = "立即开始休息",
    pauseDurationLabel = "暂停时长",
    unitMinute = "分钟", unitSecond = "秒",
    howItWorks = "工作方式",
    testIsland = "立即测试弹岛",
    durationTitle = "计时时长",
    workDuration = "工作时长", restDuration = "休息时长",
    durationHint = "改动实时生效：正在计时会按新时长重算剩余时间。",
    promptTitle = "岛提示语",
    promptHint = "自定义提示语（最多 60 字，过长会在岛上滚动显示）",
    kaomojiTitle = "颜文字与符号预设",
    expand = "展开",
    iconTitle = "岛图标",
    iconDefault = "默认眼睛图标", iconEmoji = "Emoji", iconTextOnly = "纯文字", iconGallery = "相册图片",
    iconEmojiHint = "Emoji 会显示在展开卡右侧图标位；上方预览可先看效果。",
    iconTextHint = "纯文字：只显示提示语，不带图标。",
    noImage = "无图",
    pickFromGallery = "从相册选择",
    galleryHint = "图片会裁成正方形保存，下次弹岛时用作右侧图标。",
    gallerySaved = "已保存相册图标，下次弹岛生效",
    galleryFailed = "图片保存失败，请换一张试试",
    soundTitle = "音效",
    feedbackStartTitle = "休息开始（岛弹出）",
    feedbackEndTitle = "休息结束（岛收回）",
    vibrate = "振动",
    vibCustom = "自定义",
    vibCustomHint = "逗号分隔毫秒，如 0,200,100,200（依次为延迟/震/停/震）",
    testVibrate = "试震",
    sound = "通知音",
    soundDefault = "系统默认",
    soundCustom = "自定义…",
    testSound = "试听",
    soundVolumeLabel = "提示音音量",
    soundVolumeHint = "在系统音量基础上单独调节；100% 即系统音量，超过 100% 会再增益，配合前后留白更容易听清",
    islandPreviewTitle = "岛预览（模拟）",
    capsuleLabel = "胶囊态（小岛）",
    expandedLabel = "展开态（大岛）",
    previewHint = "预览按真机实际效果绘制，文字与图标与实际提醒一致。",
    settingsAppliedHint = "所有设置实时生效，无需保存。",
    kaomojiDialogHint = "点选追加到提示语末尾，可连续点选",
    kaomojiLabel = "颜文字", symbolLabel = "符号",
    done = "完成",
    appearance = "外观",
    themeSystem = "跟随系统", themeLight = "浅色", themeDark = "深色",
    frostedGlass = "磨砂玻璃",
    frostedGlassDesc = "卡片与底栏呈磨砂玻璃质感",
    dynamicBg = "动态背景",
    dynamicBgDesc = "背景柔光粒子漂移",
    permissions = "权限",
    permNotifications = "通知权限", permExactAlarm = "精确闹钟",
    permBattery = "电池优化白名单", permIsland = "岛式提醒（实时通知）",
    permAppSettings = "应用设置（自启动/后台）",
    permHint = "建议允许自启动并关闭省电限制，避免划卡后被清理。点「岛式提醒」可打开通知设置，开启悬浮通知后提醒会以岛的形式弹出。",
    enhance = "增强（可选）",
    rootEnhance = "root / Shizuku 增强",
    rootEnhanceDesc = "不开启也能正常使用",
    checking = "检测中…",
    bootAutoStart = "开机自动开始计时",
    bootAutoStartOn = "开机后自动开始护眼计时",
    bootAutoStartOff = "需先开启上方 root / Shizuku 增强",
    longOffTitle = "息屏处理",
    longOffPrompt = "息屏过久询问",
    longOffPromptDesc = "亮屏时弹岛问继续还是重新计时",
    longOffThreshold = "询问阈值",
    longOffHint = "息屏超过阈值后亮屏才询问；15 秒不点默认继续计时。",
    sleepTitle = "睡眠时段",
    sleepDesc = "时段内第一次息屏后停止一切计时，省电；时段结束亮屏弹早上好通知",
    sleepStartLabel = "开始时间",
    sleepEndLabel = "结束时间",
    sleepHint = "到点后第一次息屏即挂起，期间亮屏息屏都不计时；早上第一次亮屏问是否开始计时，不点则保持未开始，下次息屏再亮屏时按息屏时长询问。",
    overlayTitle = "全屏悬浮提醒",
    overlayDesc = "横屏全屏时岛被盖住，休息时浮一张方形小卡；竖屏只弹岛。开启 root 增强后任意方向全屏才浮卡",
    overlaySize = "卡片大小",
    overlayIconBg = "图标作背景",
    overlayIconBeside = "图标在提示语旁",
    overlayIconHidden = "隐藏图标",
    overlayResetPos = "重置位置",
    overlayHint = "浮层可拖动到任意位置，横竖屏分别记住；深浅色跟随应用设置",
    overlayPermNeeded = "需要悬浮窗权限，点开关去开启",
    unitHour = "时",
    unitMinShort = "分",
    morningTitle = "早上好",
    morningText = "新的一天，开始护眼计时吗？",
    morningStart = "开始计时",
    morningOpen = "进入应用",
    tileTitle = "控制中心快捷开关",
    tileDesc = "把「护眼计时」磁贴加到控制中心，点按即可开始/暂停计时，磁贴亮起表示计时中。",
    addTile = "添加到控制中心",
    tileAlready = "磁贴已在控制中心",
    tileAdded = "已添加到控制中心",
    tileNotAdded = "未添加（已取消或系统不支持）",
    tileAddFailed = "添加失败，请下拉控制中心手动编辑添加",
    tileAddManual = "请下拉控制中心 → 编辑 → 添加「护眼计时」",
    backupTitle = "备份与恢复",
    exportBackup = "导出备份", importBackup = "导入恢复",
    backupExported = "备份已导出", backupExportFailed = "导出失败",
    backupImportFailed = "恢复失败", backupBadFormat = "文件格式不正确",
    aboutTitle = "关于",
    aboutDesc = "开源护眼计时，数据只存本地。",
    authorLine = "作者 · github.com/Charles-or",
    languageTitle = "语言",
    langSystem = "跟随系统", langZh = "中文", langEn = "English",
    permGranted = "已允许", permNotGranted = "未允许，点击设置", permOpen = "点击打开",
    defaultPrompt = "护眼休息",
    skipRest = "跳过休息",
    skipRestShort = "跳过",
    continueTiming = "继续计时",
    restartTiming = "重新计时",
    restNow = "进入休息",
    fgsChannelName = "计时运行中",
    fgsChannelDesc = "护眼计时运行状态",
    fgsTitle = "A2EL 计时中",
    fgsText = "按 20-20-20 护眼计时运行中",
    fgsSleepTitle = "A2EL 睡眠时段",
    fgsSleepText = "计时已暂停，早上亮屏会问候你",
    notifChannelName = "护眼休息提醒",
    notifChannelDesc = "20-20-20 休息提醒（超级岛/焦点通知）",
    tileLabel = "护眼计时",
    tileRunning = "计时中",
    tilePaused = "已暂停",
    ringtonePickerTitle = "选择通知音",
    cdSystemIcon = "系统图标芯片", cdEmojiIcon = "Emoji 图标预览", cdGalleryIcon = "相册图标预览",
    cdDefaultIcon = "默认图标预览", cdCapsuleIcon = "胶囊图标", cdAuthorAvatar = "作者头像",
    vibPresetNames = listOf("轻柔", "标准", "双击", "长震", "波浪"),
    soundPresetNames = listOf("叮咚", "水滴", "风铃", "木鱼", "竖琴", "鸟鸣", "拨弦", "颂钵"),
    promptPresets = promptPresetsZh
)

val LEn = L(
    isEnglish = true,
    navHome = "Home", navCustomize = "Customize", navSettings = "Settings",
    appSubtitle = "20-20-20 eye care timer",
    phaseWork = "Work", phaseRest = "Rest",
    stateRunning = "Running", stateStopped = "Stopped",
    start = "Start", pause = "Pause", stop = "Stop",
    timerControl = "Timer",
    pauseTitle = "Pause timer",
    pauseHint = "Paused time doesn't count. When time's up, the rest reminder starts directly; pausing during a rest ends that rest. The island has the same button.",
    longBreakTitle = "Long break",
    longBreakEveryLabel = "Long break every",
    longBreakDurationLabel = "Long break length",
    longBreakRoundsUnit = "rounds",
    resumeNow = "Start rest now",
    pauseDurationLabel = "Pause length",
    unitMinute = "min", unitSecond = "sec",
    howItWorks = "How it works",
    testIsland = "Test island now",
    durationTitle = "Durations",
    workDuration = "Work length", restDuration = "Rest length",
    durationHint = "Changes apply instantly — remaining time is recalculated while running.",
    promptTitle = "Island prompt",
    promptHint = "Custom prompt (max 60 chars; long prompts scroll on the island)",
    kaomojiTitle = "Kaomoji & symbols",
    expand = "Expand",
    iconTitle = "Island icon",
    iconDefault = "Default eye icon", iconEmoji = "Emoji", iconTextOnly = "Text only", iconGallery = "Gallery photo",
    iconEmojiHint = "The emoji shows on the right of the expanded card; check the preview above.",
    iconTextHint = "Text only: shows the prompt with no icon.",
    noImage = "No image",
    pickFromGallery = "Choose from gallery",
    galleryHint = "Cropped to a square and used as the right-side icon next time.",
    gallerySaved = "Gallery icon saved; applies next time the island pops",
    galleryFailed = "Couldn't save the image, try another one",
    soundTitle = "Sound",
    feedbackStartTitle = "Rest starts (island pops)",
    feedbackEndTitle = "Rest ends (island closes)",
    vibrate = "Vibration",
    vibCustom = "Custom",
    vibCustomHint = "Comma-separated ms, e.g. 0,200,100,200 (delay / buzz / pause / buzz)",
    testVibrate = "Test buzz",
    sound = "Notification sound",
    soundDefault = "System default",
    soundCustom = "Custom…",
    testSound = "Preview",
    soundVolumeLabel = "Prompt volume",
    soundVolumeHint = "Adjusts prompt loudness on top of system volume; 100% is system volume, above 100% adds gain, easier to hear with the silence padding",
    islandPreviewTitle = "Island preview (mock)",
    capsuleLabel = "Capsule (island)",
    expandedLabel = "Expanded (island)",
    previewHint = "Preview mirrors the real island: same text and icons.",
    settingsAppliedHint = "All settings apply instantly — nothing to save.",
    kaomojiDialogHint = "Tap to append to the prompt; tap repeatedly to add more",
    kaomojiLabel = "Kaomoji", symbolLabel = "Symbols",
    done = "Done",
    appearance = "Appearance",
    themeSystem = "System", themeLight = "Light", themeDark = "Dark",
    frostedGlass = "Frosted glass",
    frostedGlassDesc = "Frosted-glass cards and bottom bar",
    dynamicBg = "Animated background",
    dynamicBgDesc = "Soft drifting particles in the background",
    permissions = "Permissions",
    permNotifications = "Notifications", permExactAlarm = "Exact alarms",
    permBattery = "Battery optimization whitelist", permIsland = "Island alerts (Live Update)",
    permAppSettings = "App settings (autostart / background)",
    permHint = "Allow autostart and turn off battery restrictions so the timer survives being swiped away. Tap “Island alerts” to open notification settings and enable floating notifications.",
    enhance = "Enhancements (optional)",
    rootEnhance = "Root / Shizuku",
    rootEnhanceDesc = "Works fine without this",
    checking = "Checking…",
    bootAutoStart = "Start timer on boot",
    bootAutoStartOn = "Timer starts automatically after boot",
    bootAutoStartOff = "Enable Root / Shizuku above first",
    longOffTitle = "Screen-off",
    longOffPrompt = "Ask after long screen-off",
    longOffPromptDesc = "When the screen turns back on, ask whether to resume or restart",
    longOffThreshold = "Ask after",
    longOffHint = "Asks only when screen-off exceeds the threshold; no answer in 15 s means resume.",
    sleepTitle = "Sleep window",
    sleepDesc = "First screen-off in the window stops all timing to save power; first screen-on after it shows a good-morning prompt",
    sleepStartLabel = "Start time",
    sleepEndLabel = "End time",
    sleepHint = "Suspends on the first screen-off after the start; nothing counts while asleep. First screen-on after the end asks whether to start timing; if ignored, the next screen-off/on asks as usual.",
    overlayTitle = "Fullscreen overlay",
    overlayDesc = "Float a card during rests in landscape fullscreen; portrait shows the island only. With root enhancement, any fullscreen orientation floats the card",
    overlaySize = "Card size",
    overlayIconBg = "Icon as background",
    overlayIconBeside = "Icon by prompt",
    overlayIconHidden = "Hide icon",
    overlayResetPos = "Reset position",
    overlayHint = "Drag the card anywhere; portrait and landscape positions are remembered separately. Theme follows the app setting",
    overlayPermNeeded = "Overlay permission needed; tap the switch to grant it",
    unitHour = "h",
    unitMinShort = "min",
    morningTitle = "Good morning",
    morningText = "A new day — start the eye-care timer?",
    morningStart = "Start timer",
    morningOpen = "Open app",
    tileTitle = "Control Center tile",
    tileDesc = "Add the “Eye timer” tile to Control Center. Tap to start/pause; lit means running.",
    addTile = "Add to Control Center",
    tileAlready = "Tile is already in Control Center",
    tileAdded = "Tile added",
    tileNotAdded = "Not added (cancelled or unsupported)",
    tileAddFailed = "Couldn't add — open Control Center and add it manually",
    tileAddManual = "Open Control Center → Edit → add “Eye timer”",
    backupTitle = "Backup & restore",
    exportBackup = "Export backup", importBackup = "Import backup",
    backupExported = "Backup exported", backupExportFailed = "Export failed",
    backupImportFailed = "Restore failed", backupBadFormat = "Invalid file format",
    aboutTitle = "About",
    aboutDesc = "Open-source eye-care timer. Data stays on your device.",
    authorLine = "Author · github.com/Charles-or",
    languageTitle = "Language",
    langSystem = "System", langZh = "中文", langEn = "English",
    permGranted = "Allowed", permNotGranted = "Not allowed — tap to set", permOpen = "Tap to open",
    defaultPrompt = "Eye rest",
    skipRest = "Skip rest",
    skipRestShort = "Skip",
    continueTiming = "Resume",
    restartTiming = "Restart",
    restNow = "Rest",
    fgsChannelName = "Timer running",
    fgsChannelDesc = "Eye-care timer status",
    fgsTitle = "A2EL running",
    fgsText = "Running the 20-20-20 eye-care timer",
    fgsSleepTitle = "A2EL sleep window",
    fgsSleepText = "Timer paused — a good-morning prompt will greet you",
    notifChannelName = "Eye-rest reminders",
    notifChannelDesc = "20-20-20 rest reminders (Super Island / focus notifications)",
    tileLabel = "Eye timer",
    tileRunning = "Running",
    tilePaused = "Paused",
    ringtonePickerTitle = "Choose notification sound",
    cdSystemIcon = "System icon", cdEmojiIcon = "Emoji icon preview", cdGalleryIcon = "Gallery icon preview",
    cdDefaultIcon = "Default icon preview", cdCapsuleIcon = "Capsule icon", cdAuthorAvatar = "Author avatar",
    vibPresetNames = listOf("Gentle", "Standard", "Double tap", "Long", "Wave"),
    soundPresetNames = listOf("Ding dong", "Droplet", "Wind chime", "Woodblock", "Harp", "Birdsong", "Pluck", "Bowl"),
    promptPresets = promptPresetsEn
)

/** Compose 内下发当前语言（App() 里提供）。 */
val LocalL = compositionLocalOf { LZh }

object Strings {
    /** 按 Prefs.language + 系统语言解析当前文案（非 Compose 入口用）。 */
    fun current(ctx: Context): L {
        return when (Prefs.language) {
            1 -> LZh
            2 -> LEn
            else -> if (Locale.getDefault().language.startsWith("en")) LEn else LZh
        }
    }

    /** 无 Context 时的默认提示语（IslandNotifier.displayTitle 用；Prefs 需已 init）。 */
    fun defaultPrompt(): String = when (Prefs.language) {
        1 -> LZh.defaultPrompt
        2 -> LEn.defaultPrompt
        else -> if (Locale.getDefault().language.startsWith("en")) LEn.defaultPrompt else LZh.defaultPrompt
    }
}
