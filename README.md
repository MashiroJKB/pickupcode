> [!NOTE]
> **寻找 iOS 版本？** 本项目仅面向 Android 平台。如果你使用 iPhone，可以看看另一位开发者 [@beibianyang886](https://github.com/beibianyang886) 开源的 iOS 取件码应用 **[取件通 · PickupCodes](https://github.com/beibianyang886/pickup-codes)**（支持用快捷指令自动读短信和本机 Vision 截图识码，也带灵动岛实时活动与桌面小组件，兼容 iOS 16+）。

<div align="center">
  <a href="https://github.com/MashiroJKB/pickupcode/releases">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg?v=2" />
      <source media="(prefers-color-scheme: light)" srcset="docs/logo-light.svg?v=2" />
      <img src="docs/logo-light.svg?v=2" alt="PickupCode Logo" width="128" />
    </picture>
  </a>
  
  <h1>取件码 · PickupCode</h1>

  <p><b>简体中文</b> · <a href="README.zh-TW.md">繁體中文</a> · <a href="README.en.md">English</a></p>

  <p><b>纯本地离线 · 零联网权限 · 免费开源的 Android 取件码管理工具</b></p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/stargazers"><img src="https://img.shields.io/github/stars/MashiroJKB/pickupcode?style=flat-square&color=F59E0B&label=Stars" alt="GitHub Stars" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/v/release/MashiroJKB/pickupcode?style=flat-square&color=007AFF&label=Release" alt="Latest Release" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/downloads/MashiroJKB/pickupcode/total?style=flat-square&color=34C759&label=Downloads" alt="Total Downloads" /></a>
    <a href="https://www.coolapk.com/u/10380546"><img src="https://img.shields.io/badge/%E9%85%B7%E5%AE%89-Yotsubato-11AB60?style=flat-square" alt="酷安主页 Yotsubato" /></a>
    <a href="https://qm.qq.com/q/5JsbrEMlpu"><img src="https://img.shields.io/badge/QQ%E7%BE%A4-PickupCode-12B7F5?style=flat-square" alt="加入 QQ 群 PickupCode" /></a>
  </p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-github-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-github-light.svg?v=2" /><img src="docs/btn-github-light.svg?v=2" alt="GitHub Release" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://mashirojk.lanzoub.com/b00ctlhpta"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-lanzou-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-lanzou-light.svg?v=2" /><img src="docs/btn-lanzou-light.svg?v=2" alt="蓝奏云下载（提取码 43tf）" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-obtainium-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-obtainium-light.svg?v=2" /><img src="docs/btn-obtainium-light.svg?v=2" alt="Obtainium 追更" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://xinquji.com"><img src="https://xinquji.com/badge" alt="Featured on 新趣集" height="40" /></a>
  </p>

  <p>提供标准版（含离线 OCR）与 <code>lite</code> 轻量版&nbsp;&nbsp;·&nbsp;&nbsp;<b>蓝奏云提取码：</b><code>43tf</code></p>

  <p>
    <a href="#为什么选择取件码">方案对比</a> ·
    <a href="#核心功能">核心功能</a> ·
    <a href="#安装与更新">安装与更新</a> ·
    <a href="#常见问题">常见问题</a> ·
    <a href="#开发与贡献">开发与贡献</a> ·
    <a href="#致谢">致谢</a> ·
    <a href="#star-history">Star History</a>
  </p>
</div>

<p align="center">
  <img src="docs/screenshots/cover.png?v=5" alt="取件码 PickupCode 封面预览" width="100%" />
</p>

平时买快递，取件码散落在短信、App 通知和各家物流页里，走到货架前打开官方客户端还得先看开屏广告。**「取件码」只管取件码**。支持自定义校园、小区或写字楼的快递房规则，在本地汇总短信、通知和离线截图里的取件码，用桌面小组件一眼看码核销，不接入广告或统计 SDK。

## 为什么选择「取件码」？

| 维度 | 取件码（本项目） | 官方快递客户端 |
| :--- | :--- | :--- |
| **联网与隐私** | **无 `INTERNET` 权限**，物理断网纯本地离线 | 需登录账号并同步云端，收集设备信息 |
| **开屏广告与推送** | **无广告、无开屏，也不发营销推送** | 带开屏广告、营销弹窗和种草信息流 |
| **多源取件码聚合** | **短信 + 可管理应用通知 + 离线 RapidOCR 截图**三路合一 | 仅限自家平台包裹，跨平台割裂 |
| **桌面小组件体验** | **7 款固定尺寸**（双列 / 单列 / 快捷栏），免疫国产 ROM 变形 | 样式固定，多以推广入口为主 |
| **体积与版本自由** | **标准版 + `lite` 轻量版**双包可选，MIT + NO CLAUDE（MITNC-1.0） | 动辄 150~300 MB+ |

> [!IMPORTANT]
> **物理断网级离线安全**：本项目绝不申请 `INTERNET` 联网权限，也不索取定位、`QUERY_ALL_PACKAGES` 或相册存储权限。首次安装无强制授权弹窗，所有权限收归「设置 → 权限」页由用户按需自主开关。[`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) 仅声明本地短信读取（`READ_SMS` / `RECEIVE_SMS`）与纯本地实况通知、单帧截屏、定时闹钟及忽略电池优化所需权限。可选的应用通知读取（支持按应用自主开关、严格过滤验证码/金融账单与普通私信，仅离线缓存近 7 天确认/明确到件类快递通知并支持随时一键清空）与内嵌 RapidOCR（PP-OCRv4）离线截图识码均 **100% 在本机运行**，所有数据绝不上传云端。

<p align="center">
  <img src="docs/screenshots/permissions.png?v=4" alt="极简权限与零联网声明" width="92%" />
</p>

## 核心功能

### 1. 三路自动解析与快递房分组

- **短信三级解析**：自动扫描最近 7 天取件短信，按负向拦截、显式标签与弱语境流水线过滤验证码、促销、在途提醒及带 `-` 门牌号；支持一信多码、复合区域码、拼多多亮灯服务站以及「凭快递单号后五位查询」类短信。
- **应用通知合并与历史重扫（可选）**：默认支持在本地读取第三方应用通知（通用应用需具备明确取件语境防误报，系统短信由「读取短信通知」独立开关控制），可在「设置 → 权限 → 监听应用管理」按应用单独开关或一键切为「仅常见快递电商」；并在「历史通知记录」支持一键扫描当前通知栏及纯离线保留近 7 天已识别/签收/明确到件类通知（严格屏蔽登录支付验证码、金融账单与普通私信，随时可一键清空）；另可在「设置 → 识别与规则」开启「收到已取通知自动核销」。
- **离线截图识码（RapidOCR PP-OCRv4）**：支持下拉控制中心「**截屏识别取件码**」单帧直识、「**相册导入取件码**」、零相册权限 Photo Picker 或相册直接分享导入：
  - 适配菜鸟、淘宝、拼多多、京东与微信小店物流截图，自动屏蔽隐私小号与打码手机号，按卡片边界拆分多包裹。
  - 自动清洗商品标题中的促销前缀，支持二次识码更新自动备注同时保护手动备注；可选「**识别后自动删除原图**」。
- **二级位置、常用备注预设与防误触核销**：支持柜号/货架二级位置前缀与自然排序（全局或按房开关）；商品备注提供**常用预设胶囊**（单击填入、自动记忆新词、长按删除）与首页显示开关；支持超期滞留预警（1–7 天滚轮可调）、防误触左滑核销、整房一键已取与批量勾选。

<details>
<summary>查看内置推荐的常见快递与电商 App 预设（30+ 家，支持在「监听应用管理」中一键切换或按应用开关）</summary>

- **电商与本地生活**：拼多多、菜鸟、淘宝、天猫、阿里巴巴（1688）、闲鱼、淘特、京东、京喜、抖音（含极速版）、小红书、得物、唯品会、小米有品、苏宁易购、哔哩哔哩、快手（含极速版）、美团（含外卖 / 优选）、淘宝闪购（饿了么）
- **快递与驿站**：顺丰速运、丰巢、京东快递、德邦快递、快递100、中通、圆通、申通、韵达、极兔、中国邮政 EMS、兔喜生活 / 兔喜快递超市
- **受控入口**：支付宝（菜鸟小程序通知）、微信（严格限定含快递/取件关键词的服务通知）

</details>

<p align="center">
  <img src="docs/screenshots/home-light-dark.png?v=5" alt="首页主界面浅色与深色模式对比" width="92%" />
</p>

### 2. 7 款固定尺寸桌面小组件

缩放模式在国产 ROM 上容易拉伸变形，这里全部改用 **7 款固定尺寸小组件**，配备 1:1 真实系统选择器预览。桌面点击「**已取**」即可实时双向同步，也支持一键隐藏小组件上的商品备注保护隐私：

- **宽度 4 双列卡片**：`4×4` 全能双列（顶栏快捷入口 + 左右等宽双列独立卡片）、`4×3` 纯净双列、`4×2` 纯净双列
- **宽度 3 单列卡片**：`3×3` 纯净单列、`3×2` 纯净单列（同快递房无缝合并）
- **固定大图标快捷栏**：`4×1` 快捷栏、`3×1` 快捷栏（仅保留平台直达大图标）

<p align="center">
  <img src="docs/screenshots/widgets-4x4-4x2.png?v=4" alt="多尺寸桌面小组件预览" width="92%" />
</p>

### 3. 18 路主流平台快捷入口直达

- 首页与桌面小组件内置 **18 路**直达入口：身份码与取件码支持菜鸟（APP 及身份码）、淘宝（身份码及待收货）、拼多多（身份码、待取件及待收货）与京东（身份码及订单）。订单直达另接入抖音（含极速版）、美团、淘宝闪购订单、小红书、快手（含极速版）、阿里巴巴待收货、唯品会、得物与 B 站会员购。全部入口均支持在「设置 → 快捷入口与组件」自由开关与流畅拖拽排序，全端实时同步。
- 身份码与取件码入口统一采用纯矢量极简条形码角标区分，也可在设置页开启「**共用原图标**」一键隐藏角标。
- **下拉控制中心双快捷磁贴（Quick Settings Tiles）**：提供「**截屏识别取件码**」与「**相册导入取件码**」两枚控制中心快捷方式，采用专属无顶缺口 + 左立面「34」条形码单色快递盒图标。

<p align="center">
  <img src="docs/screenshots/shortcuts.png?v=5" alt="18 路平台快捷入口与外观布局设置" width="92%" />
</p>

### 4. 63 款艺术大师纯矢量图标与每日轮换

- 内置 **63 款**原生 Android 纯 XML `VectorDrawable` 桌面图标（默认「原研哉 · 原生牛皮纸箱」），涵盖 **平面与工业、几何与错视、色域与超现实、波普与涂鸦、建筑与空间、东方与经典** 6 大艺术流派，可以按流派筛选或搜索关键词，也支持大图预览与「手气随机」。
- 支持开启「**每日随机轮换**」，每天首次打开自动换一款不重复的新大师图标（零后台常驻）。

<p align="center">
  <img src="docs/screenshots/app-icons.png?v=5" alt="63 款艺术大师纯矢量应用图标全览" width="100%" />
</p>

### 5. Android 16 灵动岛 / 实况通知、营业打烊提醒与后台防杀

- **灵动岛与实况通知**：支持的系统自动展示状态栏「**灵动岛**」胶囊（`N件待取`），其余系统自动降级为静音常驻通知；支持每日定时（默认 `17:30 ～ 22:00`，可跨午夜）或「有件常驻」，锁屏常驻防一键误清自动补发，全部取完自动消失。
- **分房营业时段与打烊提醒**：支持设置**全局与单个快递房独立营业时段**，配合滚轮式**打烊前提前提醒**，下班前准时提示未取包裹。
- **轻量事件驱动与独立权限页**：平时不驻留轮询，仅在收码或到点时刷新；「设置 → 权限」集中收拢短信/通知识别（含 Android 15+ 解除受限设置引导）、精准定时、后台耗电、自启动与隐藏最近任务，按需开关。

**各系统 / ROM 实况上岛兼容性**

| 系统 / ROM | 实况上岛表现 | 说明 |
| :--- | :--- | :--- |
| **原生 / 类原生 Android 16+** | **支持上岛** | 调用标准 `POST_PROMOTED_NOTIFICATIONS` 接口，显示胶囊与锁屏卡片 |
| **三星 One UI 8+** | **支持上岛** | 标准 Live Updates 接入状态栏胶囊与锁屏 Now Bar |
| **OPPO ColorOS 16+**<br>**一加 OxygenOS 16+**<br>**真我** | **支持上岛** | 映射至流体云 / 通知岛（需在系统应用通知中允许实况更新） |
| **小米澎湃 OS 3+** | **支持上岛** | 升级至 Android 16 后原生支持 Live Updates 上岛提醒 |
| **其他系统** | **降级为常驻通知** | 自动降级为静音置顶通知，定时提醒、后台刷新与取完自动收起均正常可用 |

### 6. 二级分类设置与本地全量备份（支持三语）

- **极简一级设置与三语切换**：收拢为「外观与布局」「快捷入口与组件」「识别与规则」「通知」「权限」「数据与备份」「关于与更新」7 大入口（一级目录移除多余注释文本，仅保留版本号），内置 **简体中文 / 繁體中文 / English** 应用内即时切换（含全量 63 款大师图标画廊、桌面小组件、二级位置胶囊与控制中心磁贴），支持一键开关**元旦跨年主题**、首页商品备注显示开关、桌面组件添加引导与桌面长按快捷方式（App Shortcuts）配置。
- **零权限本地全量 JSON 备份**：基于系统 SAF 文件选择器导出或恢复 `pickupcode-backup-YYYYMMDD.json`（不额外申请存储权限），支持**覆盖恢复 / 合并恢复**双模式，包含快递房规则、二级位置开关、备注预设与屏蔽词，连同全部偏好及待取和历史包裹一并保留，换机或后续跨版本升级前可一键留底。
- **极简首装与规则分享**：首次安装仅需输入快递房数量即可选择「默认规则」或直达「自定义规则」，无强制权限弹窗打扰；支持自定义关键词与屏蔽误识别词、误合并规则拆分和可解释模拟测试，配好规则后可导出纯文本口令或本地二维码扫码导入。

<p align="center">
  <img src="docs/screenshots/settings-rules.png?v=4" alt="自定义识别规则与离线截图识码" width="92%" />
</p>

示例规则口令格式：

```text
【取件码识别规则】[{"stationNumber":1,"displayName":"1号快递房","badgeNumber":1,"keywords":["1号快递房","1号房","1号驿站"]}]
```

### 7. 隐私脱敏代取长图

- 勾选需要代取的取件码一键生成清爽分组长图（自动匹配当前浅色/深色风格），默认勾选「**不分享商品备注**」防社死（所选包裹均无备注时自动隐藏该选项）。

<p align="center">
  <img src="docs/screenshots/share-poster.png?v=4" alt="隐私脱敏代取分享长图" width="92%" />
</p>

### 8. 长辈模式与历史月度统计

- **长辈模式（无障碍高对比）**：开启后全屏字号与状态副标题同步放大，每条取件码右侧直接常显高对比深绿「**已取**」主按钮，底部悬浮导航栏自动切至高不透明度雾白托底与清晰边框，低视力与强光户外均清晰易读。
- **历史包裹与月度统计**：近全屏历史弹窗永久保存在本地，支持搜索、按月筛选、一键恢复，并可在「数据与备份」中**扫描全部历史短信**补全统计；切换到「**统计**」视图可按月复盘取件热力日历与各快递房占比，全程 100% 本地计算。

<p align="center">
  <img src="docs/screenshots/elder-and-stats.png?v=4" alt="长辈模式与历史包裹月度统计" width="92%" />
</p>

## 安装与更新

### 版本选择与安装包命名区别

安装包仅通过 `_lite` 后缀区分精简版本，标准版不带额外后缀：

| 版本 | 当前安装包 | 体积 | 区别与特性说明 |
| :--- | :--- | :--- | :--- |
| **标准版（推荐）** | `pickupcode-v4.0.10.apk` | 约 35.5 MB | **内含离线 RapidOCR 截图识码**、控制中心截屏/相册双磁贴、63 款大师图标与 18 路快捷入口，支持柜号/货架二级位置显示、长辈模式、营业打烊提醒、历史月度统计、全端三语、元旦跨年主题、本地 JSON 备份（覆盖/合并）及 Android 16 灵动岛/实况通知（适配 16 KB 内存页） |
| **轻量版（`lite`）** | `pickupcode-v4.0.10_lite.apk` | 约 4.7 MB | **不含离线 OCR 截图识码引擎**，安装包更小巧；其余功能与标准版完全一致（短信与通知识码、二级位置显示、长辈模式、营业打烊提醒、历史月度统计、全端三语、元旦跨年主题、本地 JSON 备份及灵动岛/实况通知） |

### 下载与追更渠道

- **手动下载**：前往 [GitHub Releases](https://github.com/MashiroJKB/pickupcode/releases) 或 [蓝奏云网盘](https://mashirojk.lanzoub.com/b00ctlhpta)（提取码 `43tf`）。应用内设置页也提供双渠道直达入口。
- **Obtainium 自动追更**：已安装 [Obtainium](https://github.com/ImranR98/Obtainium) 的用户可点此 [**一键导入本仓库**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D)（默认匹配标准版 `pickupcode-v*.apk`，如需仅追踪轻量版，在导入后的「APK 过滤正则」中填入 `lite` 即可）。
- **系统要求**：Android 10（API 29）及以上。

> [!IMPORTANT]
> **从 v3.x 升级到 v4.x 请先备份**：自 `v4.0.0` 起已切换正式发布签名，v3.x 旧版无法直接覆盖安装 v4.x。请先下载覆盖安装过渡备份包（[完整版 v3.8.5](https://github.com/MashiroJKB/pickupcode/releases/download/v4.0.6/upgrade-backup-pickupcode-v3.8.5.apk) / [轻量版 v3.8.5](https://github.com/MashiroJKB/pickupcode/releases/download/v4.0.6/upgrade-backup-pickupcode-v3.8.5_lite.apk)），在「设置 → 数据与备份」导出 JSON 后卸载旧版，再安装新版导入还原；v4.x 用户直接覆盖升级即可。

> [!TIP]
> **Android 15+ 侧载授权提示**：首次授予短信或通知权限时，系统可能会提示“受限制的设置”。前往系统「应用信息」右上角点击「**允许受限制的设置**」即可，App 内置了分步引导。

## 常见问题

### 标准版和 `lite` 轻量版怎么选？可以互相覆盖安装吗？

- 日常只靠短信/App 通知收码、在意安装包体积，选 **约 4.7 MB `lite` 轻量版**即可。经常在拼多多/淘宝/微信里看到取件码截图需要本地识码，选 **标准版**。
- 同大版本（`4.x.x` 系列）下两个版本均采用统一正式签名与包名，**支持直接互相覆盖安装**，本地已保存的取件码、历史记录与快递房规则数据不会丢失。**因 `v4.0.0` 起已切换正式签名，4.x.x 版本无法与 3.x.x 共存或直接覆盖升级**：3.x 老用户升级前请先在「设置 → 数据与备份」导出 JSON 备份，卸载旧版并安装 4.x 新版后一键导入即可完整还原。

### 给了短信权限还是读不到短信怎么办？

- **小米 / 澎湃 OS**：需额外前往系统「应用信息 → 权限管理 → 其他权限 → 通知类短信」设为「始终允许」。
- **5G 消息 / 服务信息（网络短信）**：部分无发件人号码的网络短信不走系统传统短信库，可在系统短信设置中关闭「5G 消息 / 服务信息」，或在 App「设置 → 权限」开启「通知读取权限」与「监听系统短信通知」作为补盲。

### 有快递短信没识别出来，或者误识别了验证码怎么办？

- 可先在「设置 → 识别与规则」里自定义关键词或添加屏蔽词，并用内置的「模拟测试」验证。
- 如果是常见驿站/快递公司的新模板，欢迎脱敏后去 [Issues](https://github.com/MashiroJKB/pickupcode/issues) 提交样例，后续版本会直接内置适配。

### 锁屏或后台收到新短信时，小组件/实况通知没有自动刷新？

- 国产 ROM 默认会限制后台自启与后台耗电。请在 App「设置 → 权限」中依次开启「**允许后台高耗电**」与「**允许自启动**」，并在多任务界面给应用加锁。

## 开发与贡献

### 技术栈

- **语言与 UI**：Kotlin · Jetpack Compose · Material 3
- **本地存储**：Room · DataStore
- **离线识码**：RapidOCR（PP-OCRv4）

### 本地构建

```bash
# 构建双渠道 Release 安装包（未配置 keystore.properties 时自动回退 debug 签名）
./gradlew :app:assembleFullRelease :app:assembleLiteRelease

# 运行双渠道单元测试
./gradlew :app:testFullDebugUnitTest :app:testLiteDebugUnitTest
```

更多架构与产品细节见 [产品与技术规范（PRD.md）](PRD.md)。如果你有未适配的快递短信模板、国产 ROM 兼容性反馈或功能建议，欢迎提交 [Issue](https://github.com/MashiroJKB/pickupcode/issues)、Pull Request，或前往作者的 [酷安主页（Yotsubato）](https://www.coolapk.com/u/10380546)、加入 [QQ 群（PickupCode）](https://qm.qq.com/q/5JsbrEMlpu) 交流反馈。

## 致谢

- [RapidOCR](https://github.com/RapidAI/RapidOCR) / [RapidOCR4J](https://github.com/hzkitty/RapidOCR4J)（Apache-2.0）、[ONNX Runtime](https://github.com/microsoft/onnxruntime)（MIT）与 [OpenCV](https://github.com/opencv/opencv)（Apache-2.0）提供高质量离线文字识别与本地图像处理能力
- [ZXing](https://github.com/zxing/zxing)（Apache-2.0）提供纯本地离线二维码生成与解析支持
- [Reorderable](https://github.com/Calvin-LL/Reorderable)（Apache-2.0）提供顺滑的列表拖拽排序组件
- [compose-wheel-picker](https://github.com/zj565061763/compose-wheel-picker)（MIT）提供滚轮选择器组件
- [Microsoft Fluent UI Emoji](https://github.com/microsoft/fluentui-emoji)（MIT）提供元旦跨年主题星芒与烟花扁平矢量素材来源
- [miuix](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）为同窗口弹窗与下拉交互动效提供设计参考
- [取件快码 · takegai-fastcode](https://github.com/ranhou2/takegai-fastcode)（MIT）为多平台 DeepLink 路由整理与部分交互思路提供启发
- [Obtainium](https://github.com/ImranR98/Obtainium) 提供便捷的开源应用自动更新支持
- [@beibianyang886](https://github.com/beibianyang886) 开发开源 iOS 版 [取件通 · PickupCodes](https://github.com/beibianyang886/pickup-codes)，并感谢对本项目的支持与交流

## Star History

<a href="https://www.star-history.com/?repos=MashiroJKB%2Fpickupcode&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&legend=top-left" />
 </picture>
</a>

## 开源协议与免责声明

- 本项目采用 [MIT + NO CLAUDE License (MITNC-1.0)](LICENSE) 协议发布。应用纯本地离线运行且不申请任何网络权限，仅供学习交流与日常便捷使用。
- **第三方开源组件与衍生素材声明**：本项目所引入的第三方开源库及基于 [Microsoft Fluent UI Emoji](https://github.com/microsoft/fluentui-emoji)（MIT）衍生的矢量图标均遵循各自原开源协议，完整版权与许可清单见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
- **图标风格与知识产权声明**：应用内 63 款桌面图标均为原创纯 XML `VectorDrawable` 矢量图形，围绕「快递包裹 / 取件码」主题独立绘制，仅以各艺术流派与设计风格为灵感致敬，**与任何在世或已故艺术家、设计师及其所属机构均无授权、合作或背书关系**，且不用于任何商业用途。如相关权利人认为某款图标的名称或视觉元素存在不妥之处，请通过 [Issues](https://github.com/MashiroJKB/pickupcode/issues) 联系，作者将在核实后第一时间修改或移除。
- 应用内涉及的第三方平台名称及图标版权归各自权利人所有，仅用于本地快捷跳转识别。
