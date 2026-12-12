pluginManagement {
    repositories {
        // 本地离线依赖缓存（可选）：目录存在才启用，公开克隆无此目录时走 google()/mavenCentral()
        val localRepo = java.io.File(settingsDir, "../localrepo")
        if (localRepo.isDirectory) maven { url = uri(localRepo) }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // 本地离线依赖缓存（可选）：目录存在才启用，公开克隆无此目录时走 google()/mavenCentral()
        val localRepo = java.io.File(settingsDir, "../localrepo")
        if (localRepo.isDirectory) maven { url = uri(localRepo) }
        google()
        mavenCentral()
    }
}
rootProject.name = "A2EL"
include(":app")
