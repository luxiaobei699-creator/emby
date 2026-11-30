# ARCHITECTURE.md — 技术架构（长期记忆）

> 上次更新：2026-11-30。所有路径相对 `app/src/main/java/com/example/`。

## 模块结构（单一 :app 模块）

```
com.example
├─ EmbyFlowApplication.kt    @HiltAndroidApp；Coil ImageLoader（内存 20% / 磁盘 150MB）
├─ MainActivity.kt           @AndroidEntryPoint；主题 + NavHost
├─ data/
│  ├─ remote/
│  │  ├─ HillsClientIdentity.kt     ★ Hills 统一身份常量与规则（关键决策）
│  │  ├─ HillsIdentityInterceptor.kt ★ OkHttp 拦截器：UA/头/ query 身份/资源剥离
│  │  ├─ EmbyApiService.kt          Retrofit 接口（动态 @Url）
│  │  ├─ EmbyDtos.kt                Moshi DTO
│  │  └─ EmbyUrlBuilder.kt          URL/图片/流/字幕 URL 构造
│  ├─ local/
│  │  ├─ EmbyFlowDatabase.kt / ServerEntity / ServerDao   Room（服务器）
│  │  └─ PlayerPreferencesStore.kt  DataStore（主题/播放偏好/Hills DeviceId 16hex）
│  └─ repository/EmbyRepository.kt  登录/首页/媒体库/详情/播放计划/进度上报/记录页
├─ di/AppModule.kt           Hilt：OkHttp(挂 Hills 拦截器)/Retrofit/Room/DataStore
├─ domain/model/MediaModels.kt 领域模型（MediaItem/PlaybackPlan/RecordsFeedData…）
├─ player/DeviceCapabilitiesInspector.kt  MediaCodec 能力检测（设置页展示）
└─ ui/
   ├─ navigation/EmbyNavHost.kt     ★ 已重写：home/resources/records/settings/search/libraryContent/detail/player
   ├─ senplayer/SenBottomBar.kt     ★ 悬浮胶囊导航（4 tab + 圆形搜索）
   ├─ screens/
   │  ├─ HomeScreen.kt       首页内容流（待视觉对齐 SenPlayer）
   │  ├─ LibraryScreen.kt    服务器媒体库内容（海报墙/筛选/排序）
   │  ├─ ResourcesScreen.kt  ★ 资源库页（服务器卡片 + 分组添加菜单）
   │  ├─ RecordsScreen.kt    ★ 记录页（继续观看/最近观看/收藏）
   │  ├─ SearchScreen.kt     搜索
   │  ├─ SettingsScreen.kt   设置（待 iOS 分组化重排）
   │  └─ DetailScreen.kt     详情（待重排）
   ├─ player/PlayerScreen.kt      Media3 播放器（控制层待重构为 SenPlayer 布局）
   │  └─ PlayerControlSheets.kt   音轨/字幕/倍速画面 BottomSheet
   ├─ components/MediaComponents.kt PosterCard/ContinueWatchingCard/SectionHeader 等
   ├─ components/AddServerSheet.kt ★ 添加服务器表单（从 SettingsScreen 提取共用）
   └─ theme/ (Color/Theme/Type)   EmbyFlow 主题（暗黑/浅色/跟随系统）
```

## 数据流

UI(Screen) → ViewModel(Hilt) → EmbyRepository → Retrofit(EmbyApiService) + OkHttp
↘ 所有请求经过 HillsIdentityInterceptor（统一身份、UA、query 参数、资源剥离）
播放：PlayerViewModel.resolvePlaybackPlan → PlaybackPlan(direct/transcode URL + 字幕) → PlayerScreen(ExoPlayer + OkHttpDataSource)
进度：PlayerScreen Listener → reportStart/Progress(10s)/Stopped → Emby 服务器

## 构建环境

- `./apkg-gradle <task>`（平台常驻服务；与 ./gradlew 参数一致）
- AGP 9.3.2（内置 Kotlin），Compose 插件 2.4.10，KSP 2.3.14，Hilt 2.60.1
- 包名：applicationId com.embyflow.player；namespace com.example
- 服务器登录测试服：https://onatoshi.114514.quest（用户北北北）——**UA 白名单按 Hills/1.10.1 放行**

## 版本决策记录

- Compose BOM 2024.09.00（Gemini 原版）；升级到 2026.x 有 API 风险，待整体稳定后再评估
- media3 1.5.1：保持（升级会引入 PlayerView/CaptionStyleCompat 等兼容风险，需专项验证）
