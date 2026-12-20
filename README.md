> [!NOTE]
> **寻找 iOS 版本？** 本项目仅面向 Android 平台。如果你使用 iPhone，可以看看另一位开发者 [@beibianyang886](https://github.com/beibianyang886) 开源的 iOS 取件码应用 **[取件通 · PickupCodes](https://github.com/beibianyang886/pickup-codes)**（支持用快捷指令自动读短信和本机 Vision 截图识码，也带灵动岛实时活动与桌面小组件，兼容 iOS 16+）。

<div align="center">
  <a href="https://github.com/MashiroJKB/pickupcode/releases">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg" />
      <source media="(prefers-color-scheme: light)" srcset="docs/logo-light.svg" />
      <img src="docs/logo-light.svg" alt="PickupCode Logo" width="128" />
    </picture>
  </a>
  
  <h1>取件码 · PickupCode</h1>

  <p><b>纯本地离线 · 零联网权限 · 免费开源的 Android 取件码管理工具</b></p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/v/release/MashiroJKB/pickupcode?style=flat-square&color=007AFF&label=Release" alt="Latest Release" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/stargazers"><img src="https://img.shields.io/github/stars/MashiroJKB/pickupcode?style=flat-square&color=F59E0B&label=Stars" alt="GitHub Stars" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/downloads/MashiroJKB/pickupcode/total?style=flat-square&color=34C759&label=Downloads" alt="Total Downloads" /></a>
    <a href="app/src/main/AndroidManifest.xml"><img src="https://img.shields.io/badge/INTERNET%20Permission-None-0A84FF?style=flat-square" alt="Zero Internet Permission" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/badge/Android-10%2B-3DDC84?style=flat-square" alt="Android 10+" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/github/license/MashiroJKB/pickupcode?style=flat-square&color=64748B" alt="MIT License" /></a>
    <a href="https://www.coolapk.com/u/10380546"><img src="https://img.shields.io/badge/%E9%85%B7%E5%AE%89-%E4%BD%9C%E8%80%85%E4%B8%BB%E9%A1%B5-11AB60?style=flat-square" alt="酷安主页" /></a>
  </p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-github-dark.svg" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-github-light.svg" /><img src="docs/btn-github-light.svg" alt="GitHub Release" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://mashirojk.lanzoub.com/b00ctlhpta"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-lanzou-dark.svg" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-lanzou-light.svg" /><img src="docs/btn-lanzou-light.svg" alt="蓝奏云下载（提取码 43tf）" height="40" /></picture></a>
  </p>

  <p><a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D"><b>Obtainium 一键追更</b></a>&nbsp;&nbsp;·&nbsp;&nbsp;<b>蓝奏云提取码：</b><code>43tf</code></p>

  <p>
    <a href="#为什么选择取件码">方案对比</a> ·
    <a href="#核心功能">核心功能</a> ·
    <a href="#安装与更新">安装与更新</a> ·
    <a href="#常见问题">常见问题</a> ·
    <a href="#开发与贡献">开发与贡献</a> ·
    <a href="#star-history">Star History</a>
  </p>
</div>

<p align="center">
  <img src="docs/screenshots/cover.png" alt="取件码 PickupCode 封面预览" width="100%" />
</p>

平时买快递，取件码散落在短信、App 通知和各家物流页里，走到货架前打开官方客户端还得先看开屏广告。**「取件码」只管取件码**。支持自定义校园、小区或写字楼的快递房规则，在本地汇总短信、通知和离线截图里的取件码，用桌面小组件一眼看码核销，不接入广告或统计 SDK。

## 为什么选择「取件码」？

| 维度 | 取件码（本项目） | 官方快递客户端 |
| :--- | :--- | :--- |
| **联网与隐私** | **无 `INTERNET` 权限**，物理断网纯本地离线 | 需登录账号并同步云端，收集设备信息 |
| **开屏广告与推送** | **无广告、无开屏，也不发营销推送** | 带开屏广告、营销弹窗和种草信息流 |
| **多源取件码聚合** | **短信 + 白名单通知 + 离线 RapidOCR 截图**三路合一 | 仅限自家平台包裹，跨平台割裂 |
| **桌面小组件体验** | **7 款固定尺寸**（双列 / 单列 / 快捷栏），免疫国产 ROM 变形 | 样式固定，多以推广入口为主 |
| **体积与版本自由** | **完整版 + 轻量版**双包可选，MIT 开源 | 动辄 150~300 MB+ |

> [!IMPORTANT]
> **物理断网级离线安全**：本项目绝不申请 `INTERNET` 联网权限，也不索取定位或相册存储权限。[`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) 仅声明本地短信读取（`READ_SMS` / `RECEIVE_SMS`）与纯本地实况通知、定时闹钟及忽略电池优化所需权限。可选的白名单通知读取与内嵌 RapidOCR（PP-OCRv4）离线截图识码均 **100% 在本机运行**，所有数据绝不上传云端。

<p align="center">
  <img src="docs/screenshots/permissions.png" alt="极简权限与零联网声明" width="92%" />
</p>

## 核心功能

### 1. 三路自动解析与快递房分组

- **短信自动扫描**：扫描最近 7 天快递短信，自动过滤验证码、营销短信与带 `-` 的驿站门牌号。支持拆分一信多码、兼容拼多多亮灯取货服务站短信，并按规则自动归入对应快递房。
- **白名单通知合并（可选）**：首次打开与应用短信授权在同一引导弹窗内按需开启，仅按内置白名单本地读取主流快递/电商 App 通知，并与短信取件码自动合并去重。授权后设置页自动隐藏。
- **离线截图识码（RapidOCR PP-OCRv4）**：支持「+ 添加取件码 → 截图识别」（零相册权限）或截完图直接「分享 → 取件码」：
  - 版面强锚点引擎自动屏蔽隐私小号分机与带区号打码手机号，减少重复码与误识假码。
  - 支持单字备注、电商前缀剥离与多行商品标题拼接，再次识码会自动更新自动生成的备注，手动改过的备注则保留不覆盖。
  - 可在设置页开启「**识别后自动删除原图**」。
- **高效归类与核销**：首页卡片、编辑弹窗和历史记录都能完整换行显示商品备注。「待分类快递房」提供逐条一键移动入口，支持按名称或到站时间排序，核销时可以整房「一键已取」、批量勾选或长按快捷操作。

<p align="center">
  <img src="docs/screenshots/home-light-dark.png" alt="首页主界面浅色与深色模式对比" width="92%" />
</p>

### 2. 7 款固定尺寸桌面小组件

缩放模式在国产 ROM 上容易拉伸变形，这里全部改用 **7 款固定尺寸小组件**，配备 1:1 真实系统选择器预览。桌面点击「**已取**」即可实时双向同步，也支持一键隐藏小组件上的商品备注保护隐私：

- **宽度 4 双列卡片**：`4×4` 全能双列（顶栏快捷入口 + 左右等宽双列独立卡片）、`4×3` 纯净双列、`4×2` 纯净双列
- **宽度 3 单列卡片**：`3×3` 纯净单列、`3×2` 纯净单列（同快递房无缝合并）
- **固定大图标快捷栏**：`4×1` 快捷栏、`3×1` 快捷栏（仅保留平台直达大图标）

<p align="center">
  <img src="docs/screenshots/widgets-4x4-4x2.png" alt="多尺寸桌面小组件预览" width="92%" />
</p>

### 3. 七大平台快捷入口直达

- 首页与桌面小组件内置 **菜鸟 APP / 菜鸟身份码 / 淘宝身份码 / 拼多多取件码 / 京东身份码 / 京东订单 / 抖音订单** 7 路直达入口，支持在设置页自由开关与长按拖动排序，全端实时同步。
- 菜鸟与京东入口默认以极简角标区分，也可在设置页开启「**共用原图标**」一键隐藏角标。

<p align="center">
  <img src="docs/screenshots/shortcuts.png" alt="平台快捷入口与自定义排序" width="92%" />
</p>

### 4. 63 款艺术大师纯矢量图标与每日轮换

- 内置 **63 款**原生 Android 纯 XML `VectorDrawable` 桌面图标（默认「原研哉 · 原生牛皮纸箱」），涵盖 **平面与工业、几何与错视、色域与超现实、波普与涂鸦、建筑与空间、东方与经典** 6 大艺术流派，可以按流派筛选或搜索关键词，也支持大图预览与「手气随机」。
- 支持开启「**每日随机轮换**」，每天首次打开自动换一款不重复的新大师图标（零后台常驻）。

<p align="center">
  <img src="docs/screenshots/app-icons.png" alt="63 款艺术大师纯矢量应用图标全览" width="100%" />
</p>

### 5. Android 16 灵动岛 / 实况通知与后台防杀

- **定时提醒与锁屏常驻**：支持上岛的系统自动呈现「**灵动岛**」，未开放上岛的系统自动降级为「**实况通知**」。默认开启每日定时（`17:30 ～ 22:00`，支持自定义与跨午夜时段）与锁屏常驻，也可切换「有件常驻」。状态栏胶囊显示 `N件待取`，展开极简汇总 `X个快递房 · Y个待取`，点击直达 App（不放核销按钮防误触），全部取完自动消失。
- **轻量后台防杀**：平时不占用后台内存，仅在收到新短信/通知或到点时触发刷新。设置页内置「在最近任务中隐藏」「允许后台高耗电」「允许自启动」快捷跳转引导。

**各系统 / ROM 实况上岛兼容性**

| 系统 / ROM | 实况上岛表现 | 说明 |
| :--- | :--- | :--- |
| **原生 / 类原生 Android 16+** | **支持上岛** | 调用标准 `POST_PROMOTED_NOTIFICATIONS` 接口，显示胶囊与锁屏卡片 |
| **三星 One UI 8+** | **支持上岛** | 标准 Live Updates 接入状态栏胶囊与锁屏 Now Bar |
| **OPPO ColorOS 16+**<br>**一加 OxygenOS 16+**<br>**真我** | **支持上岛** | 映射至流体云 / 通知岛（需在系统应用通知中允许实况更新） |
| **小米澎湃 OS 3+** | **国际版支持**<br>**国行不支持** | 国际版支持标准 Live Updates，国行「超级岛」暂不支持，自动降级为常驻通知 |
| **其他系统** | **降级为常驻通知** | 自动降级为静音置顶通知，定时提醒、后台刷新与取完自动收起均正常可用 |

### 6. 高度可定制设置与规则口令分享

- 「**显示与操作**」分区支持独立开关「快递房收起功能」「快递房一键已取」「桌面组件显示商品备注」「共用原图标」「识别后自动删除原图」，并可自由拖动首页三大区块顺序。
- **识别规则**可以自定义关键词、屏蔽误识别内容，支持增删排序和规则模拟测试。配好规则后一键导出文本口令，直接发给家人、室友或同事导入。

<p align="center">
  <img src="docs/screenshots/settings-rules.png" alt="设置页显示与操作及自定义识别规则" width="92%" />
</p>

示例规则口令格式：

```text
【取件码识别规则】[{"stationNumber":1,"displayName":"1号快递房","badgeNumber":1,"keywords":["1号快递房","1号房","1号驿站"]}]
```

### 7. 隐私脱敏代取长图与历史包裹

- 勾选需要代取的取件码一键生成清爽分组长图（自动匹配当前浅色/深色风格），默认勾选「**不分享商品备注**」防社死（所选包裹均无备注时自动隐藏该选项）。
- 已取包裹永久保存在本地「**历史包裹**」中，完整展示商品备注，支持按取件码、商品备注或快递房搜索，随时一键恢复或清空。

<p align="center">
  <img src="docs/screenshots/share-poster.png" alt="隐私脱敏代取分享长图" width="92%" />
</p>

## 安装与更新

### 版本选择

| 版本 | 当前安装包 | 体积 | 特性说明 |
| :--- | :--- | :--- | :--- |
| **完整版（推荐）** | `pickupcode-v3.7.0.apk` | 约 34.3 MB | 包含离线 RapidOCR 截图识码与 63 款大师图标，支持 Android 16 灵动岛/实况通知及 16 KB 内存页适配 |
| **轻量版** | `pickupcode-v3.5.8.2（无截图识别轻量版）.apk` | 约 3.34 MB | 移除离线 OCR 引擎，体积小巧，已同步支持灵动岛/实况通知、锁屏常驻与后台运行控制 |

### 下载与追更渠道

- **手动下载**：前往 [GitHub Releases](https://github.com/MashiroJKB/pickupcode/releases) 或 [蓝奏云网盘](https://mashirojk.lanzoub.com/b00ctlhpta)（提取码 `43tf`）。应用内设置页也提供双渠道直达入口。
- **Obtainium 自动追更**：已安装 [Obtainium](https://github.com/ImranR98/Obtainium) 的用户可点此 [**一键导入本仓库**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D)（默认匹配完整版主包，如需仅追踪轻量版，在导入后的「APK 过滤正则」中填入 `lite` 即可）。
- **系统要求**：Android 10（API 29）及以上。

> [!TIP]
> **Android 15+ 侧载授权提示**：首次授予短信或通知权限时，系统可能会提示“受限制的设置”。前往系统「应用信息」右上角点击「**允许受限制的设置**」即可，App 内置了分步引导。

## 常见问题

### 完整版和轻量版怎么选？可以互相覆盖安装吗？

- 日常只靠短信/App 通知收码、在意安装包体积，选 **3.34 MB 轻量版**即可。经常在拼多多/淘宝/微信里看到取件码截图需要本地识码，选 **完整版**。
- 两个版本签名与包名一致，**支持直接互相覆盖安装**，本地已保存的取件码、历史记录与快递房规则数据不会丢失。

### 有快递短信没识别出来，或者误识别了验证码怎么办？

- 可先在「设置 → 识别规则」里自定义关键词或添加屏蔽词，并用内置的「规则模拟测试」验证。
- 如果是常见驿站/快递公司的新模板，欢迎脱敏后去 [Issues](https://github.com/MashiroJKB/pickupcode/issues) 提交样例，后续版本会直接内置适配。

### 锁屏或后台收到新短信时，小组件/实况通知没有自动刷新？

- 国产 ROM 默认会限制后台自启与后台耗电。请在 App 设置页依次开启「**允许后台高耗电**」与「**允许自启动**」，并在多任务界面给应用加锁。

## 开发与贡献

### 技术栈

- **语言与 UI**：Kotlin · Jetpack Compose · Material 3
- **本地存储**：Room · DataStore
- **离线识码**：RapidOCR（PP-OCRv4）

### 本地构建

```bash
# 构建 Release 安装包
./gradlew assembleRelease

# 运行单元测试
./gradlew testDebugUnitTest
```

更多架构与产品细节见 [产品与技术规范（PRD.md）](PRD.md)。如果你有未适配的快递短信模板、国产 ROM 兼容性反馈或功能建议，欢迎提交 [Issue](https://github.com/MashiroJKB/pickupcode/issues)、Pull Request，或前往作者的 [酷安主页](https://www.coolapk.com/u/10380546) 交流反馈。

## 致谢

- [RapidOCR](https://github.com/RapidAI/RapidOCR) / PaddleOCR（PP-OCRv4）提供高质量离线文字识别能力
- [Obtainium](https://github.com/ImranR98/Obtainium) 提供便捷的开源应用自动更新支持
- [@beibianyang886](https://github.com/beibianyang886) 开发开源 iOS 版 [取件通 · PickupCodes](https://github.com/beibianyang886/pickup-codes)，并感谢对本项目的支持与交流

## 相关项目

- **[取件码助手（LSPosed 模块）](https://github.com/O-kai/Xiaomi-HyperOs-pickup-code-grabber)** by [@O-kai](https://github.com/O-kai)：面向已配置 LSPosed 框架的用户，无需短信权限即可提取短信和 App 通知里的取件码，支持写入小米 / ColorOS 系统待办与桌面小组件。
- **[取件通 · PickupCodes（iOS 版）](https://github.com/beibianyang886/pickup-codes)** by [@beibianyang886](https://github.com/beibianyang886)：iOS 16+ 平台的开源取件码应用，支持用快捷指令自动读短信和本机 Vision 截图识码，也带灵动岛实时活动与桌面小组件。

## Star History

<a href="https://www.star-history.com/?repos=MashiroJKB%2Fpickupcode&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&legend=top-left" />
 </picture>
</a>

## 开源协议与免责声明

- 本项目遵循 [MIT License](LICENSE) 开源。应用纯本地离线运行且不申请任何网络权限，仅供学习交流与日常便捷使用。
- **图标风格与知识产权声明**：应用内 63 款桌面图标均为原创纯 XML `VectorDrawable` 矢量图形，围绕「快递包裹 / 取件码」主题独立绘制，仅以各艺术流派与设计风格为灵感致敬，**与任何在世或已故艺术家、设计师及其所属机构均无授权、合作或背书关系**，且不用于任何商业用途。如相关权利人认为某款图标的名称或视觉元素存在不妥之处，请通过 [Issues](https://github.com/MashiroJKB/pickupcode/issues) 联系，作者将在核实后第一时间修改或移除。
