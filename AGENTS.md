# 项目说明

- 这是标准 Android Gradle application 项目。
- 构建、测试和运行 Gradle 任务使用项目根的 `./apkg-gradle`，参数与 `./gradlew` 相同；它由常驻构建服务执行，比 `./gradlew` 快。
- 修改 `gradlew` 中的环境变量、JDK 或构建前步骤时，必须在 `apkg-gradle` 的 `exec` 之前做同样的修改。
- 可以自由修改 Kotlin、Java、Compose、资源、Manifest、Gradle、CMake、JNI 和自定义任务。
- `settings.gradle.kts` 末尾导入了 APKG 预配置（正式版默认签名、Debug 开发运行时注入等），模块构建脚本里的配置会覆盖它。这行导入是平台构建必需的，缺少时 `./apkg-gradle` 会直接报错。
- `.apkg/meta.json` 是平台记录的项目类型，不要修改或删除。
- 项目使用标准 Git 仓库；可以自由提交、建分支、配置远程仓库和子模块。
