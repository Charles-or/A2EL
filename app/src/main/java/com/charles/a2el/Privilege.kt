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

    fun hasShizuku(ctx: Context): Boolean = try {
        ctx.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
        true
    } catch (e: PackageManager.NameNotFoundException) { false }
}
