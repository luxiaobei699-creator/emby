pluginManagement {
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://repo.huaweicloud.com/repository/maven")
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://repo.huaweicloud.com/repository/maven")
    }
}

rootProject.name = "ApkgNativeProject"
include(":app")

// 导入 APKG 预配置：正式版默认签名、Debug 开发运行时注入等，随 apkg 更新；
// 需要不同的行为，直接在模块的 build.gradle.kts 里覆盖。
apply(from = "/opt/apkg/development/apkg.settings.gradle")
