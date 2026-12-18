package com.charles.a2el

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/** 本地持久化：设置 + 计时状态。只存本地，无联网。 */
object Prefs {
    private const val NAME = "a2el"

    fun sp(ctx: Context): SharedPreferences = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    // ---- 设置 ----
    var darkMode: Int // 0 跟随系统 1 浅色 2 深色
        get() = _sp.getInt("darkMode", 0)
        set(v) = _sp.edit().putInt("darkMode", v).apply()
    var language: Int // 界面语言：0 跟随系统 1 中文 2 英文
        get() = _sp.getInt("language", 0)
        set(v) = _sp.edit().putInt("language", v.coerceIn(0, 2)).apply()
    var glass: Boolean
        get() = _sp.getBoolean("glass", false)
        set(v) = _sp.edit().putBoolean("glass", v).apply()
    // 提示语：空 = 用当前语言的默认提示语（见 IslandNotifier.displayTitle）；
    // 用户显式设置的中文提示语会原样保存，切换英文也不改写
    var islandPrompt: String
        get() = _sp.getString("islandPrompt", "") ?: ""
        set(v) = _sp.edit().putString("islandPrompt", v).apply()
    var dynamicBg: Boolean // 动态粒子背景，默认开
        get() = _sp.getBoolean("dynamicBg", true)
        set(v) = _sp.edit().putBoolean("dynamicBg", v).apply()
    var workMinutes: Int // 工作时长（分钟），默认 20，范围 1-120
        get() = _sp.getInt("workMinutes", 20)
        set(v) = _sp.edit().putInt("workMinutes", v.coerceIn(1, 120)).apply()
    var restSecondsCustom: Int // 休息时长（秒），默认 20，范围 5-300
        get() = _sp.getInt("restSecondsCustom", 20)
        set(v) = _sp.edit().putInt("restSecondsCustom", v.coerceIn(5, 300)).apply()
    var islandIconChoice: Int // 0 默认眼睛 1 emoji 文本 2 纯文字 3 相册图片
        get() = _sp.getInt("islandIconChoice", 0)
        set(v) = _sp.edit().putInt("islandIconChoice", v).apply()
    var islandEmoji: String
        get() = _sp.getString("islandEmoji", "👀") ?: "👀"
        set(v) = _sp.edit().putString("islandEmoji", v).apply()
    var vibrate: Boolean
        get() = _sp.getBoolean("vibrate", true)
        set(v) = _sp.edit().putBoolean("vibrate", v).apply()
    var rootEnhance: Boolean
        get() = _sp.getBoolean("rootEnhance", false)
        set(v) = _sp.edit().putBoolean("rootEnhance", v).apply()
    var bootAutoStart: Boolean // 开机自动开始计时（beta.8，仅 root 增强开启时可用，默认关）
        get() = _sp.getBoolean("bootAutoStart", false)
        set(v) = _sp.edit().putBoolean("bootAutoStart", v).apply()
    var pauseMinutes: Int // 暂停N分钟时长（beta.12，主页可调），默认 30，范围 1-480
        get() = _sp.getInt("pauseMinutes", 30)
        set(v) = _sp.edit().putInt("pauseMinutes", v.coerceIn(1, 480)).apply()
    var longBreakEnabled: Boolean // 长休息开关（0.9.7-beta），默认关
        get() = _sp.getBoolean("longBreakEnabled", false)
        set(v) = _sp.edit().putBoolean("longBreakEnabled", v).apply()
    var longBreakEvery: Int // 每几轮触发一次长休息，默认 4，范围 2-10
        get() = _sp.getInt("longBreakEvery", 4)
        set(v) = _sp.edit().putInt("longBreakEvery", v.coerceIn(2, 10)).apply()
    var longBreakSecondsCustom: Int // 长休息时长（秒），默认 120，范围 10-600
        get() = _sp.getInt("longBreakSecondsCustom", 120)
        set(v) = _sp.edit().putInt("longBreakSecondsCustom", v.coerceIn(10, 600)).apply()
    var longBreak: Boolean // 本次休息是否为长休息（运行时状态）
        get() = _sp.getBoolean("longBreak", false)
        set(v) = _sp.edit().putBoolean("longBreak", v).apply()
    var promptPending: Boolean // 息屏询问是否正在等用户点选（0.9.9-beta，运行时状态，不进备份）
        get() = _sp.getBoolean("promptPending", false)
        set(v) = _sp.edit().putBoolean("promptPending", v).apply()
    var promptOffMinutes: Long // 询问里显示的息屏分钟数（重弹时复用）
        get() = _sp.getLong("promptOffMinutes", 0L)
        set(v) = _sp.edit().putLong("promptOffMinutes", v).apply()
    var longOffPrompt: Boolean // 息屏过久亮屏时弹岛询问（0.9.2-beta），默认开，设置可关
        get() = _sp.getBoolean("longOffPrompt", true)
        set(v) = _sp.edit().putBoolean("longOffPrompt", v).apply()
    var longOffThresholdMin: Int // 息屏询问阈值（分钟），默认 1，范围 1-30
        get() = _sp.getInt("longOffThresholdMin", 1)
        set(v) = _sp.edit().putInt("longOffThresholdMin", v.coerceIn(1, 30)).apply()
    // ---- 睡眠时段（1.0-beta）----
    var sleepEnabled: Boolean // 睡眠时段开关，默认关
        get() = _sp.getBoolean("sleepEnabled", false)
        set(v) = _sp.edit().putBoolean("sleepEnabled", v).apply()
    var sleepStartMin: Int // 睡眠开始（当天分钟数），默认 120 = 02:00
        get() = _sp.getInt("sleepStartMin", 120)
        set(v) = _sp.edit().putInt("sleepStartMin", v.coerceIn(0, 1439)).apply()
    var sleepEndMin: Int // 睡眠结束（当天分钟数），默认 420 = 07:00
        get() = _sp.getInt("sleepEndMin", 420)
        set(v) = _sp.edit().putInt("sleepEndMin", v.coerceIn(0, 1439)).apply()
    var sleepSuspended: Boolean // 已进入睡眠挂起（运行时状态，不进备份）
        get() = _sp.getBoolean("sleepSuspended", false)
        set(v) = _sp.edit().putBoolean("sleepSuspended", v).apply()
    var sleepAwaitingStart: Boolean // 睡后空闲等开始（早上好通知已弹/未点，运行时状态，不进备份）
        get() = _sp.getBoolean("sleepAwaitingStart", false)
        set(v) = _sp.edit().putBoolean("sleepAwaitingStart", v).apply()
    var morningGreetedKey: String // 已弹过早上好通知的睡眠结束日期（yyyy-MM-dd），防重复弹
        get() = _sp.getString("morningGreetedKey", "") ?: ""
        set(v) = _sp.edit().putString("morningGreetedKey", v).apply()
    var greetingShownAtElapsedMs: Long // 早上好通知弹出时刻（elapsedRealtime 毫秒），睡后空闲态据此判断本次息屏是否在问候之后
        get() = _sp.getLong("greetingShownAtElapsedMs", 0L)
        set(v) = _sp.edit().putLong("greetingShownAtElapsedMs", v).apply()
    // ---- 提醒反馈（0.9.4-beta）：休息开始/结束各可选振动+短铃声，可同时开 ----
    var restEndVibrate: Boolean // 休息结束振动，默认关（开始振动沿用 vibrate）
        get() = _sp.getBoolean("restEndVibrate", false)
        set(v) = _sp.edit().putBoolean("restEndVibrate", v).apply()
    var restStartSound: Boolean // 休息开始铃声（短通知音），默认关
        get() = _sp.getBoolean("restStartSound", false)
        set(v) = _sp.edit().putBoolean("restStartSound", v).apply()
    var restEndSound: Boolean // 休息结束铃声（短通知音），默认关
        get() = _sp.getBoolean("restEndSound", false)
        set(v) = _sp.edit().putBoolean("restEndSound", v).apply()
    var vibPresetStart: Int // 振动预设下标，-1=自定义
        get() = _sp.getInt("vibPresetStart", 1)
        set(v) = _sp.edit().putInt("vibPresetStart", v).apply()
    var vibPresetEnd: Int
        get() = _sp.getInt("vibPresetEnd", 1)
        set(v) = _sp.edit().putInt("vibPresetEnd", v).apply()
    var vibCustomStart: String // 自定义振动节奏：逗号分隔毫秒，如 0,200,100,200
        get() = _sp.getString("vibCustomStart", "0,200,100,200") ?: "0,200,100,200"
        set(v) = _sp.edit().putString("vibCustomStart", v).apply()
    var vibCustomEnd: String
        get() = _sp.getString("vibCustomEnd", "0,200,100,200") ?: "0,200,100,200"
        set(v) = _sp.edit().putString("vibCustomEnd", v).apply()
    var soundUriStart: String // 铃声 URI，空=系统默认通知音
        get() = _sp.getString("soundUriStart", "") ?: ""
        set(v) = _sp.edit().putString("soundUriStart", v).apply()
    var soundUriEnd: String
        get() = _sp.getString("soundUriEnd", "") ?: ""
        set(v) = _sp.edit().putString("soundUriEnd", v).apply()
    var soundVolumePct: Int // 提示音独立音量（百分比，1.1-beta 重编）：100%=系统音量，>100% 再增益
        get() = _sp.getInt("soundVolumePct", 100)
        set(v) = _sp.edit().putInt("soundVolumePct", v.coerceIn(0, 150)).apply()

    // ---- 全屏悬浮提醒（1.0.1，Liu 2026-12-18 定）：默认关，需悬浮窗权限 ----
    var overlayEnabled: Boolean
        get() = _sp.getBoolean("overlayEnabled", false)
        set(v) = _sp.edit().putBoolean("overlayEnabled", v).apply()
    var overlaySizeDp: Int // 方形卡边长，默认 150，范围 120-220
        get() = _sp.getInt("overlaySizeDp", 150)
        set(v) = _sp.edit().putInt("overlaySizeDp", v.coerceIn(120, 220)).apply()
    var overlayIconMode: Int // 0 背景水印 1 提示语旁 2 隐藏
        get() = _sp.getInt("overlayIconMode", 0)
        set(v) = _sp.edit().putInt("overlayIconMode", v.coerceIn(0, 2)).apply()
    var overlayPosPortraitX: Int // 竖屏位置 px，-1=默认右上角（不进备份）
        get() = _sp.getInt("overlayPosPortraitX", -1)
        set(v) = _sp.edit().putInt("overlayPosPortraitX", v).apply()
    var overlayPosPortraitY: Int
        get() = _sp.getInt("overlayPosPortraitY", -1)
        set(v) = _sp.edit().putInt("overlayPosPortraitY", v).apply()
    var overlayPosLandscapeX: Int
        get() = _sp.getInt("overlayPosLandscapeX", -1)
        set(v) = _sp.edit().putInt("overlayPosLandscapeX", v).apply()
    var overlayPosLandscapeY: Int
        get() = _sp.getInt("overlayPosLandscapeY", -1)
        set(v) = _sp.edit().putInt("overlayPosLandscapeY", v).apply()

    val workSeconds: Long get() = workMinutes.toLong() * 60L
    val restSeconds: Long get() = restSecondsCustom.toLong()
    val longBreakSeconds: Long get() = longBreakSecondsCustom.toLong()

    // ---- 计时状态 ----
    var running: Boolean
        get() = _sp.getBoolean("running", false)
        set(v) = _sp.edit().putBoolean("running", v).apply()
    var phase: Int // 0 工作 1 休息
        get() = _sp.getInt("phase", 0)
        set(v) = _sp.edit().putInt("phase", v).apply()
    var accumulatedSec: Long // 当前阶段已累计亮屏秒数（已结算部分）
        get() = _sp.getLong("accumulatedSec", 0L)
        set(v) = _sp.edit().putLong("accumulatedSec", v).apply()
    var lastTickMs: Long // 上次结算时间戳，0=未在累计
        get() = _sp.getLong("lastTickMs", 0L)
        set(v) = _sp.edit().putLong("lastTickMs", v).apply()
    var round: Int
        get() = _sp.getInt("round", 1)
        set(v) = _sp.edit().putInt("round", v).apply()
    var screenOffAtMs: Long
        get() = _sp.getLong("screenOffAtMs", 0L)
        set(v) = _sp.edit().putLong("screenOffAtMs", v).apply()
    var pausedUntilWallMs: Long // 暂停N分钟的自动恢复时刻（墙钟毫秒，beta.12），0=未暂停
        get() = _sp.getLong("pausedUntilWallMs", 0L)
        set(v) = _sp.edit().putLong("pausedUntilWallMs", v).apply()
    var oneOffWorkSec: Long // 主页一次性本轮工作时长（秒，0.9.3-beta），0=用自定义时长；本轮结束自动清零
        get() = _sp.getLong("oneOffWorkSec", 0L)
        set(v) = _sp.edit().putLong("oneOffWorkSec", v.coerceAtLeast(0L)).apply()

    private lateinit var _sp: SharedPreferences
    fun init(ctx: Context) { _sp = sp(ctx.applicationContext) }

    fun exportJson(): String {
        val o = JSONObject()
        o.put("darkMode", darkMode); o.put("language", language); o.put("glass", glass)
        o.put("islandPrompt", islandPrompt); o.put("islandIconChoice", islandIconChoice)
        o.put("islandEmoji", islandEmoji); o.put("vibrate", vibrate)
        o.put("rootEnhance", rootEnhance)
        o.put("bootAutoStart", bootAutoStart)
        o.put("dynamicBg", dynamicBg)
        o.put("workMinutes", workMinutes); o.put("restSecondsCustom", restSecondsCustom)
        o.put("pauseMinutes", pauseMinutes)
        o.put("longBreakEnabled", longBreakEnabled); o.put("longBreakEvery", longBreakEvery)
        o.put("longBreakSecondsCustom", longBreakSecondsCustom)
        o.put("longOffPrompt", longOffPrompt); o.put("longOffThresholdMin", longOffThresholdMin)
        o.put("sleepEnabled", sleepEnabled); o.put("sleepStartMin", sleepStartMin); o.put("sleepEndMin", sleepEndMin)
        o.put("restEndVibrate", restEndVibrate)
        o.put("restStartSound", restStartSound); o.put("restEndSound", restEndSound)
        o.put("vibPresetStart", vibPresetStart); o.put("vibPresetEnd", vibPresetEnd)
        o.put("vibCustomStart", vibCustomStart); o.put("vibCustomEnd", vibCustomEnd)
        o.put("soundUriStart", soundUriStart); o.put("soundUriEnd", soundUriEnd)
        o.put("soundVolumePct", soundVolumePct)
        o.put("overlayEnabled", overlayEnabled); o.put("overlaySizeDp", overlaySizeDp); o.put("overlayIconMode", overlayIconMode)
        // 相册图标只存选项不存图片本身；恢复后若本地无图则回退默认（见 IslandNotifier）
        return o.toString(2)
    }

    fun importJson(text: String): Boolean = try {
        val o = JSONObject(text)
        darkMode = o.optInt("darkMode", 0); language = o.optInt("language", 0); glass = o.optBoolean("glass", false)
        islandPrompt = o.optString("islandPrompt", "")
        islandIconChoice = o.optInt("islandIconChoice", 0)
        islandEmoji = o.optString("islandEmoji", "👀")
        vibrate = o.optBoolean("vibrate", true)
        rootEnhance = o.optBoolean("rootEnhance", false)
        bootAutoStart = o.optBoolean("bootAutoStart", false)
        dynamicBg = o.optBoolean("dynamicBg", true)
        // 旧备份缺新字段时用默认值
        workMinutes = o.optInt("workMinutes", 20)
        restSecondsCustom = o.optInt("restSecondsCustom", 20)
        pauseMinutes = o.optInt("pauseMinutes", 30)
        longBreakEnabled = o.optBoolean("longBreakEnabled", false)
        longBreakEvery = o.optInt("longBreakEvery", 4)
        longBreakSecondsCustom = o.optInt("longBreakSecondsCustom", 120)
        longOffPrompt = o.optBoolean("longOffPrompt", true)
        longOffThresholdMin = o.optInt("longOffThresholdMin", 1)
        sleepEnabled = o.optBoolean("sleepEnabled", false)
        sleepStartMin = o.optInt("sleepStartMin", 120)
        sleepEndMin = o.optInt("sleepEndMin", 420)
        restEndVibrate = o.optBoolean("restEndVibrate", false)
        restStartSound = o.optBoolean("restStartSound", false)
        restEndSound = o.optBoolean("restEndSound", false)
        vibPresetStart = o.optInt("vibPresetStart", 1)
        vibPresetEnd = o.optInt("vibPresetEnd", 1)
        vibCustomStart = o.optString("vibCustomStart", "0,200,100,200")
        vibCustomEnd = o.optString("vibCustomEnd", "0,200,100,200")
        soundUriStart = o.optString("soundUriStart", "")
        soundUriEnd = o.optString("soundUriEnd", "")
        soundVolumePct = o.optInt("soundVolumePct", 100)
        overlayEnabled = o.optBoolean("overlayEnabled", false)
        overlaySizeDp = o.optInt("overlaySizeDp", 150)
        overlayIconMode = o.optInt("overlayIconMode", 0)
        true
    } catch (e: Exception) { false }
}
