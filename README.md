# 取件码

<p align="center">
  <a href="https://github.com/MashiroJKB/pickupcode/releases">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg" />
      <source media="(prefers-color-scheme: light)" srcset="docs/logo-light.svg" />
      <img src="docs/logo-light.svg" alt="PickupCode" width="132" />
    </picture>
  </a>
</p>

<p align="center">
  <b>纯本地离线 · 零联网权限 · 免费开源的 Android 取件码管理工具</b>
</p>

<p align="center">
  <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/v/release/MashiroJKB/pickupcode?style=flat-square&color=007AFF&label=Release" alt="Latest Release" /></a>
  <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/downloads/MashiroJKB/pickupcode/total?style=flat-square&color=34C759&label=Downloads" alt="Total Downloads" /></a>
  <a href="app/src/main/AndroidManifest.xml"><img src="https://img.shields.io/badge/INTERNET%20Permission-None-0A84FF?style=flat-square" alt="Zero Internet Permission" /></a>
  <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/badge/Android-10%2B-3DDC84?style=flat-square" alt="Android 10+" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/MashiroJKB/pickupcode?style=flat-square&color=64748B" alt="MIT License" /></a>
</p>

<p align="center">
  <a href="https://github.com/MashiroJKB/pickupcode/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-github-dark.svg" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-github-light.svg" /><img src="docs/btn-github-light.svg" alt="GitHub Release" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://mashirojk.lanzoub.com/b00ctlhpta"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-lanzou-dark.svg" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-lanzou-light.svg" /><img src="docs/btn-lanzou-light.svg" alt="蓝奏云下载（提取码 43tf）" height="40" /></picture></a>
</p>

<p align="center">
  <b>蓝奏云提取码：<code>43tf</code></b>&nbsp;&nbsp;·&nbsp;&nbsp;同时提供 <b>完整版（含离线 OCR）</b> 与 <b>3.34 MB 轻量化版</b>
</p>

- **Obtainium 自动追更**：已安装 [Obtainium](https://github.com/ImranR98/Obtainium) 的用户可点此 [**一键导入本仓库**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D)（完整版默认匹配主包；如需仅追踪轻量版，可在导入后的「APK 过滤正则」中填 `lite`）。
  
<p align="center">
  <a href="#为什么选择取件码">方案对比</a> · <a href="#核心功能">核心功能</a> · <a href="#2-7-款固定尺寸桌面小组件双列--单列--快捷栏全覆盖">桌面小组件</a> · <a href="#4-63-款艺术大师纯矢量应用图标与每日随机轮换">63 款矢量图标</a> · <a href="#安装说明">安装说明</a>
</p>

<p align="center">
  <img src="docs/screenshots/cover.png" alt="取件码 v3.6.3 封面预览" width="100%" />
</p>

平时买快递，取件码散落在短信、App 通知和各家物流页里，走到货架前打开官方客户端还得先看开屏广告。「取件码」只专注做好“管取件码”这一件事：支持自定义快递房规则（校园、小区、写字楼通用），纯本地整合短信、通知与离线截图取件码，桌面小组件一眼看码核销，不接入任何广告或统计 SDK。

## 为什么选择「取件码」？

| 维度 | 取件码（本项目） | 官方快递客户端 |
| :--- | :--- | :--- |
| **联网与隐私** | **无 `INTERNET` 权限**，物理断网纯本地离线 | 需登录账号、云端同步、收集设备信息 |
| **开屏广告与推送** | **零广告、零开屏、零推送打扰** | 开屏广告、营销弹窗与种草信息流 |
| **多源取件码聚合** | **短信 + 白名单通知 + 离线 RapidOCR 截图**三路合一 | 仅限自家平台包裹，跨平台割裂 |
| **桌面小组件体验** | **7 款固定尺寸**（双列/单列/快捷栏），免疫国产 ROM 变形 | 样式固定，多以推广入口为主 |
| **体积与版本自由** | <b>完整版（34.3 MB）+ 轻量化版（3.34 MB）</b>双包可选，MIT 开源 | 动辄 150~300 MB+ |

## 隐私与版本体量

- **物理断网级离线安全**：**绝不申请 `INTERNET` 联网权限**，也不索取定位或相册存储权限；`AndroidManifest.xml` 仅声明本地短信读取（`READ_SMS` / `RECEIVE_SMS`）与纯本地实况通知、定时闹钟及忽略电池优化所需权限；可选的白名单通知读取与内嵌 RapidOCR（PP-OCRv4）离线截图识别均 100% 在本机运行，所有数据绝不上传云端。
- **双版本发行按需选用**：
  - **完整版（`v3.7.0`，约 34.3 MB）**：包含 Android 16 灵动岛/实况通知、锁屏常驻、纯离线 RapidOCR 截图识别与 63 款艺术大师纯矢量图标等全部最新功能，完整适配 Android 16 KB 内存页。
  - **无截图识别轻量化版（`v3.5.8.2`，约 3.34 MB）**：不含离线 OCR 截图识别引擎，已同步支持灵动岛/实况通知、锁屏常驻与后台运行控制，体积小巧。

<p align="center">
  <img src="docs/screenshots/permissions.png" alt="极简权限与零联网声明" width="92%" />
</p>

## 核心功能

### 1. 三路自动解析（短信 + 通知合并 + 离线截图识码）与快递房分组
- **短信自动扫描**：自动扫描最近 7 天快递短信，过滤验证码、营销信息与带 `-` 的驿站门牌号，支持拆分一信多码、兼容拼多多亮灯取货服务站短信并按快递房自动归类。
- **可选通知读取与合并**：首次打开与应用短信授权在同一引导弹窗内按需开启，仅按内置白名单纯本地读取主流快递/电商 App 通知，直接复用现有规则并与短信取件码自动合并去重；授权后设置页自动隐藏，零额外打扰。
- **离线截图识别（RapidOCR PP-OCRv4）**：支持在「+ 添加取件码 → 截图识别」中零相册权限选择截图，或截完图直接「分享 → 取件码」本地识码：
  - 采用版面强锚点引擎，自动屏蔽隐私小号分机与带区号打码手机号，消除重复取件码与误识假码；
  - 支持单字备注、电商平台前缀剥离及单包裹多行完整商品标题拼接，二次截图识别自动覆写更新旧的自动备注（手动编辑过的备注严格保护不覆盖）；
  - 支持在设置页开启「**识别后自动删除原图**」。
- **完整备注展示与高效管理**：首页取件码卡片、编辑弹窗与历史包裹均自然换行完整展示商品备注；「待分类快递房」每条取件码下方直接提供可点击的「**点击移动到指定快递房 ›**」入口，支持逐条快速归类；支持按名称或到站时间排序、快递房「**一键已取**」、批量勾选核销与长按快捷操作。

<p align="center">
  <img src="docs/screenshots/home-light-dark.png" alt="首页主界面浅色与深色模式对比" width="92%" />
</p>

### 2. 7 款固定尺寸桌面小组件（双列 / 单列 / 快捷栏全覆盖）
- 全面取消容易触发国产系统拉伸变形的缩放模式，提供 **7 款固定尺寸小组件** 并配备 1:1 真实系统选择器预览：
  - **宽度 4 双列卡片**：**4×4 全能双列**（顶栏快捷入口 + 左右等宽双列独立卡片）、**4×3 纯净双列**、**4×2 纯净双列**；
  - **宽度 3 单列卡片**：**3×3 纯净单列**、**3×2 纯净单列**（同快递房无缝合并）；
  - **固定大图标快捷栏**：**4×1 快捷栏**、**3×1 快捷栏**（仅保留平台直达大图标）。
- 在桌面直接点击「**已取**」即可核销并实时双向同步；深浅色自动跟随系统，且支持在设置里一键关闭桌面小组件的商品备注保护隐私。

<p align="center">
  <img src="docs/screenshots/widgets-4x4-4x2.png" alt="多尺寸桌面小组件预览" width="92%" />
</p>

### 3. 七大平台快捷入口直达
- 首页与桌面小组件内置 **菜鸟APP / 菜鸟身份码 / 淘宝身份码 / 拼多多取件码 / 京东身份码 / 京东订单 / 抖音订单** 7 路直达入口，支持在设置页自由开关与长按拖动排序，全端顺序实时同步。
- 菜鸟与京东入口默认采用极简角标区分，同时支持在设置页开启「**共用原图标**」一键隐藏角标。

<p align="center">
  <img src="docs/screenshots/shortcuts.png" alt="平台快捷入口与自定义排序" width="92%" />
</p>

### 4. 63 款艺术大师纯矢量应用图标与每日随机轮换
- 全系 **63 款** 原生 Android 纯 XML `VectorDrawable` 桌面图标（默认「原研哉 · 原生牛皮纸箱」），按 **平面与工业、几何与错视、色域与超现实、波普与涂鸦、建筑与空间、东方与经典** 6 大艺术流派收纳于独立分类画廊中，支持流派筛选、关键词搜索、顶部大图预览与「手气随机」抽选。
- 支持开启「**每日随机轮换**」开关，每天首次打开应用时自动更换一位新大师图标（零后台常驻、不连续重复）。

<p align="center">
  <img src="docs/screenshots/app-icons.png" alt="63 款艺术大师纯矢量应用图标全览" width="100%" />
</p>

### 5. Android 16 灵动岛 / 实况通知、锁屏常驻与后台运行控制
- **定时提醒、锁屏常驻与后台静默刷新**：支持上岛的系统自动呈现「**灵动岛**」，未开放上岛的系统自动呈现「**实况通知**」并明确标注当前系统支持状态；默认开启「**每日定时**（默认 `17:30 ～ 22:00`，可自定义起止与跨午夜时段）」与「**锁屏常驻显示**」，也可切换「**有件常驻**」或在设置页一键手动预览/收起。状态栏胶囊显示 `N件待取`，展开卡片极简汇总为「`X个快递房 · Y个待取`」（单快递房或全在同一快递房时仅显示 `Y个待取`），点击直达 App 查看取件码，不放核销按钮防误触；后台收到新短信/通知自动静默刷新，全部取完自动消失。
- **后台防杀配套**：平时不占用后台内存，仅在收到新短信或到点时触发刷新；设置页内置「**在最近任务中隐藏**」（开启前引导先在多任务界面加锁后台）、「**允许后台高耗电**」（忽略电池优化一键直达）以及「**允许自启动**」（国产 ROM 专属跳转）。
- **各系统实况上岛兼容性说明**：

| 系统 / ROM | 实况上岛表现 | 说明 |
| :--- | :--- | :--- |
| **原生 / 类原生 Android 16+**（Pixel、Nothing OS 等） | **原生支持上岛** | 通过 Android 16 标准 `POST_PROMOTED_NOTIFICATIONS` 接口直出状态栏胶囊与锁屏实况卡片 |
| **三星 One UI 8+**（Android 16+） | **支持上岛** | 标准 Live Updates 接入状态栏胶囊与锁屏 Now Bar |
| **OPPO ColorOS 16+ / 一加 OxygenOS 16+ / 真我** | **支持上岛** | 映射至流体云 / 通知岛（需在系统应用通知中允许实况更新） |
| **小米澎湃 OS 3+**（Android 16+） | **国际版支持 / 国行部分受限** | 国际版兼容标准 Live Updates；国行「超级岛」存在厂商场景白名单，未放行机型自动降级为置顶常驻通知 |
| **vivo OriginOS 6 / 7**（国行 Android 16/17） | **降级为置顶常驻通知** | 实机验证国行系统默认屏蔽第三方 `POST_PROMOTED_NOTIFICATIONS`（原子岛仅限 vivo 私有白名单）；定时唤醒与后台自动刷新仍正常可用 |
| **Android 10–15 及其他未开放 ROM** | **降级为置顶常驻通知** | 自动降级为静音置顶常驻通知，下班定时提醒与取完自动收起同样可用 |

### 6. 高度可定制设置与规则口令分享
- 「**显示与操作**」分区支持独立开关「快递房收起功能」「快递房一键已取」「桌面组件显示商品备注」「共用原图标」与「识别后自动删除原图」，并支持自由拖动调整首页三大区块顺序。
- **识别规则**支持自定义关键词、屏蔽误识别内容、规则模拟测试与增删排序；无论小区、校园还是写字楼，配好快递房规则后均可一键导出文本口令分享给家人、朋友或同事直接导入。

<p align="center">
  <img src="docs/screenshots/settings-rules.png" alt="设置页显示与操作及自定义识别规则" width="92%" />
</p>

<details>
<summary>示例规则口令格式（点击展开）</summary>

```text
【取件码识别规则】[{"stationNumber":1,"displayName":"1号快递房","badgeNumber":1,"keywords":["1号快递房","1号房","1号驿站"]}]
```

</details>

### 7. 隐私脱敏代取长图与历史包裹
- 勾选需要代拿的取件码即可一键生成清爽分组长图（自动匹配当前浅色/深色系统风格）发给家人、朋友或同事，默认勾选「**不分享商品备注**」隐藏备注防社死（所选包裹均无备注时自动隐藏该选项）。
- 已取包裹永久保存在本地「**历史包裹**」中，完整展示商品备注，支持按取件码、商品备注或快递房搜索，并可随时一键恢复或清空。

<p align="center">
  <img src="docs/screenshots/share-poster.png" alt="隐私脱敏代取分享长图" width="92%" />
</p>

## 安装说明

- **版本选择**：GitHub Release 同时提供 **`pickupcode-v3.7.0.apk`**（推荐完整版，含灵动岛/实况通知、离线 RapidOCR 截图识别与 63 款大师图标）与 **`pickupcode-v3.5.8.2（无截图识别轻量化版本）.apk`**（3.34 MB 轻量化版，不含截图识别，已同步支持灵动岛/实况通知与后台常驻）。
- **系统要求**：Android 10（API 29）及以上。
- **Android 15+ 侧载提示**：首次授予短信或通知权限时，需先在系统「应用信息」右上角点击「允许受限制的设置」，App 内置分步引导。
- **检查更新**：设置页内置 GitHub Release 与蓝奏云双渠道直达入口。

## 免责声明

**本项目遵循 [MIT License](/LICENSE) 开源，应用纯本地离线运行且不申请任何网络权限，仅供学习交流与日常便捷使用。**

## 开发

- [产品与技术规范](PRD.md)
- 构建 Release 安装包：`./gradlew assembleRelease`
- 运行单元测试：`./gradlew testDebugUnitTest`
