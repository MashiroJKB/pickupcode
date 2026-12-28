<#
.SYNOPSIS
    PickupCode (取件码) v4.x 极速发版脚本（Windows PowerShell 5.1 兼容）
.DESCRIPTION
    1. 自动检测 Windows 系统代理，避免 git / gh 直连超时；
    2. 支持 -SkipBuild 复用已通过测试的正式签名包（约 20 秒完成推送与发布）；
    3. 强制校验零 INTERNET 权限与正式签名 SHA-256；
    4. 仅上传新版 Full + Lite 两个包（顶部说明直链指向 v3.8.5 过渡备份包，不再重复下载/上传旧包）；
    5. 发布成功后自动清理项目根目录旧版本安装包，仅保留最新版 4 件套。
.EXAMPLE
    # 已完成本地构建和测试，仅推送并发布 GitHub Release（最快，~20 秒）
    .\scripts\publish-release.ps1 -SkipBuild -NotesFile release_notes.md

    # 全流程构建 + 单测 + 打包 + 推送 + 发布
    .\scripts\publish-release.ps1 -NotesFile release_notes.md

    # 演练检查（不推送、不发版、不删旧包）
    .\scripts\publish-release.ps1 -SkipBuild -DryRun
#>
[CmdletBinding()]
param(
    [string]$Version = "",
    [string]$NotesFile = "",
    [switch]$SkipBuild,
    [switch]$SkipTests,
    [switch]$SkipPush,
    [switch]$KeepOldPackages,
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
Push-Location $RepoRoot

$ExpectedReleaseCertSha256 = "e1c2ee02a62e9cd3763bd08c7353496c8b8ce7035bff51f7b4852b0265b6b913"
$LegacyBridgeFullUrl = "https://github.com/MashiroJKB/pickupcode/releases/download/v4.0.6/upgrade-backup-pickupcode-v3.8.5.apk"
$LegacyBridgeLiteUrl = "https://github.com/MashiroJKB/pickupcode/releases/download/v4.0.6/upgrade-backup-pickupcode-v3.8.5_lite.apk"

function Resolve-SystemProxy {
    if ($env:HTTPS_PROXY) { return $env:HTTPS_PROXY }
    if ($env:HTTP_PROXY) { return $env:HTTP_PROXY }
    try {
        $reg = Get-ItemProperty "HKCU:\Software\Microsoft\Windows\CurrentVersion\Internet Settings" -ErrorAction SilentlyContinue
        if ($reg -and $reg.ProxyEnable -eq 1 -and -not [string]::IsNullOrWhiteSpace($reg.ProxyServer)) {
            $server = $reg.ProxyServer.Trim()
            if ($server -match "https=([^;]+)") { $server = $Matches[1] }
            elseif ($server -match "http=([^;]+)") { $server = $Matches[1] }
            if ($server -notmatch "^https?://") { $server = "http://$server" }
            return $server
        }
    } catch {}
    return ""
}

function Find-Executable([string]$CommandName, [string[]]$Fallbacks) {
    $found = Get-Command $CommandName -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -First 1
    if ($found) { return $found }
    foreach ($c in $Fallbacks) {
        if ($c -and (Test-Path $c)) { return $c }
    }
    throw "找不到可执行文件: $CommandName"
}

function Find-ApkSigner {
    $btRoot = Join-Path $env:LOCALAPPDATA "Android\Sdk\build-tools"
    if (-not (Test-Path $btRoot)) { throw "找不到 Android SDK build-tools: $btRoot" }
    $latest = Get-ChildItem $btRoot -Directory | Sort-Object Name -Descending | Select-Object -First 1
    if (-not $latest) { throw "build-tools 目录为空: $btRoot" }
    $signer = Join-Path $latest.FullName "apksigner.bat"
    if (-not (Test-Path $signer)) { throw "找不到 apksigner.bat: $signer" }
    return $signer
}

function Verify-ReleaseApk([string]$ApkSignerPath, [string]$ApkPath) {
    if (-not (Test-Path $ApkPath)) { throw "安装包不存在: $ApkPath" }
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $output = & $ApkSignerPath verify --print-certs $ApkPath 2>&1
        $exitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $prevEap
    }
    if ($exitCode -ne 0) {
        throw "APK 签名校验失败: $ApkPath`n$($output -join "`n")"
    }
    $matched = $output | Where-Object { $_ -match $ExpectedReleaseCertSha256 }
    if (-not $matched) {
        throw "APK 未使用正式发布签名证书 ($ExpectedReleaseCertSha256): $ApkPath"
    }
}

function Invoke-NativeChecked([string]$FilePath, [string[]]$ArgumentList, [string]$ErrorMessage) {
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        & $FilePath @ArgumentList
        $exitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $prevEap
    }
    if ($exitCode -ne 0) {
        throw "$ErrorMessage (exit $exitCode)"
    }
}

$TempDir = Join-Path $env:TEMP ("pickupcode-release-" + [Guid]::NewGuid().ToString("N"))

try {
    # 1. 解析版本号
    if ([string]::IsNullOrWhiteSpace($Version)) {
        $gradleText = Get-Content (Join-Path $RepoRoot "app\build.gradle.kts") -Raw -Encoding UTF8
        if ($gradleText -match 'versionName\s*=\s*"([^"]+)"') {
            $Version = $Matches[1]
        } else {
            throw "无法从 app/build.gradle.kts 解析 versionName，请传 -Version"
        }
    }
    $Tag = "v$Version"
    Write-Host "==> 目标版本: $Tag (DryRun=$DryRun, SkipBuild=$SkipBuild)" -ForegroundColor Cyan

    # 2. 自动检测系统代理并定位工具
    $ProxyUrl = Resolve-SystemProxy
    if ($ProxyUrl) {
        $env:HTTP_PROXY = $ProxyUrl
        $env:HTTPS_PROXY = $ProxyUrl
        Write-Host "==> 已启用系统代理: $ProxyUrl" -ForegroundColor DarkGray
    }
    $GhExe = Find-Executable "gh" @(
        "C:\Program Files\GitHub CLI\gh.exe",
        "C:\Program Files (x86)\GitHub CLI\gh.exe",
        "$env:LOCALAPPDATA\Programs\GitHub CLI\gh.exe"
    )
    $ApkSigner = Find-ApkSigner

    # 3. 红线校验：零 INTERNET 权限
    $manifestPath = Join-Path $RepoRoot "app\src\main\AndroidManifest.xml"
    $manifestRaw = Get-Content $manifestPath -Raw -Encoding UTF8
    if ($manifestRaw -match "android\.permission\.INTERNET") {
        throw "红线拦截：AndroidManifest.xml 检测到 android.permission.INTERNET！"
    }

    $rootFullApk = Join-Path $RepoRoot "取件码-$Tag.apk"
    $rootLiteApk = Join-Path $RepoRoot "取件码-${Tag}_lite.apk"
    $rootFullZip = Join-Path $RepoRoot "取件码-$Tag.zip"
    $rootLiteZip = Join-Path $RepoRoot "取件码-${Tag}_lite.zip"

    # 4. 可选构建与单测
    if (-not $SkipBuild) {
        $tasks = @()
        if (-not $SkipTests) {
            $tasks += @("testFullDebugUnitTest", "testLiteDebugUnitTest")
        }
        $tasks += @("lintVitalFullRelease", "lintVitalLiteRelease", "assembleFullRelease", "assembleLiteRelease")
        Write-Host "==> 执行 Gradle: $($tasks -join ' ')" -ForegroundColor Cyan
        if (-not $DryRun) {
            Invoke-NativeChecked ".\gradlew.bat" ($tasks + @("-PrequireReleaseSigning=true", "--console=plain")) "Gradle 构建失败"

            $builtFull = Get-ChildItem (Join-Path $RepoRoot "app\build\outputs\apk\full\release") -Filter "*.apk" | Select-Object -First 1
            $builtLite = Get-ChildItem (Join-Path $RepoRoot "app\build\outputs\apk\lite\release") -Filter "*.apk" | Select-Object -First 1
            if (-not $builtFull -or -not $builtLite) { throw "未找到构建产出的 Full 或 Lite Release APK" }

            Copy-Item $builtFull.FullName $rootFullApk -Force
            Copy-Item $builtLite.FullName $rootLiteApk -Force
            if (Test-Path "D:\Flies") {
                Copy-Item $builtFull.FullName (Join-Path "D:\Flies" "取件码-$Tag.apk") -Force
            }
            Compress-Archive -Path $rootFullApk -DestinationPath $rootFullZip -Force
            Compress-Archive -Path $rootLiteApk -DestinationPath $rootLiteZip -Force
        }
    }

    # 5. 正式签名验签（只验新版 2 个包）
    Write-Host "==> 核验正式签名证书..." -ForegroundColor Cyan
    Verify-ReleaseApk -ApkSignerPath $ApkSigner -ApkPath $rootFullApk
    Verify-ReleaseApk -ApkSignerPath $ApkSigner -ApkPath $rootLiteApk

    $fullSize = (Get-Item $rootFullApk).Length
    $liteSize = (Get-Item $rootLiteApk).Length
    $fullSha = (Get-FileHash $rootFullApk -Algorithm SHA256).Hash.ToLower()
    $liteSha = (Get-FileHash $rootLiteApk -Algorithm SHA256).Hash.ToLower()
    Write-Host "    Full: $fullSize bytes ($fullSha)"
    Write-Host "    Lite: $liteSize bytes ($liteSha)"

    # 6. 准备临时上传目录与 Release Notes
    New-Item -ItemType Directory -Force -Path $TempDir | Out-Null
    $uploadFull = Join-Path $TempDir "pickupcode-$Tag.apk"
    $uploadLite = Join-Path $TempDir "pickupcode-${Tag}_lite.apk"
    Copy-Item $rootFullApk $uploadFull -Force
    Copy-Item $rootLiteApk $uploadLite -Force

    $effectiveNotesFile = $NotesFile
    if ([string]::IsNullOrWhiteSpace($effectiveNotesFile) -or -not (Test-Path $effectiveNotesFile)) {
        $effectiveNotesFile = Join-Path $TempDir "release_notes_$Tag.md"
        $defaultNotes = @"
> [!IMPORTANT]
> **从 v3.x 升级前请先备份数据**
>
> 自 ``v4.0.0`` 起已切换为正式发布签名，**v3.x 旧版无法直接覆盖安装 $Tag**。
> - **v3.x 用户**：请先下载并覆盖安装过渡备份包（[完整版 v3.8.5]($LegacyBridgeFullUrl) / [轻量版 v3.8.5]($LegacyBridgeLiteUrl)），在「设置 → 数据与备份」中导出 JSON 备份；卸载旧版后安装 ``$Tag``，再导入备份恢复数据。
> - **v4.x 用户**：可直接覆盖升级。
>
> **Important: Backup Required Before Upgrading from v3.x**
>
> Since ``v4.0.0``, PickupCode uses an official release signing key, so **v3.x cannot upgrade directly to $Tag**.
> - **Upgrading from v3.x**: Install the legacy bridge build ([Full v3.8.5]($LegacyBridgeFullUrl) / [Lite v3.8.5]($LegacyBridgeLiteUrl)), export a JSON backup in **Settings → Data & Backup**, uninstall the old app, install ``$Tag``, and restore.
> - **Upgrading from v4.x**: Direct in-place update is supported.

---

### 安装包说明 / Editions

| 文件名 / File | 说明 / Description |
| :--- | :--- |
| ``pickupcode-$Tag.apk`` | **完整版 / Full** (arm64-v8a)，内置离线 RapidOCR 截图/相册识码引擎 |
| ``pickupcode-${Tag}_lite.apk`` | **轻量版 / Lite** (arm64-v8a)，不含离线 OCR，安装包更小 |
"@
        [System.IO.File]::WriteAllText($effectiveNotesFile, $defaultNotes, (New-Object System.Text.UTF8Encoding($false)))
    }

    # 7. 推送 main 与 Tag（使用系统代理）
    if (-not $SkipPush) {
        Write-Host "==> 推送 main 与标签 $Tag..." -ForegroundColor Cyan
        if (-not $DryRun) {
            Invoke-NativeChecked "git" @("tag", "-f", $Tag) "git tag 失败"
            $gitPrefix = @()
            if ($ProxyUrl) { $gitPrefix += @("-c", "http.proxy=$ProxyUrl") }
            Invoke-NativeChecked "git" ($gitPrefix + @("push", "origin", "main")) "git push origin main 失败"
            Invoke-NativeChecked "git" ($gitPrefix + @("push", "-f", "origin", $Tag)) "git push tag $Tag 失败"
        }
    }

    # 8. 发布 GitHub Release（仅上传新版 2 个包）
    Write-Host "==> 发布 GitHub Release $Tag (仅 2 个新版包)..." -ForegroundColor Cyan
    if (-not $DryRun) {
        Invoke-NativeChecked $GhExe @("release", "create", $Tag, "--title", $Tag, "--notes-file", $effectiveNotesFile, "--latest", $uploadFull, $uploadLite) "gh release create 失败"

        $prevEap = $ErrorActionPreference
        $ErrorActionPreference = "Continue"
        try {
            $viewJson = & $GhExe release view $Tag --json tagName,url,assets
            $viewCode = $LASTEXITCODE
        } finally {
            $ErrorActionPreference = $prevEap
        }
        if ($viewCode -ne 0) { throw "gh release view 校验失败 (exit $viewCode)" }
        $view = $viewJson | ConvertFrom-Json
        Write-Host "==> 发布成功: $($view.url)" -ForegroundColor Green
        foreach ($a in $view.assets) {
            Write-Host "    $($a.name) | $($a.size) bytes | $($a.state) | $($a.digest)"
        }
    } else {
        Write-Host "[DryRun] 跳过 git push 与 gh release create；将上传:" -ForegroundColor Yellow
        Write-Host "    - pickupcode-$Tag.apk ($fullSize bytes)"
        Write-Host "    - pickupcode-${Tag}_lite.apk ($liteSize bytes)"
    }

    # 9. 自动清理根目录旧版安装包（仅保留当前 $Tag 的 4 件套）
    if (-not $KeepOldPackages) {
        $keepNames = @(
            "取件码-$Tag.apk",
            "取件码-${Tag}_lite.apk",
            "取件码-$Tag.zip",
            "取件码-${Tag}_lite.zip"
        )
        $oldFiles = Get-ChildItem -Path $RepoRoot -File | Where-Object {
            ($_.Name -like "取件码-v*.apk" -or $_.Name -like "取件码-v*.zip") -and ($keepNames -notcontains $_.Name)
        }
        if ($oldFiles) {
            foreach ($of in $oldFiles) {
                if ($DryRun) {
                    Write-Host "[DryRun] 将清理旧包: $($of.Name)" -ForegroundColor Yellow
                } else {
                    Remove-Item -Force $of.FullName
                    Write-Host "==> 已清理旧包: $($of.Name)" -ForegroundColor DarkGray
                }
            }
        }
    }
}
finally {
    if (Test-Path $TempDir) {
        Remove-Item -Recurse -Force -ErrorAction SilentlyContinue $TempDir
    }
    Pop-Location
}
