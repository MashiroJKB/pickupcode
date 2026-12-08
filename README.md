# 取件码

<p align="center">
  <a href="https://github.com/MashiroJKB/pickupcode/releases">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg" />
      <source media="(prefers-color-scheme: light)" srcset="docs/logo-light.svg" />
      <img src="docs/logo-light.svg" alt="PickupCode" width="136" />
    </picture>
  </a>
</p>

<p align="center">
  <b>纯本地离线 · 零联网权限 · 仅 3.3MB · 免费开源的极简 Android 取件码管理应用</b>
</p>

<p align="center">
  <img src="docs/screenshots/cover.png" alt="取件码 v3.5.1 封面预览" width="100%" />
</p>

平时买快递，短信里一堆取件码混在验证码和推广中间，打开官方客户端还得先看开屏广告。「取件码」只专注做好“管取件码”这一件事：自动解析本地短信、按快递房归类、桌面小组件一眼看码一键核销，不接入任何广告或统计 SDK。

## 隐私与体量

- **物理断网级离线安全**：`AndroidManifest.xml` 仅声明 `READ_SMS` 与 `RECEIVE_SMS` 两项短信权限，**不申请 `INTERNET` 联网权限**，也不索取通知监听、定位或存储权限，所有解析与数据均在本机完成。
- **原生轻量**：安装包仅 **3.3MB**，基于 Kotlin + Jetpack Compose + Room + DataStore 原生开发，深浅色模式与系统字体原生自适应。

<p align="center">
  <img src="docs/screenshots/permissions.png" alt="极简权限与零联网声明" width="92%" />
</p>

## 核心功能

### 1. 自动解析与快递房分组
- 自动扫描最近 7 天快递短信，过滤验证码与营销信息，支持拆分一信多码并按快递房自动归类。
- 支持按 **名称**（A~Z 货架号自然升序）或 **到站时间** 排序；主界面快递房标题栏提供直观的「**一键已取**」按钮，单条支持勾选批量核销、长按快捷操作与手动备注商品。

<p align="center">
  <img src="docs/screenshots/home-light-dark.png" alt="首页主界面浅色与深色模式对比" width="92%" />
</p>

### 2. 4×4 / 4×2 / 4×1 全尺寸桌面小组件
- 同时提供 **4×4 标准大卡片**（顶栏快捷入口 + 全宽合并列表）、**4×2 左右分栏紧凑卡片**（左栏待取统计 + 最多两列品牌图标，右栏同快递房无缝合并）与 **4×1 纯图标快捷栏**（仅保留平台跳转图标，支持横向自由缩至 **3×1 / 2×1** 且图标等比自适应）。
- 在桌面直接点击「**已取**」即可核销并实时双向同步；深浅色自动跟随系统，且支持在设置里一键关闭桌面小组件的包裹备注保护隐私。

<p align="center">
  <img src="docs/screenshots/widgets-4x4-4x2.png" alt="4x4、4x2 与可缩放 4x1 桌面小组件" width="92%" />
</p>

### 3. 六大平台快捷入口直达
- 首页与全尺寸桌面小组件均内置 **菜鸟APP / 菜鸟身份码 / 淘宝身份码 / 拼多多取件码 / 京东身份码 / 抖音订单** 6 路直达入口，支持在设置页自由开关与长按拖动排序，全端顺序实时同步。

<p align="center">
  <img src="docs/screenshots/shortcuts.png" alt="六大平台快捷入口与自定义排序" width="92%" />
</p>

### 4. 高度可定制与同校规则口令共享
- 设置页提供「**显示与操作**」分区，可独立开关「快递房收起功能」「快递房一键已取」与「桌面组件显示备注」，并支持自由拖动调整首页三大区块顺序。
- **识别规则**支持自定义关键词、规则模拟测试与增删排序；配好学校或小区的快递房规则后，可一键导出为文本口令分享给同学或室友直接导入。

<p align="center">
  <img src="docs/screenshots/settings-rules.png" alt="设置页显示与操作及自定义识别规则" width="92%" />
</p>

<details>
<summary>示例规则口令格式（点击展开）</summary>

```text
【取件码识别规则】[{"stationNumber":1,"displayName":"1号快递房","badgeNumber":1,"keywords":["1号快递房","1号房","1号驿站"]}]
```

</details>

### 5. 隐私脱敏代取长图与历史包裹
- 勾选需要代拿的取件码即可一键生成清爽分组长图发给室友或家人，默认勾选「**不分享包裹名称**」隐藏商品备注防社死。
- 已取包裹永久保存在本地「**历史包裹**」中，支持按取件码、商品备注或快递房搜索，并可随时一键恢复或清空。

<p align="center">
  <img src="docs/screenshots/share-poster.png" alt="隐私脱敏代取分享长图" width="92%" />
</p>

## 安装

<p>
  <a href="https://github.com/MashiroJKB/pickupcode/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-github-dark.svg" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-github-light.svg" /><img src="docs/btn-github-light.svg" alt="GitHub Release" height="42" /></picture></a>&nbsp;&nbsp;<a href="https://mashirojk.lanzoub.com/b00ctlhpta"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-lanzou-dark.svg" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-lanzou-light.svg" /><img src="docs/btn-lanzou-light.svg" alt="蓝奏云下载" height="42" /></picture></a>
</p>

蓝奏云提取码：

```text
43tf
```

- **系统要求**：Android 10（API 29）及以上。
- **Android 15+ 侧载提示**：首次授予短信权限时，需先在系统「应用信息」右上角点击「允许受限制的设置」，App 内置分步引导。
- **检查更新**：设置页内置 GitHub Release 与蓝奏云双渠道直达入口。

## 免责声明

**本项目遵循 [MIT License](/LICENSE) 开源，应用纯本地离线运行且不申请任何网络权限，仅供学习交流与日常便捷使用。**

## 开发

- [产品与技术规范](PRD.md)
- 构建 Release 安装包：`./gradlew assembleRelease`
- 运行单元测试：`./gradlew testDebugUnitTest`
