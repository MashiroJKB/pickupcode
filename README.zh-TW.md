> [!NOTE]
> **尋找 iOS 版本？** 本專案僅面向 Android 平台。如果你使用 iPhone，可以看看另一位開發者 [@beibianyang886](https://github.com/beibianyang886) 開源的 iOS 取件碼應用程式 **[取件通 · PickupCodes](https://github.com/beibianyang886/pickup-codes)**（支援用捷徑自動讀取簡訊與本機 Vision 截圖辨識，亦提供動態島即時活動與桌面小工具，相容 iOS 16+）。

<div align="center">
  <a href="https://github.com/MashiroJKB/pickupcode/releases">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg?v=2" />
      <source media="(prefers-color-scheme: light)" srcset="docs/logo-light.svg?v=2" />
      <img src="docs/logo-light.svg?v=2" alt="PickupCode Logo" width="128" />
    </picture>
  </a>

  <h1>取件碼 · PickupCode</h1>

  <p><a href="README.md">简体中文</a> · <b>繁體中文</b> · <a href="README.en.md">English</a></p>

  <p><b>純本機離線 · 零連網權限 · 免費開源的 Android 取件碼管理工具</b></p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/v/release/MashiroJKB/pickupcode?style=flat-square&color=007AFF&label=Release" alt="Latest Release" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/stargazers"><img src="https://img.shields.io/github/stars/MashiroJKB/pickupcode?style=flat-square&color=F59E0B&label=Stars" alt="GitHub Stars" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/downloads/MashiroJKB/pickupcode/total?style=flat-square&color=34C759&label=Downloads" alt="Total Downloads" /></a>
    <a href="app/src/main/AndroidManifest.xml"><img src="https://img.shields.io/badge/INTERNET%20Permission-None-0A84FF?style=flat-square" alt="Zero Internet Permission" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/badge/Android-10%2B-3DDC84?style=flat-square" alt="Android 10+" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MITNC--1.0-D93E3E?style=flat-square" alt="MIT + NO CLAUDE License (MITNC-1.0)" /></a>
    <a href="https://www.coolapk.com/u/10380546"><img src="https://img.shields.io/badge/%E9%85%B7%E5%AE%89-Yotsubato-11AB60?style=flat-square" alt="酷安主頁 Yotsubato" /></a>
  </p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-github-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-github-light.svg?v=2" /><img src="docs/btn-github-light.svg?v=2" alt="GitHub Release" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://mashirojk.lanzoub.com/b00ctlhpta"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-lanzou-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-lanzou-light.svg?v=2" /><img src="docs/btn-lanzou-light.svg?v=2" alt="藍奏雲下載（提取碼 43tf）" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-obtainium-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-obtainium-light.svg?v=2" /><img src="docs/btn-obtainium-light.svg?v=2" alt="Obtainium 追更" height="40" /></picture></a>
  </p>

  <p><b>藍奏雲提取碼：</b><code>43tf</code>&nbsp;&nbsp;·&nbsp;&nbsp;完整版（含離線 OCR）與輕量版雙包可選</p>

  <p>
    <a href="#為什麼選擇取件碼">方案對比</a> ·
    <a href="#核心功能">核心功能</a> ·
    <a href="#安裝與更新">安裝與更新</a> ·
    <a href="#常見問題">常見問題</a> ·
    <a href="#開發與貢獻">開發與貢獻</a> ·
    <a href="#star-history">Star History</a>
  </p>
</div>

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/cover.png?v=3.8.1" alt="取件碼 PickupCode 封面預覽" width="100%" />
</p>

平時網購，取件碼常散落在簡訊、App 通知與各家物流頁面裡，走到貨架前打開官方用戶端還得先看開屏廣告。**「取件碼」只專心管取件碼**。支援自訂校園、社區或商辦大樓的快遞房規則，在本機彙整簡訊、通知與離線截圖裡的取件碼，透過桌面小工具一眼看碼核銷，不接入任何廣告或統計 SDK。

## 為什麼選擇「取件碼」？

| 維度 | 取件碼（本專案） | 官方快遞用戶端 |
| :--- | :--- | :--- |
| **連網與隱私** | **無 `INTERNET` 權限**，實體斷網純本機離線 | 需登入帳號並同步雲端，蒐集裝置資訊 |
| **開屏廣告與推播** | **無廣告、無開屏，也不發行銷推播** | 含開屏廣告、行銷彈窗與資訊流 |
| **多源取件碼聚合** | **簡訊 + 白名單通知 + 離線 RapidOCR 截圖**三路合一 | 僅限自家平台包裹，跨平台割裂 |
| **桌面小工具體驗** | **7 款固定尺寸**（雙欄 / 單欄 / 捷徑列），避免系統拉伸變形 | 樣式固定，多以推廣入口為主 |
| **體積與版本自由** | **完整版 + 輕量版**雙包可選，MIT + NO CLAUDE（MITNC-1.0） | 動輒 150~300 MB+ |

> [!IMPORTANT]
> **實體斷網級離線安全**：本專案絕不申請 `INTERNET` 連網權限，也不索取定位或相簿儲存權限。[`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) 僅宣告本機簡訊讀取（`READ_SMS` / `RECEIVE_SMS`）與純本機即時通知、定時鬧鐘及忽略電池最佳化所需權限。可選的白名單通知讀取與內嵌 RapidOCR（PP-OCRv4）離線截圖辨識皆 **100% 在本機執行**，所有資料絕不上傳雲端。

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/permissions.png?v=3.8.1" alt="極簡權限與零連網聲明" width="92%" />
</p>

## 核心功能

### 1. 三路自動解析與快遞房分組

- **簡訊自動掃描與三級解析**：掃描最近 7 天快遞簡訊，經過負向攔截、顯式標籤與弱語境辨識三級管線，過濾普通驗證碼與行銷推廣，也能排除在途通知與含 `-` 的驛站門牌號。支援拆分一訊多碼與複合區域碼，相容拼多多亮燈取貨服務站簡訊，並依規則自動歸入對應快遞房。
- **白名單通知合併（可選）**：僅依內建白名單本機讀取快遞與電商 App 通知（涵蓋拼多多、菜鳥、淘寶、京東與順豐等主流平台，同步支援小紅書、得物、唯品會、B 站、快手與美團，以及受控微信服務通知），並與簡訊取件碼自動合併去重。也可在設定中按需開啟「監聽系統簡訊通知」補盲 5G 訊息 / 服務訊息，或開啟「收到已取通知自動核銷」。
- **離線截圖辨識（RapidOCR PP-OCRv4）**：支援「+ 新增取件碼 → 截圖辨識」（零相簿權限）或截圖後直接「分享 → 取件碼」：
  - 版面強錨點引擎自動定位菜鳥詳情頁頂部商品欄，屏蔽隱私小號分機與帶區碼打碼手機號，並依卡片邊界分桶拆分多包裹截圖。
  - 內建商品標題清洗器自動剝離促銷與平台前綴並拼接多行標題。再次辨識會自動更新自動產生的備註，手動修改過的備註則保留不覆蓋。
  - 可在設定頁開啟「**辨識後自動刪除原圖**」。
- **智慧歸類、超期預警與核銷**：首頁卡片、編輯視窗與歷史紀錄都能完整換行顯示商品備註，支援超期滯留本機標紅預警（預設 3 天，可自訂）。支援「自動新增驛站」與「誤合併快遞房手動規則拆分」，待分類包裹提供逐筆一鍵歸類；核銷時支援整房「一鍵已取」、批次勾選（點選後頂欄固定）或長按快捷操作。

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/home-light-dark.png?v=3.8.1" alt="首頁主介面淺色與深色模式對比" width="92%" />
</p>

### 2. 7 款固定尺寸桌面小工具

縮放模式在客製化 Android 系統上容易拉伸變形，這裡全部改用 **7 款固定尺寸小工具**，配備 1:1 淺/深色自適應系統選擇器預覽，並在設定內提供一鍵新增引導。桌面點擊「**已取**」即可即時雙向同步，也支援一鍵隱藏小工具上的商品備註保護隱私：

- **寬度 4 雙欄卡片**：`4×4` 全能雙欄（頂欄捷徑 + 左右等寬雙欄獨立卡片）、`4×3` 純淨雙欄、`4×2` 緊湊雙欄
- **寬度 3 單欄卡片**：`3×3` 純淨單欄、`3×2` 緊湊單欄（同快遞房無縫合併）
- **固定大圖示捷徑列**：`4×1` 捷徑列、`3×1` 捷徑列（僅保留平台直達大圖示）

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/widgets-4x4-4x2.png?v=3.8.1" alt="多尺寸桌面小工具預覽" width="92%" />
</p>

### 3. 15 路主流平台捷徑直達

- 首頁與桌面小工具內建 **15 路**直達入口：身分碼與取件碼涵蓋菜鳥（App 及身分碼）、淘寶（身分碼及待收貨）、拼多多（取件碼及待收貨）和京東（身分碼及訂單），訂單直達亦接入抖音（含極速版）、小紅書與得物，以及唯品會、B 站會員購、快手（含極速版）和美團。全部入口皆支援於設定頁自由開關與長按拖曳排序，全端即時同步。
- 身分碼與取件碼入口統一採用純向量極簡條碼角標區分，也可於設定頁開啟「**共用原圖示**」一鍵隱藏角標。

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/shortcuts.png?v=3.8.1" alt="平台捷徑入口與自訂排序" width="92%" />
</p>

### 4. 63 款藝術大師純向量圖示與每日輪換

- 內建 **63 款**原生 Android 純 XML `VectorDrawable` 桌面圖示（預設「原研哉 · 原生牛皮紙箱」），涵蓋 **平面與工業、幾何與錯視、色域與超現實、波普與塗鴉、建築與空間、東方與經典** 6 大藝術流派，支援按流派篩選、關鍵字搜尋、大圖預覽與「手氣隨機」。
- 支援開啟「**每日隨機輪換**」，每天首次開啟自動更換一款不重複的新大師圖示（零背景常駐）。

<p align="center">
  <img src="docs/screenshots/app-icons.png" alt="63 款藝術大師純向量應用程式圖示全覽" width="100%" />
</p>

### 5. Android 16 動態島 / 即時動態通知與背景保活

- **定時提醒與鎖定畫面常駐**：支援上島的系統自動呈現「**動態島**」，未開放上島的系統自動降級為「**即時動態通知**」。預設開啟每日定時（`17:30 ～ 22:00`，支援自訂與跨午夜時段）與鎖定畫面常駐，亦可切換「有件常駐」。狀態列膠囊顯示 `N件待取`，通知列小圖示同步目前自訂應用程式圖示風格，展開顯示極簡彙總 `X個快遞房 · Y個待取`，點擊直達 App，全部取完自動消失。
- **輕量背景防殺與前置引導**：平時不佔用背景記憶體，僅於收到新簡訊/通知或到點時觸發重新整理。開啟即時通知或通知讀取前內建兩步背景保活引導，設定頁亦提供「在最近任務中隱藏」「允許背景高耗電」「允許自啟動」快速跳轉。

**各系統 / ROM 動態島相容性**

| 系統 / ROM | 動態島表現 | 說明 |
| :--- | :--- | :--- |
| **原生 / 類原生 Android 16+** | **支援上島** | 呼叫標準 `POST_PROMOTED_NOTIFICATIONS` 介面，顯示膠囊與鎖定畫面卡片 |
| **三星 One UI 8+** | **支援上島** | 標準 Live Updates 接入狀態列膠囊與鎖定畫面 Now Bar |
| **OPPO ColorOS 16+**<br>**一加 OxygenOS 16+**<br>**真我** | **支援上島** | 對應至流體雲 / 通知島（需於系統應用程式通知中允許即時更新） |
| **小米澎湃 OS 3+** | **支援動態島** | 升級至 Android 16 後原生支援 Live Updates 動態島提醒 |
| **其他系統** | **降級為常駐通知** | 自動降級為靜音置頂通知，定時提醒、背景更新與取完自動收合皆正常可用 |

### 6. 二級分類設定、三語介面、本機備份與規則分享

- **清晰二級設定與三語切換**：收攏為「外觀與版面」「辨識與規則」「通知與背景保活」「資料與備份」「關於與更新」5 大入口，內建 **简体中文 / 繁體中文 / English** 應用程式內即時切換（涵蓋全量 63 款大師圖示畫廊、桌面小工具與即時通知），支援一鍵開關**冬日聖誕主題**（輕量飄雪、底欄聖誕帽與空狀態聖誕樹），並提供一鍵新增桌面小工具引導、桌面長按捷徑（App Shortcuts）設定與控制中心快捷磁磚（Quick Settings Tile）。
- **零權限本機完整 JSON 備份**：基於系統 SAF 檔案選擇器匯出或還原 `pickupcode-backup-YYYYMMDD.json`（不額外申請儲存權限），包含快遞房規則與屏蔽詞，連同全部偏好設定及待取和歷史包裹一併保留，換機或跨版本升級前可一鍵留底。
- **開箱預設與規則分享**：內建「校園多快遞房 / 社區多驛站」開箱範本，支援自訂關鍵字與屏蔽誤辨識詞，並提供誤合併規則拆分與可解釋模擬測試。設好規則後可匯出純文字口令或本機 QR Code，發給家人、室友或同事掃碼匯入。

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/settings-rules.png?v=3.8.1" alt="設定頁顯示與操作及自訂辨識規則" width="92%" />
</p>

### 7. 隱私脫敏代取長圖與歷史包裹

- 勾選需要代取的取件碼一鍵產生清爽分組長圖（自動配對目前淺色/深色風格），預設勾選「**不分享商品備註**」保護隱私。
- 已取包裹永久儲存在本機「**歷史包裹**」中，完整顯示商品備註，支援依取件碼、商品備註或快遞房搜尋，隨時一鍵還原或清除。

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/share-poster.png?v=3.8.1" alt="隱私脫敏代取分享長圖" width="92%" />
</p>

## 安裝與更新

### 版本選擇

| 版本 | 目前安裝包 | 體積 | 特性說明 |
| :--- | :--- | :--- | :--- |
| **完整版（推薦）** | `pickupcode-v3.8.2-full.apk` | 約 34.3 MB | 內含離線 RapidOCR 截圖辨識、63 款大師圖示與 15 路捷徑入口，支援櫃號/貨架二級位置顯示、全端三語、冬日聖誕主題、本機 JSON 備份及 Android 16 動態島/即時通知（適配 16 KB 記憶體頁） |
| **輕量版** | `pickupcode-v3.8.2-lite.apk` | 約 3.95 MB | 移除離線 OCR 引擎，體積小巧，其餘功能與完整版完全同步（含簡訊/通知辨識、二級位置顯示、全端三語、冬日聖誕主題、本機 JSON 備份與動態島/即時通知） |

### 下載與追更管道

- **手動下載**：前往 [GitHub Releases](https://github.com/MashiroJKB/pickupcode/releases) 或 [藍奏雲網盤](https://mashirojk.lanzoub.com/b00ctlhpta)（提取碼 `43tf`）。應用程式內設定頁也提供雙管道直達入口。
- **Obtainium 自動追更**：已安裝 [Obtainium](https://github.com/ImranR98/Obtainium) 的使用者可點此 [**一鍵匯入本倉庫**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D)（預設追蹤完整版，如需僅追蹤輕量版，在匯入後的「APK 過濾正則」填入 `lite` 即可）。
- **系統需求**：Android 10（API 29）及以上。

> [!TIP]
> **Android 15+ 側載授權提示**：首次授予簡訊或通知權限時，系統可能會提示「受限制的設定」。前往系統「應用程式資訊」右上角點擊「**允許受限制的設定**」即可，App 內建了分步引導。

## 常見問題

### 完整版和輕量版怎麼選？可以互相覆蓋安裝嗎？

- 日常只靠簡訊/App 通知收碼、在意安裝包體積，選 **3.9 MB 輕量版**即可。經常需要辨識物流截圖取件碼，選 **完整版**。
- 同大版本（3.x 系列）下兩版本簽章與包名一致，**支援直接互相覆蓋安裝**，本機資料不會遺失。後續 **v4.0.0** 計畫切換正式簽章，升級前請先在「設定 → 資料與備份」匯出 JSON 備份，安裝新版後一鍵匯入即可完整還原。

### 給了簡訊權限還是讀不到簡訊怎麼辦？

- **小米 / 澎湃 OS**：需額外前往系統「應用程式資訊 → 權限管理 → 其他權限 → 通知類簡訊」設為「始終允許」。
- **5G 訊息 / 服務訊息（網路簡訊）**：部分無發件人號碼的網路簡訊不走傳統簡訊庫，可在系統簡訊設定中關閉「5G 訊息 / 服務訊息」，或在 App「設定 → 通知與背景保活」開啟通知讀取及「監聽系統簡訊通知」作為補盲。

### 有快遞簡訊沒辨識出來，或誤辨識驗證碼怎麼辦？

- 可先在「設定 → 辨識與規則」自訂關鍵字或新增屏蔽詞，並用內建「模擬測試」驗證。
- 若為常見驛站/快遞的新模板，歡迎去識別化後至 [Issues](https://github.com/MashiroJKB/pickupcode/issues) 提交範例，後續版本將內建適配。

### 鎖定畫面或背景收到新簡訊時，小工具/即時通知沒有自動更新？

- 部分客製系統預設會限制背景自啟與背景耗電。請於 App 設定頁依序開啟「**允許背景高耗電**」與「**允許自啟動**」，並在多工介面鎖定本應用。

## 開發與貢獻

```bash
# 建置雙版本 Release 安裝包
./gradlew assembleRelease

# 執行單元測試
./gradlew testDebugUnitTest
```

更多架構細節見 [產品與技術規範（PRD.md）](PRD.md)。歡迎透過 [Issues](https://github.com/MashiroJKB/pickupcode/issues)、Pull Request 或作者的 [酷安主頁（Yotsubato）](https://www.coolapk.com/u/10380546) 回饋建議。

## 致謝

- [RapidOCR](https://github.com/RapidAI/RapidOCR) / PaddleOCR（PP-OCRv4）提供高品質離線文字辨識能力
- [Obtainium](https://github.com/ImranR98/Obtainium) 提供便利的開源應用自動更新支援
- [@beibianyang886](https://github.com/beibianyang886) 開發開源 iOS 版 [取件通 · PickupCodes](https://github.com/beibianyang886/pickup-codes)

## 相關專案

- **[取件碼助手（LSPosed 模組）](https://github.com/O-kai/Xiaomi-HyperOs-pickup-code-grabber)** by [@O-kai](https://github.com/O-kai)：面向已配置 LSPosed 框架的使用者，無需簡訊權限即可提取簡訊與 App 通知中的取件碼。
- **[取件通 · PickupCodes（iOS 版）](https://github.com/beibianyang886/pickup-codes)** by [@beibianyang886](https://github.com/beibianyang886)：iOS 16+ 平台的開源取件碼應用，支援捷徑自動讀取簡訊、本機 Vision 截圖辨識、動態島即時活動與桌面小工具。

## Star History

<a href="https://www.star-history.com/?repos=MashiroJKB%2Fpickupcode&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&legend=top-left" />
 </picture>
</a>

## 開源授權與免責聲明

- 本專案採用 [MIT + NO CLAUDE License (MITNC-1.0)](LICENSE) 授權發佈。應用程式純本機離線執行且不申請任何網路權限，僅供學習交流與日常便利使用。
- **圖示風格與智慧財產權聲明**：應用程式內 63 款桌面圖示皆為原創純 XML `VectorDrawable` 向量圖形，圍繞「快遞包裹 / 取件碼」主題獨立繪製，僅以各藝術流派與設計風格為靈感致敬，**與任何在世或已故藝術家、設計師及其所屬機構均無授權、合作或背書關係**，且不用於任何商業用途。如相關權利人認為某款圖示的名稱或視覺元素存在不妥之處，請透過 [Issues](https://github.com/MashiroJKB/pickupcode/issues) 聯繫，作者將在核實後第一時間修改或移除。
- 應用程式內涉及的第三方平台名稱及圖示版權歸各自權利人所有，僅用於本機快速跳轉識別。
