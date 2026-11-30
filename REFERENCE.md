# REFERENCE.md — SenPlayer 参考资料索引（长期记忆）

> 详细内容在项目根 `reference/` 目录（联网研究产出）。上次更新：2026-11-30。

## 文件索引

| 文件 | 内容 |
|---|---|
| reference/official_sources.md | 官方入口、开发者、版本 6.3.2、功能描述、更新日志要点、第三方教程链接、可信度分级 |
| reference/ui_reference.md | 逐页 UI 规范（底部导航/资源库/列表/播放器/设置/动画），标注来源与「待验证」 |
| reference/player_reference.md | 播放器布局（竖屏/横屏）、手势表（官方描述）、OSD、菜单、Android 复刻策略 |
| reference/feature_matrix.md | 29 项功能矩阵（原版/现状/计划/依据） |
| reference/diff_report.md | 《SenPlayer 原版与当前 Android 项目差异分析报告》（任务书要求的报告） |
| reference/research_report.md | 研究总报告 + 缺口清单（首页/详情/菜单实拍待验证） |
| reference/screenshots/ | 官方 App Store 截图 17 张（store_cn_09..17 为核心 UI 依据） |
| reference/lookup_us.json / lookup_cn.json | iTunes API 元数据 |
| reference/compare/ | 当前 Android 界面截图（对照用，目前仅设置/媒体库页） |

## 关键事实速查

- SenPlayer = Hangzhou Yuesen Vision（军 王），iOS 版 6.3.2（2026-11-27），评分 4.7
- 底部导航：首页/资源库/记录/设置 + 圆形搜索钮（悬浮胶囊）
- 资源库"+"菜单三组：WebDAV/SMB/FTP；Emby/Jellyfin/Plex/飞牛；115/123/百度/阿里
- 竖屏播放 = 海报背景 + 居中小窗 + 左侧竖排技术信息；横屏 = 底部中央进度条+按钮组 + 左下技术信息 + 右上旋转/PiP
- 手势（官方）：长按倍速（左右半屏可不同）、双击快进/退（震动）、双指缩放/位移+双击重置、边缘滑动亮度/音量、进度拖动震动
- 片头片尾：自定义时长 + Emby 标记自动识别
- OSD：时间/帧率/网速/进度/CPU/电量叠加画面顶部

## 待验证清单（不得编造）

手机版首页布局、详情页布局、播放菜单样式、动画时序、记录页布局、iPhone 竖屏控制栏细节。

## Hills 身份资料（用户全局要求）

- 抓包模板来源：https://github.com/hkfires/EmbyProxy（internal/identity/models.go：hills_android Client="Hills" Version="1.10.1" Device="diting" UA="Hills/1.10.1 (android; 15)"）
- 实测：onatoshi.114514.quest（Emby 4.10.1.0）按 User-Agent 白名单：仅 UA Hills → 200；仅 Client=Hills → 403
