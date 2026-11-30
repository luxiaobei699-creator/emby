# BUGS.md — 已知问题与解决记录（长期记忆）

> 上次更新：2026-11-30

## 当前已知问题（未解决）

| # | 问题 | 现象/影响 | 状态 |
|---|---|---|---|
| 2 | 首页/详情/设置未对齐 SenPlayer | 视觉差异 | ⬜ 排队 |
| 3 | apkg-app 截图在首页失败（surface_view_unsupported） | 工具限制，无法合成含 SurfaceView 的页面 | 影响 UI 验证手段（可用 tree） |
| 4 | 海报图片请求不带 token | 若服务器要求图片认证会加载失败；Hills 原版行为一致（Item 图无认证），暂按 Hills 行为 | 观察中 |
| 5 | 服务器白名单按 UA 判定 | 若其他服务器按 Client 字段白名单，需保留 Hills 的 Client/Version 与 UA 同时对齐（已同时对齐 1.10.1） | 已覆盖 |
| 6 | Compose BOM 2024.09.00 较旧 | 部分新 API 不可用 | 暂不动 |
| 7 | 长按倍速期间 HUD 900ms 后被自动清除（倍速仍生效） | 小瑕疵 | 待优化 |

## 已解决问题（本轮新增）
| # | 问题 | 解决方案 | 日期 |
|---|---|---|---|
| 8 | 外挂字幕请求 503 → Media3 整条流中断（ERROR_CODE_IO_BAD_HTTP_STATUS） | EmbyRepository 探测字幕 URL（专用 client 4s 超时、并行），不可用剔除 | 11-30 |
| 9 | 播放解析卡 2 分钟（探测串行 30s 超时） | probeClient callTimeout 4s + async 并行 | 11-30 |

## 已解决问题

| # | 问题 | 解决方案 | 日期 |
|---|---|---|---|
| 1 | 原项目无法构建（Gemini 导出缺根脚本、libs.versions.toml 损坏：`[versions]'`/`lifec%ycleViewmodelCompose`/`retr5ofit`、AI Studio 签名 keystore 缺失、AGP 9.1.1 不存在） | 用平台 AGP 9.3.2/Kotlin 2.4.10 重写根与模块脚本；修复 toml；移除 signingConfigs（平台预配置签名）；Compose BOM 保持原版 | 11-30 |
| 2 | 模板遗留 App.kt 引用已删的 Greeting（Unresolved 'Greeting'） | 删除 app/src/main/kotlin 模板目录 | 11-30 |
| 3 | OkHttp 4.10 无 `removeQueryParameter` | 改 `removeAllQueryParameters` | 11-30 |
| 4 | 旧身份被服务器 403（白名单） | Hills 身份改造（拦截器统一 UA+头+query） | 11-30 |
| 5 | DropdownMenuItem `leadingContent` 参数不存在 | 改 `leadingIcon` | 11-30 |
| 6 | composable val getter 读 MaterialTheme（非 @Composable 上下文） | 内联 colorScheme.background | 11-30 |
| 7 | icons 不存在（FolderNetwork/HardDrive） | 改 Rounded.Cloud | 11-30 |

## 性能观察（待系统测试）

- Coil 内存缓存 20%（略大，目标设备 16GB 内存；后续调到 12-15% 并长时播放压测）
- ExoPlayer 每次进出播放页重建（remember + DisposableEffect release，当前无泄漏迹象；待长时压测验证）
- 进度上报每 10s（20 tick × 0.5s），退出时 reportStopped
