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

### 5. 播放器控制层重构 ✅（已测试：真机播放验证）
- ui/player/PlayerScreen.kt：控制层重写为 SenPlayer 布局（store_cn_17）：左上关闭/标题/右上诊断·旋转·PiP；左下技术信息；功能行（锁定/直连转码/下一集/音轨/字幕/倍速）；中央按钮组；进度条
- 官方手势：长按 350ms 临时 2x（onPress + withTimeoutOrNull，松开恢复）、双击快进/退带震动（HapticFeedbackType.LongPress）、进度拖动震动（TextHandleMove）
- debug 网络日志（HttpLoggingInterceptor BASIC，release 关闭）

### 6. 播放修复 ✅（已测试：4K HEVC HDR10 EAC3 直连硬解 + 进度上报）
- EmbyRepository：注入 OkHttpClient；isSubtitleUrlReachable 探测（probeClient 4s 超时并行）；外挂字幕不可用剔除，不再因 503 中断播放
- 实机验证：stream.mkv 直连 200/206；c2.qti.hevc.decoder 硬解；c2.dolby.eac3.decoder 音频；Sessions/Playing/Progress/Stopped 204
