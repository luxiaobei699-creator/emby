# PROGRESS.md — 开发进度（长期记忆）

> 上次更新：2026-11-30。状态一律如实：✅完成并验证 / 🔶部分完成 / ⬜未开始 / 🚫第一版不做。

## 当前阶段

第三阶段（UI 返工实施中）：导航骨架 + 播放器控制层重构已完成并**真机播放验证通过**；下一批：设置页/详情页重排。

## 已完成（✅ = 有真实构建/运行验证）

- ✅ 项目接管与构建修复：Debug/Release 可构建（assembleDebug 通过，25.7MB debug APK）
- ✅ Hills 统一身份实现 + curl 实测（无身份 403 / Hills 200 / 旧身份 403；UA 是关键）
- ✅ 真机验证：Emby 登录成功（doubon 服）、首页媒体数据加载成功（继续观看/最近添加/媒体库）
- ✅ SenPlayer 联网研究 + reference/ 资料库（official_sources/ui_reference/player_reference/feature_matrix/research_report/diff_report + 17 张官方截图）
- ✅ 《原版与当前项目差异分析报告》reference/diff_report.md
- ✅ 底部导航重写（SenBottomBar：首页/资源库/记录/设置 + 圆形搜索）— 编译通过，**未运行验证**
- ✅ 资源库页 ResourcesScreen（服务器卡片 + 分组添加菜单，未实现项禁用标注）— 编译通过，未运行验证
- ✅ 记录页 RecordsScreen + fetchRecordsFeed（继续观看/最近观看/收藏）— 编译通过，未运行验证
- ✅ 添加服务器表单提取为公共组件 AddServerSheet（设置页与资源库共用）
- ✅ EmbyNavHost 重写为新路由结构 — 编译通过，未运行验证

## 进行中（🔶）

- ✅ 播放器控制层重构（真机验证）：
  - 顶部：关闭(左上)/标题/诊断/横竖屏/画中画；底部：左下技术信息小字 + 功能行(锁定/直连转码/下一集/音轨/字幕/倍速) + 中央按钮组(快退10s/播放/快进30s) + 进度条
  - 新手势：长按 350ms=2x 倍速（松开恢复）、双击快进/退+震动、进度拖动震动
  - 实机：4K HEVC HDR10 EAC3 5.1 直连硬解（c2.qti.hevc.decoder + c2.dolby.eac3.decoder），进度 Playing/Progress/Stopped 上报成功
- ✅ 外挂字幕 503 修复：字幕 URL 短超时(4s)并行探测，不可用剔除，不再阻断播放（实机 3 个 503 字幕被安全剔除，视频正常播放）
- 🔶 首页视觉对齐 SenPlayer（现有数据结构可用，待样式调整）

## 尚未开始（⬜）

- ⬜ 设置页 iOS 分组化重排（store_cn_13）
- ⬜ 详情页重排（海报/背景/评分/演职员/技术信息/版本与剧集）
- ⬜ 片头片尾跳过（读 Emby Chapters/Intro 标记）
- ⬜ 章节导航、画面比例持久化
- ⬜ 逐页对照验收（原版截图 vs Android 截图）
- ⬜ 性能与稳定性测试（长时播放、内存、K80 标准版实测）
- ⬜ Release 构建交付 + 安装启动验证
- ⬜ 交付报告（功能清单/测试报告/版本说明）

## 🚫 第一版不做（见 PROJECT_RULES §6）

双字幕、弹幕、在线字幕、繁简转换、蓝光 ISO、IPTV、网盘、SMB/WebDAV/FTP、投屏、Trakt、AI 增强、私密空间、iCloud。

## 下一步任务（按序）

1. 设置页 iOS 分组化重排（store_cn_13）
2. 详情页重排（海报/背景/评分/演职员/技术信息/版本与剧集）
3. 首页视觉对齐 + 逐页截图对照验收
4. 网络日志在 release 关闭（已用 BuildConfig.DEBUG 控制）；长时播放压测；Release 交付

## 历史里程碑

- 2026-11-30 上午：接管 Gemini 项目，修复构建（toml 损坏/缺失根脚本/AI Studio 签名），Debug 构建通过
- 2026-11-30 下午：Hills 身份改造 + 白名单服实测通过；用户账号登录成功
- 2026-11-30 晚：SenPlayer 研究报告 + 差异报告 + 导航/资源库/记录返工（编译通过）
