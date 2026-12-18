import java.time.LocalDate
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 版本规则：0.9-beta 起按正式版类管理（release 构建，无 -debug 后缀；调试功能已移除）。
// versionCode = BUILD_NUMBER。每次成功 assemble 后自动把 version.properties 里的 BUILD_NUMBER +1。
val versionFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
    if (versionFile.exists()) versionFile.inputStream().use { load(it) }
}
val buildNumber = versionProps.getProperty("BUILD_NUMBER", "1").toInt()

android {
    namespace = "com.charles.a2el"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.charles.a2el"
        minSdk = 31
        targetSdk = 36
        versionCode = buildNumber
        // 首发版本号 1.0.0+commit短号（Liu 2026-12-12 定），构建时读 git HEAD
        versionName = "1.0.1" + try {
            val hash = providers.exec {
                commandLine("git", "rev-parse", "--short", "HEAD")
                workingDir = rootProject.projectDir
            }.standardOutput.asText.get().trim()
            if (hash.isNotEmpty()) "+$hash" else ""
        } catch (e: Exception) { "" }
        buildConfigField(
            "String", "BUILD_DATE",
            "\"${LocalDate.now()}\""
        )
    }

    // release 签名：读取项目根目录 keystore.properties（已 gitignore，不入库）。
    // 文件不存在时 release 回退 debug 签名（见下方 buildTypes.release），正式发布前按 BUILDING.md 生成密钥。
    // 过渡 debug 签名：项目根目录有固定 debug.keystore（已 gitignore）时用它，
    // 保证每包同签名可覆盖安装；没有该文件（如 GitHub 克隆后）回退 AGP 默认 debug 密钥。
    signingConfigs {
        getByName("debug") {
            val debugKs = rootProject.file("debug.keystore")
            if (debugKs.exists()) {
                storeFile = debugKs
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        create("release") {
            val ksPropsFile = rootProject.file("keystore.properties")
            if (ksPropsFile.exists()) {
                val ksProps = Properties().apply { ksPropsFile.inputStream().use { load(it) } }
                storeFile = rootProject.file(ksProps.getProperty("storeFile", "a2el-release.keystore"))
                storePassword = ksProps.getProperty("storePassword", "")
                keyAlias = ksProps.getProperty("keyAlias", "a2el")
                keyPassword = ksProps.getProperty("keyPassword", "")
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = false // 允许 R8 真正优化，压小 debug 包体积（仍用 debug 签名）
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (rootProject.file("keystore.properties").exists()) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                // 正式密钥未就绪时暂用 debug 密钥签 release 包（可安装自测；发版前换正式密钥重签）
                signingConfig = signingConfigs.getByName("debug")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("io.github.itoseo:coui:17.0.0")
    // beta.5 玻璃路线A：Haze 真实逐卡背景模糊（2.1.0，需 Kotlin 2.4.21）。
    // 2.1.0 拆分 artifact：模糊效果在 haze-blur（传递引入 haze 核心）；haze-glass 为液态玻璃容器系统，不适合卡片磨砂，未采用。
    implementation("dev.chrisbanes.haze:haze-blur:2.1.0")
}

// assemble 成功后自动递增构建号，下一次编译得到新版本号
tasks.configureEach {
    if (name.startsWith("assemble")) {
        doLast {
            versionProps.setProperty("BUILD_NUMBER", (buildNumber + 1).toString())
            versionFile.outputStream().use { versionProps.store(it, "A2EL build number, auto-incremented after each assemble") }
        }
    }
}
