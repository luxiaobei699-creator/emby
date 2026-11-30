# SenPlayer 官方与公开资料库

最后更新：2026-11-30（本轮联网检索）
用途：SenPlayer Android 高保真复刻的唯一参考依据。所有无法确认的内容标记为「待验证」。

## 1. 官方入口

| 资料 | 来源 |
|---|---|
| App Store（美国区）官方页面 | https://apps.apple.com/us/app/senplayer-media-player/id6443975850 |
| App Store（中国区）官方页面 | https://apps.apple.com/cn/app/senplayer-%E5%85%A8%E8%83%BD%E8%A7%86%E9%A2%91%E6%92%AD%E6%94%BE%E5%99%A8-%E7%BD%91%E7%9B%98%E7%9B%B4%E8%BF%9E/id6443975850 |
| App Store（香港区，含功能长文） | https://apps.apple.com/hk/app/senplayer-%E5%BD%B1%E7%89%87%E6%92%AD%E6%94%BE%E5%99%A8/id6443975850 |
| iTunes Search API 元数据（本轮抓取） | `https://itunes.apple.com/lookup?id=6443975850&country=us|cn`（已存 `reference/lookup_us.json`、`reference/lookup_cn.json`） |
| 官方开发者 | Hangzhou Yuesen Vision Technology Co., Ltd.（军 王） |
| 当前版本 | 6.3.2（2026-11-27 发布） |
| 未找到官网/官方帮助站 | 待验证（多轮搜索未发现独立官网，官方信息目前仅见 App Store 渠道） |

## 2. 官方商店截图（已下载到 reference/screenshots/）

截图直接来自 App Store 页面（经 iTunes API），最可靠的 UI 参考：

| 文件 | 内容 | 关键观察 |
|---|---|---|
| store_cn_09 | 「丰富的网络服务」— 资源库页 + 添加源弹出菜单 | 底部悬浮胶囊导航：首页/资源库/记录/设置 + 右侧独立圆形搜索按钮；服务器卡片列表；"+" 弹出菜单按三组分隔：WebDAV/SMB/FTP、Emby/Jellyfin/Plex/飞牛影视、115/123/百度/阿里网盘；浅色主题、绿色强调 |
| store_cn_10 | 「视频管理」— 演示视频文件列表 | 2 列缩略图网格；缩略图左上红色 NEW 徽标、右上分辨率+帧率徽章（如 2160P 29FPS）、左下时长、右下文件大小；下方文件名；顶部返回/播放/更多按钮 |
| store_cn_11 | 竖屏播放界面 | 全屏海报背景 + 居中视频小窗；左侧竖排：HW HEVC 2304P 60FPS 19.5mbps、时间 00:20；底部细进度条 00:20/01:30；左右快进/快退箭头 + 上下分段按钮；右侧：旋转、PiP、时钟按钮；左下"iii"列表按钮；右上关闭 |
| store_cn_12 | 弹幕播放 | 视频上覆盖弹幕流 |
| store_cn_13 | 设置页 | iOS 分组列表：顶部 SenPlayer Pro 已解锁；分组「通用」(外观主题/语言设置/模块配置)、「数据」(列表配置/隐私保护/下载管理/数据同步)、「媒体库」(媒体库配置/已连接 Trakt)；图标为彩色圆角方块 |
| store_cn_14 | 私密空间 | 数字键盘密码解锁（iOS 风格圆钮）+ 面容/指纹切换按钮 |
| store_cn_15 | iPad 双栏 | 左侧服务器侧栏 + 右侧海报墙（顶部有过滤 tab） |
| store_cn_17 | iPad 横屏播放器 | 全屏视频；底部中央：进度条 + 播放/跳过按钮组；左下字幕/音轨信息文本；右上角：旋转/PiP/倍速等图标；顶部右上关闭与更多 |

## 3. 官方功能描述（App Store 描述 + 版本更新日志）

来源：App Store 中国区/美国区页面（见上）。

### 3.1 产品定位
- iPhone / iPad / Mac / Apple TV 全平台的"私人全能多媒体播放器"。
- 核心卖点：本地播放 / 网盘直连 / 媒体服务器 / AI 插帧&超分。

### 3.2 来源支持
- 媒体服务器：Emby、Jellyfin、Plex、飞牛影视（fnOS）。
- 网络协议：SMB、WebDAV、FTP。
- 网盘：115 网盘、123 云盘、阿里云盘、百度网盘。
- 其他：视频链接播放、IPTV（M3U/M3U8/TXT 导入或订阅）。

### 3.3 播放能力
- MKV、MP4、MOV 等常见格式；4K、8K、120FPS、HDR（HDR10/HDR10+/HLG）。
- 6.x 支持"原生杜比视界 + 杜比全景声"、硬件反交错、VP9 硬解（更新日志）。
- 蓝光 ISO 原盘：浏览播放列表、章节选择、正片/花絮切换。
- AI 超分、AI 插帧、SDR 转 HDR（"支持的设备上"）。
- 全格式列表（HK 区描述）：mp4、mkv、vob、bik、dat、ts、mts、m2ts、m4v、wmv、asf、avi、rmvb、flv、webm、mpg、3gp、mov、strm、iso 等。

### 3.4 字幕与弹幕
- 内封/外挂字幕 + 在线字幕搜索（聚合多字幕网站）。
- 主副双字幕同显；实时调整字体/大小/颜色/位置/时间偏移；繁简转换；HDR 字幕优化。
- 弹幕：本地弹幕/同文件夹弹幕/弹幕 API/弹幕插件；样式、速度、显示区域可调。

### 3.5 播放控制（官方手势说明，可靠）
- 长按屏幕：倍速播放（可设置左右半屏不同速率）。
- 双击屏幕：快退/快进或暂停（6.x：双击支持震动）。
- 双指缩放/拖移：调整画面比例与位置，双击重置（去黑边）。
- 侧边上下滑动：调整亮度与音量（独立亮度，不影响系统）。
- 进度条拖动：带震动反馈。
- 倍速最高 8 倍速；章节选择；片头片尾跳过（自定义时长，每文件夹/剧集独立；Emby 服务器有标记时自动识别跳过）；播放完自动加载下一集。
- 画中画：全格式支持；定时关闭；后台音频（听视频）；OSD 实时信息（系统时间、帧率、网速、进度、CPU、电量）。
- 时间轴预览（进度预览缩略图）。

### 3.6 媒体库功能
- 海报、剧情、评分、演职员浏览；跨服务器聚合搜索；按画质排序。
- 多备用线路（多域名订阅，社区资料确认支持 emby_ext_domains 类接口，来源 https://docs.uhdnow.com/partner/emby-ext-domains）。
- 打开 App 自动启动媒体库；收藏视频与文件夹；记录页（历史 + 进度 + 收藏）。
- iCloud 同步服务器配置/收藏/播放记录（Android 无 iCloud，待验证替代方案）。
- Trakt 连接。

### 3.7 版本更新日志要点（6.x 系列，节选）
- 支持原生 Dolby Vision + Dolby Atmos；硬件反交错；VP9 硬解。
- 刮削媒体库：最新/评分/年代排序或隐藏；屏蔽 Extras 文件夹。
- AI 翻译字幕；从网盘/NAS 选择字幕与弹幕；媒体库显示评分。
- URLScheme 播放（可传入播放时间）。
- iPhone Duo 适配、绿联云影视。
- 修复：Emby 版本切换取链失败、外挂字幕不继承下一集、图片 302 重定向等。

## 4. 第三方教程与实机资料

| 资料 | 来源 | 备注 |
|---|---|---|
| Emby 连接 SenPlayer 教程（罗马尼亚语，含 Servers 页操作流程：底部导航 Servers → "+" → 选 Emby → Server Name/Host/HTTPS 开关/Username/Password → 保存） | https://docs.adelin.org/emby/install-senplayer-ios.html | 登录表单字段参考 |
| SenPlayer 功能长文（设置结构、手势细节、蓝光、投屏、OSD） | http://mp.weixin.qq.com/s?__biz=MzAxOTIxNTc4NQ==&mid=2455401979&idx=1&sn=37dc57299180696f6a99239367714c6f | 微信公众号 2026-03 |
| SenPlayer 功能与设置复述（含 Pro 权益清单：4K/8K、MKV、蓝光 ISO、投屏、去广告、Emby/Jellyfin/Plex、WebDAV/SMB/FTP、HDR、120 帧、预缓存、画中画、隐私空间、跳过片头片尾） | https://www.maclub.net/appstore/01KQ4ZEV2N9T1XQ5T35C771Z3Z | |
| SenPlayer 手势完整描述（繁体，含 OSD、独立亮度、片头片尾、双字幕） | https://iphone.apkpure.com/tw/app/...com.wuziqi.senplayer | 版本 6.1.1 时代描述 |
| SenPlayer 简介（FFmpeg 解码、8K、隐私空间、快速定位、画中画） | https://www.apple996.com/32666.html | |

## 5. 实机演示视频

搜索过 Bilibili / YouTube 关键词（SenPlayer 教程 / 界面），本轮未能在工具内直接取到视频画面帧。
**待验证**：横屏播放器控制栏细节、详情页完整布局、首页媒体库内容流的真实布局。
（已尝试的入口：apple996 教程页、adelin.org 教程页、B站搜索结果——工具内无法提取视频帧或图片正文。）

## 6. 可信度分级

- 官方截图（screenshots/）：★★★（唯一可靠 UI 依据）
- App Store 功能描述与更新日志：★★★
- 第三方教程/评测文字：★★
- 未找到的界面（首页媒体流、详情页、横屏控制栏细节）：待验证，开发时按官方截图风格与 iOS 惯例推导，并明确标注
