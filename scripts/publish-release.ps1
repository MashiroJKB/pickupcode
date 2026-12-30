<#
.SYNOPSIS
    PickupCode (取件码) v4.x 极速发版脚本（Windows PowerShell 5.1 兼容）
.DESCRIPTION
    1. 自动检测 Windows 系统代理，避免 git / gh 直连超时；
    2. 发版前置保护：核对当前分支为 main、工作区无未提交源码改动、远端无冲突标签与既有 Release，默认禁用强制覆写标签；
    3. 全量二进制校验：对最终 Full + Lite 两个 APK 逐一核验正式签名证书、包名、versionName/versionCode、渠道区分与合并清单零 INTERNET 权限；
    4. 支持 -SkipBuild 复用已通过测试的正式签名包（约 20 秒完成推送与发布），-ExportDir / PICKUPCODE_RELEASE_EXPORT_DIR 可选同步一份完整版到指定目录；
    5. 仅上传新版 Full + Lite 两个包（顶部说明直链指向 v3.8.5 过渡备份包），发布成功后自动清理根目录旧版安装包。
.EXAMPLE
    # 已完成本地构建和测试，仅推送并发布 GitHub Release（最快，~20 秒）
    .\scripts\publish-release.ps1 -SkipBuild -NotesFile release_notes.md

    # 全流程构建 + 单测 + 打包 + 推送 + 发布，并额外复制完整版到指定目录
    .\scripts\publish-release.ps1 -NotesFile release_notes.md -ExportDir "D:\Releases"

    # 演练检查（不推送、不发版、不删旧包）
    .\scripts\publish-release.ps1 -SkipBuild -DryRun
#>
[CmdletBinding()]
param(
    [string]$Version = "",
    [string]$NotesFile = "",
    [string]$ExportDir = "",
    [switch]$SkipBuild,
    [switch]$SkipTests,
    [switch]$SkipPush,
    [switch]$KeepOldPackages,
    [switch]$AllowDirty,
    [switch]$ForceTag,
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.IO.Compression.FileSystem
$RepoRoot = Split-Path -Parent $PSScriptRoot
Push-Location $RepoRoot

$ExpectedPackageName = "io.github.mashirojkb.pickupcode"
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

function Find-BuildTool([string]$FileName) {
    $sdkRoot = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { Join-Path $env:LOCALAPPDATA "Android\Sdk" }
    $btRoot = Join-Path $sdkRoot "build-tools"
    if (-not (Test-Path $btRoot)) { throw "找不到 Android SDK build-tools: $btRoot" }
    $latest = Get-ChildItem $btRoot -Directory | Sort-Object Name -Descending | Select-Object -First 1
    if (-not $latest) { throw "build-tools 目录为空: $btRoot" }
    $toolPath = Join-Path $latest.FullName $FileName
    if (-not (Test-Path $toolPath)) { throw "找不到 ${FileName}: $toolPath" }
    return $toolPath
}

function Invoke-NativeCapture([string]$FilePath, [string[]]$ArgumentList) {
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $out = & $FilePath @ArgumentList 2>&1
        $code = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $prevEap
    }
    return [PSCustomObject]@{
        ExitCode = $code
        Output   = @($out | ForEach-Object { $_.ToString() })
    }
}

function Invoke-NativeChecked([string]$FilePath, [string[]]$ArgumentList, [string]$ErrorMessage) {
    $res = Invoke-NativeCapture -FilePath $FilePath -ArgumentList $ArgumentList
    if ($res.Output) {
        $res.Output | ForEach-Object { Write-Host $_ }
    }
    if ($res.ExitCode -ne 0) {
        throw "$ErrorMessage (exit $($res.ExitCode))"
    }
}

function Select-BuiltReleaseApk([string]$FlavorDir, [string]$FlavorName) {
    if (-not (Test-Path $FlavorDir)) {
        throw "未找到 $FlavorName 构建输出目录: $FlavorDir"
    }
    $apks = @(Get-ChildItem -Path $FlavorDir -Filter "*.apk" -File | Where-Object { $_.Name -notlike "*-unsigned.apk" })
    if ($apks.Count -eq 0) {
        throw "未在 $FlavorDir 找到签名的 $FlavorName Release APK"
    }
    if ($apks.Count -gt 1) {
        $exact = @($apks | Where-Object { $_.Name -like "*$FlavorName*release*.apk" } | Sort-Object LastWriteTimeUtc -Descending)
        if ($exact.Count -eq 1) { return $exact[0] }
        $names = ($apks | ForEach-Object { $_.Name }) -join ", "
        throw "$FlavorDir 存在多个候选 APK，无法确定唯一发布产物: $names"
    }
    return $apks[0]
}

function Test-ApkHasNativeOcrEngine([string]$ApkPath) {
    $zip = [System.IO.Compression.ZipFile]::OpenRead($ApkPath)
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -match '(^lib/.+/(libRapidOcr|libonnxruntime|libncnn).+\.so$)|(^assets/.+\.(onnx|param|bin)$)') {
                return $true
            }
        }
        return $false
    } finally {
        $zip.Dispose()
    }
}

function Verify-ReleaseApk(
    [string]$ApkSignerPath,
    [string]$Aapt2Path,
    [string]$ApkPath,
    [string]$ExpectedVersionName,
    [string]$ExpectedVersionCode,
    [ValidateSet("full", "lite")]
    [string]$ExpectedEdition
) {
    if (-not (Test-Path $ApkPath)) { throw "安装包不存在: $ApkPath" }

    # 1. 证书签名校验
    $signRes = Invoke-NativeCapture -FilePath $ApkSignerPath -ArgumentList @("verify", "--print-certs", $ApkPath)
    if ($signRes.ExitCode -ne 0) {
        throw "APK 签名校验失败: $ApkPath`n$($signRes.Output -join "`n")"
    }
    $matchedCert = $signRes.Output | Where-Object { $_ -match $ExpectedReleaseCertSha256 }
    if (-not $matchedCert) {
        throw "APK 未使用正式发布签名证书 ($ExpectedReleaseCertSha256): $ApkPath"
    }

    # 2. 合并后最终 APK 权限红线校验（绝对零 INTERNET 权限）
    $permRes = Invoke-NativeCapture -FilePath $Aapt2Path -ArgumentList @("dump", "permissions", $ApkPath)
    if ($permRes.ExitCode -ne 0) {
        throw "aapt2 dump permissions 失败: $ApkPath`n$($permRes.Output -join "`n")"
    }
    $internetPerm = $permRes.Output | Where-Object { $_ -match "android\.permission\.INTERNET" }
    if ($internetPerm) {
        throw "红线拦截：最终 APK 清单检测到 android.permission.INTERNET ($ApkPath)`n$($internetPerm -join "`n")"
    }

    # 3. 最终 APK 包名、versionCode、versionName 严格一致性校验
    $badgingRes = Invoke-NativeCapture -FilePath $Aapt2Path -ArgumentList @("dump", "badging", $ApkPath)
    if ($badgingRes.ExitCode -ne 0) {
        throw "aapt2 dump badging 失败: $ApkPath`n$($badgingRes.Output -join "`n")"
    }
    $pkgLine = $badgingRes.Output | Where-Object { $_ -like "package:*" } | Select-Object -First 1
    if (-not $pkgLine) {
        throw "无法解析 APK package 信息: $ApkPath"
    }
    if ($pkgLine -notmatch "name='([^']+)'") { throw "无法解析 APK 包名: $pkgLine" }
    $actualPkg = $Matches[1]
    if ($actualPkg -ne $ExpectedPackageName) {
        throw "APK 包名不匹配：期望 $ExpectedPackageName，实际 $actualPkg ($ApkPath)"
    }
    if ($pkgLine -notmatch "versionCode='([^']+)'") { throw "无法解析 APK versionCode: $pkgLine" }
    $actualCode = $Matches[1]
    if ($ExpectedVersionCode -and $actualCode -ne $ExpectedVersionCode) {
        throw "APK versionCode 不匹配：期望 $ExpectedVersionCode，实际 $actualCode ($ApkPath)"
    }
    if ($pkgLine -notmatch "versionName='([^']+)'") { throw "无法解析 APK versionName: $pkgLine" }
    $actualName = $Matches[1]
    if ($actualName -ne $ExpectedVersionName) {
        throw "APK versionName 不匹配：期望 $ExpectedVersionName，实际 $actualName ($ApkPath)"
    }

    # 4. 渠道产物一致性校验（防止 Full 与 Lite 放反）
    $hasOcr = Test-ApkHasNativeOcrEngine -ApkPath $ApkPath
    if ($ExpectedEdition -eq "full" -and -not $hasOcr) {
        throw "Full 版 APK 未检测到离线 OCR 引擎资产/原生库，疑似打包或拷贝错渠道: $ApkPath"
    }
    if ($ExpectedEdition -eq "lite" -and $hasOcr) {
        throw "Lite 版 APK 意外包含离线 OCR 引擎资产/原生库，疑似打包或拷贝错渠道: $ApkPath"
    }
}

$TempDir = Join-Path $env:TEMP ("pickupcode-release-" + [Guid]::NewGuid().ToString("N"))

try {
    # 1. 解析 versionName 与 versionCode
    $gradleText = Get-Content (Join-Path $RepoRoot "app\build.gradle.kts") -Raw -Encoding UTF8
    if ([string]::IsNullOrWhiteSpace($Version)) {
        if ($gradleText -match 'versionName\s*=\s*"([^"]+)"') {
            $Version = $Matches[1]
        } else {
            throw "无法从 app/build.gradle.kts 解析 versionName，请传 -Version"
        }
    }
    $ExpectedVersionCode = ""
    if ($gradleText -match 'versionCode\s*=\s*(\d+)') {
        $ExpectedVersionCode = $Matches[1]
    }
    $Tag = "v$Version"
    Write-Host "==> 目标版本: $Tag (versionCode=$ExpectedVersionCode, DryRun=$DryRun, SkipBuild=$SkipBuild)" -ForegroundColor Cyan

    # 2. 自动检测系统代理并定位工具
    $ProxyUrl = Resolve-SystemProxy
    if ($ProxyUrl) {
        $env:HTTP_PROXY = $ProxyUrl
        $env:HTTPS_PROXY = $ProxyUrl
        Write-Host "==> 已启用系统代理: $ProxyUrl" -ForegroundColor DarkGray
    }
    $gitPrefix = @()
    if ($ProxyUrl) { $gitPrefix += @("-c", "http.proxy=$ProxyUrl") }

    $GhExe = Find-Executable "gh" @(
        "C:\Program Files\GitHub CLI\gh.exe",
        "C:\Program Files (x86)\GitHub CLI\gh.exe",
        "$env:LOCALAPPDATA\Programs\GitHub CLI\gh.exe"
    )
    $ApkSigner = Find-BuildTool "apksigner.bat"
    $Aapt2 = Find-BuildTool "aapt2.exe"

    # 3. 前置仓库、分支、远端标签与 Release 安全检查（绝不先覆盖旧标签再因 Release 冲突失败）
    $currentBranch = (Invoke-NativeCapture -FilePath "git" -ArgumentList @("rev-parse", "--abbrev-ref", "HEAD")).Output | Select-Object -First 1
    $headSha = (Invoke-NativeCapture -FilePath "git" -ArgumentList @("rev-parse", "HEAD")).Output | Select-Object -First 1
    if (-not $SkipPush -and $currentBranch -ne "main") {
        throw "发布前必须在 main 分支执行（当前分支: $currentBranch，HEAD=$headSha）"
    }

    if (-not $AllowDirty) {
        $trackedDirty = (Invoke-NativeCapture -FilePath "git" -ArgumentList @("status", "--porcelain", "--untracked-files=no")).Output | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }
        $untrackedCode = (Invoke-NativeCapture -FilePath "git" -ArgumentList @("status", "--porcelain", "--", "app", "scripts")).Output | Where-Object { $_ -like "??*" }
        if ($trackedDirty -or $untrackedCode) {
            $dirtySummary = @($trackedDirty + $untrackedCode) -join "`n"
            throw "工作区存在未提交改动，已中止发布（如需跳过请显式传入 -AllowDirty）:`n$dirtySummary"
        }
    }

    # 预检 GitHub CLI 认证与仓库连通性，避免网络/认证错误被误判为 Release 不存在
    $ghAuthRes = Invoke-NativeCapture -FilePath $GhExe -ArgumentList @("auth", "status")
    if ($ghAuthRes.ExitCode -ne 0) {
        throw "GitHub CLI 认证或网络不可用，已中止发布 (exit $($ghAuthRes.ExitCode)):`n$($ghAuthRes.Output -join "`n")"
    }

    # 严格检查远端是否已存在同名 Release：仅当明确返回 release not found 时才允许继续，
    # 其他错误（认证、网络、限流、权限）一律在动任何 Git 分支/标签前立即中止
    $existingRelease = Invoke-NativeCapture -FilePath $GhExe -ArgumentList @("release", "view", $Tag, "--json", "tagName")
    if ($existingRelease.ExitCode -eq 0) {
        throw "远端 GitHub Release $Tag 已存在！请升级版本号后重新发布，严禁覆盖既有 Release。"
    }
    $releaseErrText = ($existingRelease.Output -join "`n")
    if ($releaseErrText -notmatch "(?i)release\s+not\s+found") {
        throw "查询远端 Release $Tag 失败（非 release not found），已中止以防误移标签 (exit $($existingRelease.ExitCode)):`n$releaseErrText"
    }

    # 检查本地与远端标签是否指向其他提交
    $localTagRes = Invoke-NativeCapture -FilePath "git" -ArgumentList @("rev-parse", "-q", "--verify", "refs/tags/$Tag")
    $localTagSha = if ($localTagRes.ExitCode -eq 0) { ($localTagRes.Output | Select-Object -First 1).Trim() } else { "" }
    if ($localTagSha -and $localTagSha -ne $headSha -and -not $ForceTag) {
        throw "本地标签 $Tag 已指向不同提交 ($localTagSha != $headSha)，已中止（显式传入 -ForceTag 才允许覆写）"
    }

    $remoteTagRes = Invoke-NativeCapture -FilePath "git" -ArgumentList ($gitPrefix + @("ls-remote", "--tags", "origin", "refs/tags/$Tag"))
    if ($remoteTagRes.ExitCode -ne 0) {
        throw "查询远端标签失败 (exit $($remoteTagRes.ExitCode)): $($remoteTagRes.Output -join "`n")"
    }
    $remoteTagLine = $remoteTagRes.Output | Where-Object { $_ -match "^[0-9a-f]{40}\s+refs/tags/$([Regex]::Escape($Tag))$" } | Select-Object -First 1
    $remoteTagSha = if ($remoteTagLine) { ($remoteTagLine -split "\s+")[0] } else { "" }
    if ($SkipPush) {
        if (-not $remoteTagSha) {
            throw "-SkipPush 模式下要求远端已存在标签 $Tag 且指向当前 HEAD ($headSha)"
        }
        if ($remoteTagSha -ne $headSha) {
            throw "-SkipPush 模式下远端标签 $Tag 指向不同提交 ($remoteTagSha != $headSha)，已中止"
        }
    } elseif ($remoteTagSha -and $remoteTagSha -ne $headSha -and -not $ForceTag) {
        throw "远端标签 $Tag 已指向不同提交 ($remoteTagSha != $headSha)，已中止（显式传入 -ForceTag 才允许覆写）"
    }
    if ($remoteTagSha -eq $headSha) {
        Write-Host "==> 远端标签 $Tag 已指向当前提交 $headSha，将作为安全续传发布 Release" -ForegroundColor Yellow
    }

    # 4. 源码清单前置快速红线校验：零 INTERNET 权限
    $manifestPath = Join-Path $RepoRoot "app\src\main\AndroidManifest.xml"
    $manifestRaw = Get-Content $manifestPath -Raw -Encoding UTF8
    if ($manifestRaw -match "android\.permission\.INTERNET") {
        throw "红线拦截：源码 AndroidManifest.xml 检测到 android.permission.INTERNET！"
    }

    $rootFullApk = Join-Path $RepoRoot "取件码-$Tag.apk"
    $rootLiteApk = Join-Path $RepoRoot "取件码-${Tag}_lite.apk"
    $rootFullZip = Join-Path $RepoRoot "取件码-$Tag.zip"
    $rootLiteZip = Join-Path $RepoRoot "取件码-${Tag}_lite.zip"

    # 解析可选外部导出目录（不硬编码个人路径；优先 -ExportDir，其次环境变量 PICKUPCODE_RELEASE_EXPORT_DIR）
    $ResolvedExportDir = if (-not [string]::IsNullOrWhiteSpace($ExportDir)) {
        $ExportDir
    } elseif (-not [string]::IsNullOrWhiteSpace($env:PICKUPCODE_RELEASE_EXPORT_DIR)) {
        $env:PICKUPCODE_RELEASE_EXPORT_DIR
    } else {
        ""
    }

    # 5. 可选构建与单测
    if (-not $SkipBuild) {
        $tasks = @()
        if (-not $SkipTests) {
            $tasks += @("testFullDebugUnitTest", "testLiteDebugUnitTest")
        }
        $tasks += @("lintVitalFullRelease", "lintVitalLiteRelease", "assembleFullRelease", "assembleLiteRelease")
        Write-Host "==> 执行 Gradle: $($tasks -join ' ')" -ForegroundColor Cyan
        if (-not $DryRun) {
            Invoke-NativeChecked ".\gradlew.bat" ($tasks + @("-PrequireReleaseSigning=true", "--console=plain")) "Gradle 构建失败"

            $builtFull = Select-BuiltReleaseApk -FlavorDir (Join-Path $RepoRoot "app\build\outputs\apk\full\release") -FlavorName "full"
            $builtLite = Select-BuiltReleaseApk -FlavorDir (Join-Path $RepoRoot "app\build\outputs\apk\lite\release") -FlavorName "lite"

            Copy-Item $builtFull.FullName $rootFullApk -Force
            Copy-Item $builtLite.FullName $rootLiteApk -Force
            Compress-Archive -Path $rootFullApk -DestinationPath $rootFullZip -Force
            Compress-Archive -Path $rootLiteApk -DestinationPath $rootLiteZip -Force
        }
    } elseif (-not $DryRun) {
        if ((Test-Path $rootFullApk) -and ((-not (Test-Path $rootFullZip)) -or ((Get-Item $rootFullZip).LastWriteTimeUtc -lt (Get-Item $rootFullApk).LastWriteTimeUtc))) {
            Compress-Archive -Path $rootFullApk -DestinationPath $rootFullZip -Force
        }
        if ((Test-Path $rootLiteApk) -and ((-not (Test-Path $rootLiteZip)) -or ((Get-Item $rootLiteZip).LastWriteTimeUtc -lt (Get-Item $rootLiteApk).LastWriteTimeUtc))) {
            Compress-Archive -Path $rootLiteApk -DestinationPath $rootLiteZip -Force
        }
    }

    # 6. 最终发布包全量校验（证书、合并清单零 INTERNET 权限、版本号、渠道区分）
    Write-Host "==> 核验最终 Full & Lite 安装包（签名 / 合并权限 / 版本号 / 渠道）..." -ForegroundColor Cyan
    Verify-ReleaseApk -ApkSignerPath $ApkSigner -Aapt2Path $Aapt2 -ApkPath $rootFullApk -ExpectedVersionName $Version -ExpectedVersionCode $ExpectedVersionCode -ExpectedEdition "full"
    Verify-ReleaseApk -ApkSignerPath $ApkSigner -Aapt2Path $Aapt2 -ApkPath $rootLiteApk -ExpectedVersionName $Version -ExpectedVersionCode $ExpectedVersionCode -ExpectedEdition "lite"

    # 仅在双包全量二进制校验全部通过后，再将完整版 APK 复制到外部导出目录
    if ($ResolvedExportDir -and -not $DryRun -and (Test-Path $rootFullApk)) {
        if (-not (Test-Path $ResolvedExportDir)) {
            New-Item -ItemType Directory -Force -Path $ResolvedExportDir | Out-Null
        }
        Copy-Item $rootFullApk (Join-Path $ResolvedExportDir "取件码-$Tag.apk") -Force
        Write-Host "==> 已同步完整版 APK 到导出目录: $ResolvedExportDir" -ForegroundColor DarkGray
    }

    $fullSize = (Get-Item $rootFullApk).Length
    $liteSize = (Get-Item $rootLiteApk).Length
    $fullSha = (Get-FileHash $rootFullApk -Algorithm SHA256).Hash.ToLower()
    $liteSha = (Get-FileHash $rootLiteApk -Algorithm SHA256).Hash.ToLower()
    Write-Host "    Full: $fullSize bytes ($fullSha)"
    Write-Host "    Lite: $liteSize bytes ($liteSha)"

    # 7. 准备临时上传目录与 Release Notes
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

    # 8. 推送 main 与 Tag（默认不强推，仅显式 -ForceTag 才覆写）
    if (-not $SkipPush) {
        Write-Host "==> 推送 main 与标签 $Tag (HEAD=$headSha)..." -ForegroundColor Cyan
        if (-not $DryRun) {
            if ($localTagSha -ne $headSha) {
                $tagArgs = if ($ForceTag) { @("tag", "-f", $Tag, $headSha) } else { @("tag", $Tag, $headSha) }
                Invoke-NativeChecked "git" $tagArgs "git tag 失败"
            }
            Invoke-NativeChecked "git" ($gitPrefix + @("push", "origin", "main")) "git push origin main 失败"
            if ($remoteTagSha -ne $headSha) {
                $pushTagArgs = if ($ForceTag) { @("push", "-f", "origin", "refs/tags/$Tag") } else { @("push", "origin", "refs/tags/$Tag") }
                Invoke-NativeChecked "git" ($gitPrefix + $pushTagArgs) "git push tag $Tag 失败"
            }
        }
    }

    # 9. 发布 GitHub Release（强制 --verify-tag，仅上传新版 2 个包）
    Write-Host "==> 发布 GitHub Release $Tag (仅 2 个新版包，--verify-tag)..." -ForegroundColor Cyan
    if (-not $DryRun) {
        Invoke-NativeChecked $GhExe @("release", "create", $Tag, "--verify-tag", "--title", $Tag, "--notes-file", $effectiveNotesFile, "--latest", $uploadFull, $uploadLite) "gh release create 失败"

        $viewRes = Invoke-NativeCapture -FilePath $GhExe -ArgumentList @("release", "view", $Tag, "--json", "tagName,url,assets")
        if ($viewRes.ExitCode -ne 0) { throw "gh release view 校验失败 (exit $($viewRes.ExitCode))" }
        $view = ($viewRes.Output -join "`n") | ConvertFrom-Json
        Write-Host "==> 发布成功: $($view.url)" -ForegroundColor Green
        foreach ($a in $view.assets) {
            Write-Host "    $($a.name) | $($a.size) bytes | $($a.state) | $($a.digest)"
        }
    } else {
        Write-Host "[DryRun] 全部前置校验与 APK 二进制检查已通过；跳过 git push 与 gh release create；将上传:" -ForegroundColor Yellow
        Write-Host "    - pickupcode-$Tag.apk ($fullSize bytes)"
        Write-Host "    - pickupcode-${Tag}_lite.apk ($liteSize bytes)"
    }

    # 10. 自动清理根目录旧版安装包（仅保留当前 $Tag 的 4 件套）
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
