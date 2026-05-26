pluginManagement {
    repositories {
        // 腾讯云 Maven 仓库
        maven { url = uri("https://mirrors.cloud.tencent.com/repository/maven/public/") }
        google()
        mavenCentral()
        gradlePluginPortal()

    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // 腾讯云 Maven 仓库
        maven { url = uri("https://mirrors.cloud.tencent.com/repository/maven/public/") }
        google()
        mavenCentral()

    }
}

rootProject.name = "MediaThemeManager"
include(":app")
