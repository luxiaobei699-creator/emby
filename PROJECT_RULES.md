# PROJECT_RULES.md — 项目总体规则（长期记忆）

> 任何会话（AI 或人类）接手本项目前必须先读本文件。上次更新：2026-11-30。

## 1. 项目目标

把现有 `/workspace/projects/emby` Android 项目返工为 **SenPlayer（iOS 版）的高保真移植复刻**，
目标设备：**小米 Redmi K80 标准版（骁龙 8 Gen 3）**（不得混用 K80 至尊版参数）。
最终交付可安装、可真实播放的正式 APK + 完整源码 + 参考资料库 + 对照报告。

## 2. SenPlayer 高保真原则

- 以真实 SenPlayer 产品为唯一标准，不以"开发者觉得好看"为准。
- 参考资料以官方 App Store 截图（`reference/screenshots/`）为最高可信级；
  官方没有的界面（手机首页/详情页/菜单）标「待验证」，按官方设计语言 + iOS 惯例推导，交付报告必须注明"推导"。
- **禁止**凭空编造 SenPlayer 原版设计；**禁止**把部分完成说成全部完成；
  **禁止**未实测的功能声称"已支持"；理论支持 ≠ 实际支持。
- UI、布局、圆角、透明度、菜单样式、底部导航逐页对照原版（见 reference/ui_reference.md）。
- 动画按参考还原方向/速度/缓动/缩放，不得一律淡入淡出（真实参数不可得时按 iOS 惯例并标注）。

## 3. 全局认证策略（用户明确要求，禁止回退）

所有 Emby 服务器通信统一使用 **Hills 客户端的真实身份**（不提供服务器级切换）：
- `X-Emby-Authorization: Emby Client="Hills", Device="diting", DeviceId="<16位hex>", Version="1.10.1"`
- `User-Agent: Hills/1.10.1 (android; 15)` ← **实测证明服务器按 User-Agent 白名单放行**
- API 请求 query 复制身份参数（X-Emby-Client/Device-Name/Device-Id/Client-Version/Language/Authorization/Token）
- 图片与媒体流请求不带身份头（用户头像与播放流用 api_key）
- `/System/Info/Public` 探测请求不带任何身份信息
- 实现位置：`app/src/main/java/com/example/data/remote/HillsClientIdentity.kt` + `HillsIdentityInterceptor.kt`
- 实测结论：doubon 服（onatoshi.114514.quest，Emby 4.10.1.0）无身份 403，Hills 身份 200，旧 EmbyFlow 身份 403
- 保留 EmbyFlow/SenPlayer 品牌 UI，仅通信身份为 Hills；UI 不显示 Hills 字样

## 4. 技术约束

- Kotlin + Jetpack Compose + Media3/ExoPlayer；硬解优先。
- 构建必须走项目根 `./apkg-gradle`（平台常驻构建服务），JDK 26 / AGP 9.3.2 / Kotlin 2.4.10 / Gradle 9.5.0。
- 版本目录 `gradle/libs.versions.toml`：Compose BOM 2024.09.00、media3 1.5.1、Hilt 2.60.1 + KSP 2.3.14、Room 2.7.0、Coil 2.7.0。
- 不随意更换播放引擎；不为了加格式换引擎。
- 构建产物：`app/build/outputs/apk/{debug,release}/`；交付用户用 assembleRelease。

## 5. 禁止擅自修改的设计决策

- Hills 身份字段与请求形态（见上，改动前必须重新实测服务器响应）。
- 播放引擎（Media3）与直连/转码切换逻辑。
- Emby 数据层与仓库（EmbyRepository）现有 API 语义。
- 品牌与图标（EmbyFlow，应用名、图标不变）。

## 6. 第一版明确不做（如实标注，不做虚假开关）

双字幕、弹幕、在线字幕搜索、繁简转换、蓝光 ISO、IPTV、网盘直连（115/123/阿里/百度）、
SMB/WebDAV/FTP、DLNA 投屏、Trakt、AI 超分/插帧/SDR→HDR、私密空间、iCloud 同步、URLScheme。
资源库"添加来源"菜单按原版展示但禁用未实现项并标「未实现」。

## 7. 会话恢复流程（每次新会话必做）

1. 读 PROJECT_RULES.md → 2. PROGRESS.md → 3. ARCHITECTURE.md → 4. BUGS.md → 5. REFERENCE.md
→ 6. `git status` / 分支 → 7. 用实际代码与构建结果核对文档 → 8. 确认任务后开工。

## 8. Git 要求

- 每个重要阶段：编译验证 → 更新文档 → 提交 Git → 记录 CHANGELOG.md。
- 大规模重构前必须先保存关键进度。
