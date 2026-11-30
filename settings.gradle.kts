// CI（GitHub Actions 海外网络）访问阿里云镜像会 502，自动剔除；本地保留镜像加速
val isCi = System.getenv("GITHUB_ACTIONS") == "true" || System.getenv("CI") == "true"

pluginManagement {
    repositories {
        if (!isCi) maven("https://maven.aliyun.com/repository/google")
        maven("https://repo.huaweicloud.com/repository/maven")
        // 官方源兑底：镜像未同步新插件时从官方解析
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (!isCi) maven("https://maven.aliyun.com/repository/google")
        maven("https://repo.huaweicloud.com/repository/maven")
        mavenCentral()
        google()
    }
}

rootProject.name = "ApkgNativeProject"
include(":app")

// 导入 APKG 预配置：正式版默认签名、Debug 开发运行时注入等，随 apkg 更新；
// 需要不同的行为，直接在模块的 build.gradle.kts 里覆盖。
// 仅在本机 APKG 环境存在时启用；CI（GitHub Actions 等无 /opt/apkg 环境）自动跳过。
val apkgSettingsFile = File("/opt/apkg/development/apkg.settings.gradle")
if (apkgSettingsFile.isFile) {
    apply(from = apkgSettingsFile)
}
