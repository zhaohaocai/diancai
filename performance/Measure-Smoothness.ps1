[CmdletBinding()]
param(
    [ValidateSet("debug", "benchmark")]
    [string]$Variant = "benchmark",
    [string]$Serial,
    [ValidateRange(1, 20)]
    [int]$Runs = 3,
    [switch]$Install,
    [string]$AdbPath = "E:\SDK\platform-tools\adb.exe"
)

$ErrorActionPreference = "Stop"
$package = "com.example.diyi2"
$projectRoot = Split-Path -Parent $PSScriptRoot

if (-not (Test-Path -LiteralPath $AdbPath)) {
    throw "找不到 adb：$AdbPath。可用 -AdbPath 指定实际路径。"
}

$deviceLines = @(& $AdbPath devices | Select-Object -Skip 1 | Where-Object { $_ -match '\sdevice$' })
if ($Serial) {
    if ($deviceLines -notmatch "^\s*$([regex]::Escape($Serial))\s+device$") {
        throw "设备 $Serial 不在线。先检查 adb devices。"
    }
} else {
    if ($deviceLines.Count -ne 1) {
        throw "当前有 $($deviceLines.Count) 台在线设备，请用 -Serial 指定一台。"
    }
    $Serial = ($deviceLines[0] -split '\s+')[0]
}
$adbArgs = @("-s", $Serial)

function Invoke-Adb {
    param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Arguments)
    $output = & $AdbPath @adbArgs @Arguments 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "adb $($Arguments -join ' ') 失败：`n$($output -join "`n")"
    }
    return $output
}

function Get-IntMetric {
    param([string]$Text, [string]$Pattern, [string]$Name)
    $match = [regex]::Match($Text, $Pattern)
    if (-not $match.Success) { throw "帧统计中找不到 $Name。" }
    return [int]$match.Groups[1].Value
}

if ($Install) {
    $apk = Join-Path $projectRoot "app\build\outputs\apk\$Variant\app-$Variant.apk"
    if (-not (Test-Path -LiteralPath $apk)) {
        throw "找不到 $Variant APK：$apk。先构建对应变体。"
    }
    & $AdbPath @adbArgs install -r $apk
    if ($LASTEXITCODE -ne 0) { throw "APK 安装失败。" }
}

Invoke-Adb logcat -c | Out-Null
$results = @()

for ($run = 1; $run -le $Runs; $run++) {
    Invoke-Adb shell am force-stop $package | Out-Null
    Start-Sleep -Milliseconds 700

    $startText = (Invoke-Adb -Arguments @("shell", "am", "start", "-W", "-n", "$package/.MainActivity")) -join "`n"
    if ($startText -notmatch 'Status:\s*ok') { throw "第 $run 次启动失败：`n$startText" }
    $launchState = [regex]::Match($startText, 'LaunchState:\s*(\w+)').Groups[1].Value
    $totalMs = Get-IntMetric $startText 'TotalTime:\s*(\d+)' "TotalTime"

    Invoke-Adb shell dumpsys gfxinfo $package reset | Out-Null

    # 冷启动后立即进行 5 次向上、5 次向下的快速滑动；所有变体动作一致。
    1..5 | ForEach-Object {
        Invoke-Adb shell input swipe 640 2200 640 600 180 | Out-Null
        Start-Sleep -Milliseconds 70
    }
    1..5 | ForEach-Object {
        Invoke-Adb shell input swipe 640 700 640 2150 180 | Out-Null
        Start-Sleep -Milliseconds 70
    }
    Start-Sleep -Milliseconds 800

    $stats = (Invoke-Adb shell dumpsys gfxinfo $package) -join "`n"
    $jankyMatch = [regex]::Match($stats, 'Janky frames:\s*(\d+)\s*\(([\d.]+)%\)')
    if (-not $jankyMatch.Success) { throw "第 $run 次没有读到 Janky frames。" }

    $results += [pscustomobject]@{
        Variant          = $Variant
        Run              = $run
        Launch           = $launchState
        StartMs          = $totalMs
        Frames           = Get-IntMetric $stats 'Total frames rendered:\s*(\d+)' "总帧数"
        Janky            = [int]$jankyMatch.Groups[1].Value
        JankyPercent     = [double]$jankyMatch.Groups[2].Value
        P50Ms            = Get-IntMetric $stats '(?m)^50th percentile:\s*(\d+)ms' "P50"
        P95Ms            = Get-IntMetric $stats '(?m)^95th percentile:\s*(\d+)ms' "P95"
        P99Ms            = Get-IntMetric $stats '(?m)^99th percentile:\s*(\d+)ms' "P99"
        SlowUi           = Get-IntMetric $stats 'Number Slow UI thread:\s*(\d+)' "慢 UI 线程"
        SlowBitmapUpload = Get-IntMetric $stats 'Number Slow bitmap uploads:\s*(\d+)' "慢图片上传"
    }
}

$appProcessId = ((Invoke-Adb shell pidof $package) -join "").Trim()
if (-not $appProcessId) { throw "测试结束后应用进程不存在，可能发生了闪退。" }
$crashLog = (Invoke-Adb -Arguments @("logcat", "-b", "crash", "-d")) -join "`n"
if ($crashLog -match "Process:\s*$([regex]::Escape($package))") {
    throw "测试期间检测到应用崩溃：`n$crashLog"
}

$sortedStarts = @($results.StartMs | Sort-Object)
$middle = [int][math]::Floor($sortedStarts.Count / 2)
$medianStart = if ($sortedStarts.Count % 2 -eq 1) {
    [double]$sortedStarts[$middle]
} else {
    ($sortedStarts[$middle - 1] + $sortedStarts[$middle]) / 2.0
}
$totalFrames = ($results | Measure-Object Frames -Sum).Sum
$totalJanky = ($results | Measure-Object Janky -Sum).Sum
$weightedJanky = if ($totalFrames -gt 0) { [math]::Round(100.0 * $totalJanky / $totalFrames, 2) } else { 0 }

Write-Output "设备：$Serial；变体：$Variant；每轮固定 10 次快速滑动。"
$results | Format-Table -AutoSize
Write-Output "启动中位数：$medianStart ms；总帧数：$totalFrames；加权卡顿率：$weightedJanky%。"
Write-Output "测试结束进程仍存活，crash buffer 中没有本应用崩溃。"
