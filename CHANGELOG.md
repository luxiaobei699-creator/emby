# CHANGELOG.md — 重要修改记录（长期记忆）

> 规则：每次重要修改记录 文件/原因/结果/是否测试。上次更新：2026-11-30。

## 2026-11-30

### 1. 接管项目并修复构建 ✅（已测试：assembleDebug 成功 + 真机安装启动）
- 迁移 Gemini 项目的 app 源码/资源/Manifest/proguard；删除模板 kotlin 目录与 native cpp
- 重写 build.gradle.kts（根：AGP 9.3.2、Compose 插件 2.4.10、KSP 2.3.14、Hilt 2.60.1）
- 修复 gradle/libs.versions.toml 损坏键名（[versions]'、lifec%ycle、retr5ofit）
- app/build.gradle.kts：namespace com.example、applicationId com.embyflow.player、minSdk 24、compileSdk 37、Java 17、无自定义签名（平台预配置）
- 测试：assembleDebug 通过；apkg-deploy 安装；界面渲染正常

### 2. Hills 统一通信身份 ✅（已测试：curl 实测 + 真机登录成功）
- 新增 data/remote/HillsClientIdentity.kt、HillsIdentityInterceptor.kt（OkHttp 全局拦截：UA、Authorization、query 身份、资源剥离、探测请求无身份）
- AppModule.provideOkHttpClient 挂拦截器；EmbyUrlBuilder.buildAuthorizationHeader → Hills 格式
- PlayerPreferencesStore DeviceId → 16 位 hex（旧值哈希迁移）
- 实测：无身份 403 / Hills UA 200 / 旧 EmbyFlow 403（服务器按 UA 白名单）；应用内登录 doubon 服成功、媒体数据加载成功

### 3. SenPlayer 研究 + 参考库 + 差异报告 ✅（文档验证：逐条来源核对）
- reference/ 目录 6 份文档 + 17 张官方截图 + iTunes 元数据

### 4. 导航与页面返工（第一批）✅ 编译通过（未运行验证 → 待部署）
- 新增 ui/senplayer/SenBottomBar.kt（悬浮胶囊导航）
- 新增 ui/screens/ResourcesScreen.kt（资源库 + 分组添加菜单 + 删除确认）
- 新增 ui/screens/RecordsScreen.kt + RecordsViewModel；EmbyRepository.fetchRecordsFeed（/Items Resume + IsPlayed + IsFavorite）
- domain/model/MediaModels.kt：RecordsFeedData
- 新增 ui/components/AddServerSheet.kt（表单从 SettingsScreen 提取共用，SettingsScreen 引用更新）
- 重写 ui/navigation/EmbyNavHost.kt（home/resources/records/settings/search/libraryContent/detail/player + SenBottomBar）
- 编译错误修复：leadingIcon、icons(FolderNetwork/HardDrive→Cloud)、@OptIn(ExperimentalMaterial3Api)、val getter @Composable
- 测试状态：compileDebugKotlin 通过；**运行验证未做**

### 5. 进行中：播放器控制层重构（未写入）
- 目标：store_cn_17 布局 + 官方手势（长按倍速/双击震动/进度震动）
- 已定位 ui/player/PlayerScreen.kt 715-963 行为替换区；状态与手势逻辑保留
