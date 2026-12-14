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
  <b>纯本地离线 · 零联网权限 · 免费开源的极简 Android 取件码管理应用</b>
</p>

<p align="center">
  <img src="docs/screenshots/cover.png" alt="取件码 v3.5.10 封面预览" width="100%" />
</p>

平时买快递，短信里一堆取件码混在验证码和推广中间，打开官方客户端还得先看开屏广告。「取件码」只专注做好“管取件码”这一件事：自动解析本地短信、按快递房归类、桌面小组件一眼看码一键核销，不接入任何广告或统计 SDK。

## 隐私与体量

- **物理断网级离线安全**：`AndroidManifest.xml` 仅声明 `READ_SMS` 与 `RECEIVE_SMS` 两项权限，**不申请 `INTERNET` 联网权限**，也不索取定位或相册存储权限；可选的通知读取与内嵌 RapidOCR（PP-OCRv4）离线截图识别均 100% 在本机运行，所有数据绝不上传云端。
- **原生体验**：基于 Kotlin + Jetpack Compose + Room + DataStore 原生开发，完整适配 Android 16 KB 内存页、深浅色模式与系统字体自适应。

<p align="center">
  <img src="docs/screenshots/permissions.png" alt="极简权限与零联网声明" width="92%" />
</p>

## 核心功能

### 1. 自动解析（短信 + 可选通知合并）与快递房分组
- 自动扫描最近 7 天快递短信，过滤验证码、营销信息与带 `-` 的驿站门牌号，支持拆分一信多码并按快递房自动归类。
- **可选通知读取与合并**：首次打开与应用短信授权在同一引导弹窗内按需开启，仅按内置白名单纯本地读取拼多多、菜鸟、淘宝、京东、抖音、顺丰、丰巢等主流快递/电商 App 通知，直接复用现有规则并与短信取件码自动合并去重；授权后设置页自动隐藏，零额外打扰。
- **离线截图识别（RapidOCR PP-OCRv4）**：支持在「+ 添加取件码 → 截图识别」中零相册权限选择截图，或在相册/微信/拼多多截完图直接「分享 → 取件码」；专门优化了 App 物流截图多码拆分、多驿站归类与商品信息自动备注，并支持在设置页开启「识别后自动删除原图」。
- 支持按 **名称**（A~Z 货架号自然升序）或 **到站时间** 排序；主界面快递房标题栏提供直观的「**一键已取**」按钮，单条支持勾选批量核销、长按「**复制 / 编辑 / 删除**」快捷操作，编辑弹窗内可直接修改取件码、归属快递房与商品备注。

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

### 4. 双风格纯矢量应用图标与高度可定制设置
- 全新原生 Android 纯 XML `VectorDrawable` 桌面图标，内置 **原研哉（默认 · 原生牛皮纸箱）** 与 **蒙德里安（经典三原色构图）** 两套极简几何风格，支持在「**设置 → 显示与操作 → 应用图标**」中随时预览与一键切换。

<p align="center">
  <img src="docs/logo-light.svg" alt="原研哉 · 原生牛皮纸箱" width="112" />&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<img src="docs/logo-mondrian.svg" alt="蒙德里安 · 经典三原色构图" width="112" />
</p>

- 「**显示与操作**」分区支持独立开关「快递房收起功能」「快递房一键已取」「桌面组件显示商品备注」「共用原图标」与「识别后自动删除原图」，并支持自由拖动调整首页三大区块顺序。
- **识别规则**支持自定义关键词、屏蔽误识别内容、规则模拟测试与增删排序；配好学校或小区的快递房规则后，可一键导出为文本口令分享给同学或室友直接导入。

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
- 勾选需要代拿的取件码即可一键生成清爽分组长图（自动匹配当前浅色/深色系统风格）发给室友或家人，默认勾选「**不分享商品备注**」隐藏备注防社死（所选包裹均无备注时自动隐藏该选项）。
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
