package com.charles.a2el

import android.content.Context
import android.content.pm.PackageManager

/**
 * root / Shizuku 可选增强：仅检测与说明，核心功能不依赖。
 * Shizuku 完整集成会显著增加包体积，首版只做检测+预留接口，
 * 增强动作（电池白名单/精确闹钟）走系统设置引导，失败静默回退。
 */
object Privilege {
    fun hasRoot(): Boolean = try {
        val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
        p.waitFor() == 0
    } catch (e: Exception) { false }

    /**
     * root 真全屏检测（Liu 2026-12-18 真机验证信号）：
     * dumpsys window windows 中 StatusBar 窗口块的 isVisible，全屏时为 false。
     * 返回 true=全屏（状态栏隐藏），false=非全屏，null=检测失败（无 root/解析不到）。
     * 阻塞调用，须在后台线程跑。
     */
    fun isFullscreenViaRoot(): Boolean? = try {
        val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", "dumpsys window windows"))
        var inStatusBar = false
        var result: Boolean? = null
        proc.inputStream.bufferedReader().useLines { lines ->
            for (line in lines) {
                if (line.contains("WindowStateAnimator{") && line.contains(" StatusBar}:")) {
                    inStatusBar = true
                } else if (inStatusBar) {
                    val t = line.trim()
                    if (t.startsWith("isVisible=")) {
                        result = t.removePrefix("isVisible=").trim() == "false"
                        break
                    }
                }
            }
        }
        proc.waitFor()
        result
    } catch (e: Exception) { null }

    fun hasShizuku(ctx: Context): Boolean = try {
        ctx.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
        true
    } catch (e: PackageManager.NameNotFoundException) { false }
}
