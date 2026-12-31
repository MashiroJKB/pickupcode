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
    <a href="https://github.com/MashiroJKB/pickupcode/stargazers"><img src="https://img.shields.io/github/stars/MashiroJKB/pickupcode?style=flat-square&color=F59E0B&label=Stars" alt="GitHub Stars" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/v/release/MashiroJKB/pickupcode?style=flat-square&color=007AFF&label=Release" alt="Latest Release" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/downloads/MashiroJKB/pickupcode/total?style=flat-square&color=34C759&label=Downloads" alt="Total Downloads" /></a>
    <a href="https://www.coolapk.com/u/10380546"><img src="https://img.shields.io/badge/%E9%85%B7%E5%AE%89-Yotsubato-11AB60?style=flat-square" alt="酷安主頁 Yotsubato" /></a>
    <a href="https://qm.qq.com/q/5JsbrEMlpu"><img src="https://img.shields.io/badge/QQ%E7%BE%A4-PickupCode-12B7F5?style=flat-square" alt="加入 QQ 群 PickupCode" /></a>
  </p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-github-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-github-light.svg?v=2" /><img src="docs/btn-github-light.svg?v=2" alt="GitHub Release" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://mashirojk.lanzoub.com/b00ctlhpta"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-lanzou-zh-tw-dark.svg?v=3" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-lanzou-zh-tw-light.svg?v=3" /><img src="docs/btn-lanzou-zh-tw-light.svg?v=3" alt="藍奏雲下載（提取碼 43tf）" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-obtainium-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-obtainium-light.svg?v=2" /><img src="docs/btn-obtainium-light.svg?v=2" alt="Obtainium 追更" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://xinquji.com"><img src="https://xinquji.com/badge" alt="Featured on 新趣集" height="40" /></a>
  </p>

  <p>提供標準版（含離線 OCR）與 <code>lite</code> 輕量版&nbsp;&nbsp;·&nbsp;&nbsp;<b>藍奏雲提取碼：</b><code>43tf</code></p>

  <p>
    <a href="#為什麼選擇取件碼">方案對比</a> ·
    <a href="#核心功能">核心功能</a> ·
    <a href="#安裝與更新">安裝與更新</a> ·
    <a href="#常見問題">常見問題</a> ·
    <a href="#開發與貢獻">開發與貢獻</a> ·
    <a href="#致謝">致謝</a> ·
    <a href="#star-history">Star History</a>
  </p>
</div>

<p align="center">
  <img src="docs/screenshots/zh-TW/cover.png?v=5" alt="取件碼 PickupCode 封面預覽" width="100%" />
</p>

平時網購，取件碼常散落在簡訊、App 通知與各家物流頁面裡，走到貨架前打開官方用戶端還得先看開屏廣告。**「取件碼」只專心管取件碼**。支援自訂校園、社區或商辦大樓的快遞房規則，在本機彙整簡訊、通知與離線截圖裡的取件碼，透過桌面小工具一眼看碼核銷，不接入任何廣告或統計 SDK。

## 為什麼選擇「取件碼」？

| 維度 | 取件碼（本專案） | 官方快遞用戶端 |
| :--- | :--- | :--- |
| **連網與隱私** | **無 `INTERNET` 權限**，實體斷網純本機離線 | 需登入帳號並同步雲端，蒐集裝置資訊 |
| **開屏廣告與推播** | **無廣告、無開屏，也不發行銷推播** | 含開屏廣告、行銷彈窗與資訊流 |
| **多源取件碼聚合** | **簡訊 + 可管理應用程式通知 + 離線 RapidOCR 截圖**三路合一 | 僅限自家平台包裹，跨平台割裂 |
| **桌面小工具體驗** | **7 款固定尺寸**（雙欄 / 單欄 / 捷徑列），避免系統拉伸變形 | 樣式固定，多以推廣入口為主 |
| **體積與版本自由** | **標準版 + `lite` 輕量版**雙包可選，MIT + NO CLAUDE（MITNC-1.0） | 動輒 150~300 MB+ |

> [!IMPORTANT]
> **實體斷網級離線安全**：本專案絕不申請 `INTERNET` 連網權限，也不索取定位、`QUERY_ALL_PACKAGES` 或相簿儲存權限。首次安裝無強制授權彈窗，所有權限收歸「設定 → 權限」頁由使用者按需自主開關。[`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) 僅宣告本機簡訊讀取（`READ_SMS` / `RECEIVE_SMS`）與純本機即時通知、單幀截圖、定時鬧鐘及忽略電池最佳化所需權限。可選的應用程式通知讀取（支援依應用程式自主開關、嚴格過濾驗證碼/金融帳單與一般私訊，僅離線留存近 7 天已辨識/簽收/明確到件類通知並隨時可一鍵清除）與內嵌 RapidOCR（PP-OCRv4）離線截圖辨識皆 **100% 在本機執行**，所有資料絕不上傳雲端。

<p align="center">
  <img src="docs/screenshots/zh-TW/permissions.png?v=4" alt="極簡權限與零連網聲明" width="92%" />
</p>

## 核心功能

### 1. 三路自動解析與快遞房分組

- **簡訊三級解析**：自動掃描最近 7 天取件簡訊，依負向攔截、顯式標籤與弱語境管線過濾驗證碼、促銷、在途提醒及含 `-` 門牌號；支援一訊多碼、複合區域碼、拼多多亮燈服務站以及「憑快遞單號後五位查詢」類簡訊。
- **應用程式通知合併與歷史重掃（可選）**：預設支援於本機讀取第三方應用程式通知（一般應用需具備明確取件語境防誤報，系統簡訊由「讀取簡訊通知」獨立開關控制），可於「設定 → 權限 → 監聽應用程式管理」單獨開關或一鍵切為「僅常見快遞電商」；並於「歷史通知紀錄」支援一鍵掃描目前通知列及純離線留存近 7 天已辨識/簽收/明確到件類通知（嚴格屏蔽登入支付驗證碼、金融帳單與一般私訊，隨時可一鍵清除）；另可於「設定 → 辨識與規則」開啟「收到已取通知自動核銷」。
- **離線截圖辨識（RapidOCR PP-OCRv4）**：支援下拉控制中心「**截圖辨識取件碼**」單幀直識、「**相簿匯入取件碼**」、零相簿權限 Photo Picker 或相簿直接分享匯入：
  - 適配菜鳥、淘寶、拼多多、京東與微信小店物流截圖，自動屏蔽隱私小號與打碼手機號，依卡片邊界拆分多包裹。
  - 自動清洗商品標題促銷前綴，再次辨識更新自動備註同時保護手動備註；可選「**辨識後自動刪除原圖**」。
- **二級位置、常用備註預設與防誤觸核銷**：支援櫃號/貨架二級位置前綴與自然排序（全域或依房開關）；商品備註提供**常用預設膠囊**（單擊填入、自動記憶新詞、長按刪除）與首頁顯示開關；支援超期滯留預警（1–7 天滾輪可調）、防誤觸左滑核銷、整房一鍵已取與批次勾選。

<details>
<summary>查看內建推薦的常見快遞與電商 App 預設（30+ 家，可於「監聽應用程式管理」一鍵切換或單獨開關）</summary>

- **電商與本地生活**：拼多多、菜鳥、淘寶、天貓、阿里巴巴（1688）、閒魚、淘特、京東、京喜、抖音（含極速版）、小紅書、得物、唯品會、小米有品、蘇寧易購、嗶哩嗶哩、快手（含極速版）、美團（含外賣 / 優選）、淘寶閃購（餓了麼）
- **快遞與驛站**：順豐速運、豐巢、京東快遞、德邦快遞、快遞100、中通、圓通、申通、韻達、極兔、中國郵政 EMS、兔喜生活 / 兔喜快遞超市
- **受控入口**：支付寶（菜鳥小程式通知）、微信（嚴格限定含快遞/取件關鍵字的服務通知）

</details>

<p align="center">
  <img src="docs/screenshots/zh-TW/home-light-dark.png?v=5" alt="首頁主介面淺色與深色模式對比" width="92%" />
</p>

### 2. 7 款固定尺寸桌面小工具

縮放模式在客製化 Android 系統上容易拉伸變形，這裡全部改用 **7 款固定尺寸小工具**，配備 1:1 淺/深色自適應系統選擇器預覽，並在設定內提供一鍵新增引導。桌面點擊「**已取**」即可即時雙向同步，也支援一鍵隱藏小工具上的商品備註保護隱私：

- **寬度 4 雙欄卡片**：`4×4` 全能雙欄（頂欄捷徑 + 左右等寬雙欄獨立卡片）、`4×3` 純淨雙欄、`4×2` 緊湊雙欄
- **寬度 3 單欄卡片**：`3×3` 純淨單欄、`3×2` 緊湊單欄（同快遞房無縫合併）
- **固定大圖示捷徑列**：`4×1` 捷徑列、`3×1` 捷徑列（僅保留平台直達大圖示）

<p align="center">
  <img src="docs/screenshots/zh-TW/widgets-4x4-4x2.png?v=4" alt="多尺寸桌面小工具預覽" width="92%" />
</p>

### 3. 18 路主流平台捷徑直達

- 首頁與桌面小工具內建 **18 路**直達入口：身分碼與取件碼涵蓋菜鳥（App 及身分碼）、淘寶（身分碼及待收貨）、拼多多（身分碼、待取件及待收貨）和京東（身分碼及訂單），訂單直達亦接入抖音（含極速版）、美團、淘寶閃購訂單、小紅書、快手（含極速版）、阿里巴巴待收貨、唯品會、得物與 B 站會員購。全部入口皆支援於「設定 → 快捷入口與組件」自由開關與流暢拖曳排序，全端即時同步。
- 身分碼與取件碼入口統一採用純向量極簡條碼角標區分，也可於設定頁開啟「**共用原圖示**」一鍵隱藏角標。
- **下拉控制中心雙快捷磁磚（Quick Settings Tiles）**：提供「**截圖辨識取件碼**」與「**相簿匯入取件碼**」兩枚控制中心捷徑，採用專屬無頂缺口 + 左立面「34」條碼單色快遞盒圖示。

<p align="center">
  <img src="docs/screenshots/zh-TW/shortcuts.png?v=5" alt="18 路平台捷徑入口與外觀版面設定" width="92%" />
</p>

### 4. 63 款藝術大師純向量圖示與每日輪換

- 內建 **63 款**原生 Android 純 XML `VectorDrawable` 桌面圖示（預設「原研哉 · 原生牛皮紙箱」），涵蓋 **平面與工業、幾何與錯視、色域與超現實、波普與塗鴉、建築與空間、東方與經典** 6 大藝術流派，支援按流派篩選、關鍵字搜尋、大圖預覽與「手氣隨機」。
- 支援開啟「**每日隨機輪換**」，每天首次開啟自動更換一款不重複的新大師圖示（零背景常駐）。

<p align="center">
  <img src="docs/screenshots/zh-TW/app-icons.png?v=5" alt="63 款藝術大師純向量應用程式圖示全覽" width="100%" />
</p>

### 5. Android 16 動態島 / 即時動態通知、營業打烊提醒與背景保活

- **動態島與即時通知**：支援的系統自動呈現狀態列「**動態島**」膠囊（`N件待取`），其餘系統自動降級為靜音常駐通知；支援每日定時（預設 `17:30 ～ 22:00`，可跨午夜）或「有件常駐」，鎖定畫面常駐防一鍵誤清自動補發，全部取完自動消失。
- **分房營業時段與打烊提醒**：支援設定**全域與單一快遞房獨立營業時段**，搭配滾輪式**打烊前提前提醒**，下班前準時提示未取包裹。
- **輕量事件驅動與獨立權限頁**：平時不常駐輪詢，僅於收碼或到點時重新整理；「設定 → 權限」集中收攏簡訊/通知辨識（含 Android 15+ 解除受限設定引導）、精準定時、背景耗電、自啟動與隱藏最近任務，按需開關。

**各系統 / ROM 動態島相容性**

| 系統 / ROM | 動態島表現 | 說明 |
| :--- | :--- | :--- |
| **原生 / 類原生 Android 16+** | **支援上島** | 呼叫標準 `POST_PROMOTED_NOTIFICATIONS` 介面，顯示膠囊與鎖定畫面卡片 |
| **三星 One UI 8+** | **支援上島** | 標準 Live Updates 接入狀態列膠囊與鎖定畫面 Now Bar |
| **OPPO ColorOS 16+**<br>**一加 OxygenOS 16+**<br>**真我** | **支援上島** | 對應至流體雲 / 通知島（需於系統應用程式通知中允許即時更新） |
| **小米澎湃 OS 3+** | **支援動態島** | 升級至 Android 16 後原生支援 Live Updates 動態島提醒 |
| **其他系統** | **降級為常駐通知** | 自動降級為靜音置頂通知，定時提醒、背景更新與取完自動收合皆正常可用 |

### 6. 二級分類設定、三語介面、本機備份與規則分享

- **極簡一級設定與三語切換**：收攏為「外觀與版面」「快捷入口與組件」「辨識與規則」「通知」「權限」「資料與備份」「關於與更新」7 大入口（一級目錄移除多餘註釋文本，僅保留版本號），內建 **简体中文 / 繁體中文 / English** 應用程式內即時切換（涵蓋全量 63 款大師圖示畫廊、桌面小工具、二級位置膠囊與控制中心磁磚），支援一鍵開關**元旦跨年主題**、首頁商品備註顯示開關、桌面小工具新增引導與桌面長按捷徑（App Shortcuts）設定。
- **零權限本機完整 JSON 備份**：基於系統 SAF 檔案選擇器匯出或還原 `pickupcode-backup-YYYYMMDD.json`（不額外申請儲存權限），支援**覆蓋還原 / 合併還原**雙模式，包含快遞房規則、二級位置開關、備註預設與屏蔽詞，連同全部偏好設定及待取和歷史包裹一併保留，換機或跨版本升級前可一鍵留底。
- **極簡首裝與規則分享**：首次安裝只需輸入快遞房數量即可選擇「預設規則」或直達「自訂規則」，無強制授權彈窗打擾；支援自訂關鍵字與屏蔽誤辨識詞、誤合併規則拆分與可解釋模擬測試，設好規則後可匯出純文字口令或本機 QR Code 掃碼匯入。

<p align="center">
  <img src="docs/screenshots/zh-TW/settings-rules.png?v=4" alt="自訂辨識規則與離線截圖識碼" width="92%" />
</p>

### 7. 隱私脫敏代取長圖

- 勾選需要代取的取件碼一鍵產生清爽分組長圖（自動配對目前淺色/深色風格），預設勾選「**不分享商品備註**」保護隱私。

<p align="center">
  <img src="docs/screenshots/zh-TW/share-poster.png?v=4" alt="隱私脫敏代取分享長圖" width="92%" />
</p>

### 8. 長輩模式與歷史月度統計

- **長輩模式（無障礙高對比）**：開啟後全螢幕字級與狀態副標題同步放大，每筆取件碼右側常顯高對比深綠「**已取**」主按鈕，底部懸浮導覽列自動切至高不透明度霧白托底與清晰邊框，低視力與強光戶外皆清晰易讀。
- **歷史包裹與月度統計**：近全螢幕歷史彈窗永久儲存在本機，支援搜尋、依月份篩選、一鍵還原，並可在「資料與備份」中**掃描全部歷史簡訊**補全統計；切換至「**統計**」檢視可按月檢視取件熱力日曆與各快遞房佔比，全程 100% 本機計算。

<p align="center">
  <img src="docs/screenshots/zh-TW/elder-and-stats.png?v=4" alt="長輩模式與歷史包裹月度統計" width="92%" />
</p>

## 安裝與更新

### 版本選擇與安裝包命名區別

安裝包僅透過 `_lite` 後綴區分精簡版本，標準版不帶額外後綴：

| 版本 | 目前安裝包 | 體積 | 區別與特性說明 |
| :--- | :--- | :--- | :--- |
| **標準版（推薦）** | `pickupcode-v4.0.10.apk` | 約 35.5 MB | **內含離線 RapidOCR 截圖辨識**、控制中心截圖/相簿雙磁磚、63 款大師圖示與 18 路捷徑入口，支援櫃號/貨架二級位置顯示、長輩模式、營業打烊提醒、歷史月度統計、全端三語、元旦跨年主題、本機 JSON 備份（覆蓋/合併）及 Android 16 動態島/即時通知（適配 16 KB 記憶體頁） |
| **輕量版（`lite`）** | `pickupcode-v4.0.10_lite.apk` | 約 4.7 MB | **不含離線 OCR 截圖辨識引擎**，安裝包更小巧；其餘功能與標準版完全一致（簡訊/通知辨識、二級位置顯示、長輩模式、營業打烊提醒、歷史月度統計、全端三語、元旦跨年主題、本機 JSON 備份與動態島/即時通知） |

### 下載與追更管道

- **手動下載**：前往 [GitHub Releases](https://github.com/MashiroJKB/pickupcode/releases) 或 [藍奏雲網盤](https://mashirojk.lanzoub.com/b00ctlhpta)（提取碼 `43tf`）。應用程式內設定頁也提供雙管道直達入口。
- **Obtainium 自動追更**：已安裝 [Obtainium](https://github.com/ImranR98/Obtainium) 的使用者可點此 [**一鍵匯入本倉庫**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D)（預設追蹤標準版 `pickupcode-v*.apk`，如需僅追蹤輕量版，在匯入後的「APK 過濾正則」填入 `lite` 即可）。
- **系統需求**：Android 10（API 29）及以上。

> [!IMPORTANT]
> **從 v3.x 升級至 v4.x 請先備份**：自 `v4.0.0` 起已切換正式發佈簽章，v3.x 舊版無法直接覆蓋安裝 v4.x。請先下載覆蓋安裝過渡備份包（[標準版 v3.8.5](https://github.com/MashiroJKB/pickupcode/releases/download/v4.0.6/upgrade-backup-pickupcode-v3.8.5.apk) / [輕量版 v3.8.5](https://github.com/MashiroJKB/pickupcode/releases/download/v4.0.6/upgrade-backup-pickupcode-v3.8.5_lite.apk)），於「設定 → 資料與備份」匯出 JSON 後解除安裝舊版，再安裝新版匯入還原；v4.x 使用者直接覆蓋升級即可。

> [!TIP]
> **Android 15+ 側載授權提示**：首次授予簡訊或通知權限時，系統可能會提示「受限制的設定」。前往系統「應用程式資訊」右上角點擊「**允許受限制的設定**」即可，App 內建了分步引導。

## 常見問題

### 標準版和 `lite` 輕量版怎麼選？可以互相覆蓋安裝嗎？

- 日常只靠簡訊/App 通知收碼、在意安裝包體積，選 **約 4.7 MB `lite` 輕量版**即可。經常需要辨識物流截圖取件碼，選 **標準版**。
- 同大版本（`4.x.x` 系列）下兩版本均採用統一正式簽章與包名，**支援直接互相覆蓋安裝**，本機資料不會遺失。**因 `v4.0.0` 起已切換正式簽章，4.x.x 版本無法與 3.x.x 共存或直接覆蓋升級**：3.x 舊版使用者升級前請先在「設定 → 資料與備份」匯出 JSON 備份，解除安裝舊版並安裝 4.x 新版後一鍵匯入即可完整還原。

### 給了簡訊權限還是讀不到簡訊怎麼辦？

- **小米 / 澎湃 OS**：需額外前往系統「應用程式資訊 → 權限管理 → 其他權限 → 通知類簡訊」設為「始終允許」。
- **5G 訊息 / 服務訊息（網路簡訊）**：部分無發件人號碼的網路簡訊不走傳統簡訊庫，可在系統簡訊設定中關閉「5G 訊息 / 服務訊息」，或在 App「設定 → 權限」開啟「通知讀取權限」與「監聽系統簡訊通知」作為補盲。

### 有快遞簡訊沒辨識出來，或誤辨識驗證碼怎麼辦？

- 可先在「設定 → 辨識與規則」自訂關鍵字或新增屏蔽詞，並用內建「模擬測試」驗證。
- 若為常見驛站/快遞的新模板，歡迎去識別化後至 [Issues](https://github.com/MashiroJKB/pickupcode/issues) 提交範例，後續版本將內建適配。

### 鎖定畫面或背景收到新簡訊時，小工具/即時通知沒有自動更新？

- 部分客製系統預設會限制背景自啟與背景耗電。請於 App「設定 → 權限」依序開啟「**允許背景高耗電**」與「**允許自啟動**」，並在多工介面鎖定本應用。

## 開發與貢獻

### 技術棧

- **語言與 UI**：Kotlin · Jetpack Compose · Material 3
- **本機儲存**：Room · DataStore
- **離線辨識**：RapidOCR（PP-OCRv4）

### 本機建置

```bash
# 建置雙版本 Release 安裝包（未配置 keystore.properties 時自動回退 debug 簽章）
./gradlew :app:assembleFullRelease :app:assembleLiteRelease

# 執行雙版本單元測試
./gradlew :app:testFullDebugUnitTest :app:testLiteDebugUnitTest
```

更多架構細節見 [產品與技術規範（PRD.md）](PRD.md)。歡迎透過 [Issues](https://github.com/MashiroJKB/pickupcode/issues)、Pull Request 或作者的 [酷安主頁（Yotsubato）](https://www.coolapk.com/u/10380546)、加入 [QQ 群（PickupCode）](https://qm.qq.com/q/5JsbrEMlpu) 回饋建議。

## 致謝

- [RapidOCR](https://github.com/RapidAI/RapidOCR) / [RapidOCR4J](https://github.com/hzkitty/RapidOCR4J)（Apache-2.0）、[ONNX Runtime](https://github.com/microsoft/onnxruntime)（MIT）與 [OpenCV](https://github.com/opencv/opencv)（Apache-2.0）提供高品質離線文字辨識與本機影像處理能力
- [ZXing](https://github.com/zxing/zxing)（Apache-2.0）提供純本機離線 QR Code 產生與解析支援
- [Reorderable](https://github.com/Calvin-LL/Reorderable)（Apache-2.0）提供順暢的清單拖曳排序元件
- [compose-wheel-picker](https://github.com/zj565061763/compose-wheel-picker)（MIT）提供滾輪選擇器元件
- [Microsoft Fluent UI Emoji](https://github.com/microsoft/fluentui-emoji)（MIT）提供元旦跨年主題星芒與煙花扁平向量素材來源
- [miuix](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）為同視窗彈窗與下拉互動動效提供設計參考
- [取件快碼 · takegai-fastcode](https://github.com/ranhou2/takegai-fastcode)（MIT）為多平台 DeepLink 路由整理與部分互動思路提供啟發
- [Obtainium](https://github.com/ImranR98/Obtainium) 提供便利的開源應用自動更新支援
- [@beibianyang886](https://github.com/beibianyang886) 開發開源 iOS 版 [取件通 · PickupCodes](https://github.com/beibianyang886/pickup-codes)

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
- **第三方開源元件與衍生素材聲明**：本專案所引入之第三方開源程式庫及基於 [Microsoft Fluent UI Emoji](https://github.com/microsoft/fluentui-emoji)（MIT）衍生的向量圖示皆遵循各自原開源授權，完整版權與授權清單請見 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
- **圖示風格與智慧財產權聲明**：應用程式內 63 款桌面圖示皆為原創純 XML `VectorDrawable` 向量圖形，圍繞「快遞包裹 / 取件碼」主題獨立繪製，僅以各藝術流派與設計風格為靈感致敬，**與任何在世或已故藝術家、設計師及其所屬機構均無授權、合作或背書關係**，且不用於任何商業用途。如相關權利人認為某款圖示的名稱或視覺元素存在不妥之處，請透過 [Issues](https://github.com/MashiroJKB/pickupcode/issues) 聯繫，作者將在核實後第一時間修改或移除。
- 應用程式內涉及的第三方平台名稱及圖示版權歸各自權利人所有，僅用於本機快速跳轉識別。
