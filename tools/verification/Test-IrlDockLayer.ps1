param(
    [Parameter(Mandatory)][string]$Apk,
    [Parameter(Mandatory)][ValidatePattern('^[a-z0-9-]+$')][string]$Label,
    [int]$Runs = 3,
    [switch]$Record
)

$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Profiling AVD unavailable.' }
& $adb -s $serial install -r $Apk
if ($LASTEXITCODE) { throw 'APK install failed.' }
& $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
Start-Sleep -Seconds 4

function Read-DockUi {
    $path = '/sdcard/irl-dock-layer.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'Could not inspect the dock.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

$skip = (Read-DockUi).SelectSingleNode('//node[@text="Skip tutorial"]')
if ($skip -and $skip.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
    $x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    & $adb -s $serial shell "input tap $x $y; sleep 1"
}
if (-not (Read-DockUi).SelectSingleNode('//node[@text="Ranked"]')) { throw 'The dock is missing.' }

for ($index = 1; $index -le $Runs; $index++) {
    & (Join-Path $PSScriptRoot 'Measure-IrlDock.ps1') -Label "$Label-$index"
    $log = Join-Path $evidence "gfx-profile-$Label-$index.log"
    $log
    foreach ($marker in @('^Total frames rendered:', '^Janky frames:', '^95th percentile:')) {
        (Select-String -LiteralPath $log -Pattern $marker | Select-Object -First 1).Line
    }
}

if ($Record) {
    $movie = Join-Path $evidence "$Label.webm"
    & $adb -s $serial emu screenrecord start --fps 24 --bit-rate 1800000 --time-limit 18 $movie
    Start-Sleep -Milliseconds 700
    & $adb -s $serial shell 'input tap 280 1495; sleep .22; input tap 595 1495; sleep .22; input tap 440 1495; sleep .7; screencap -p /data/local/tmp/irl-dock-layer-ranked.png; input swipe 350 1250 350 1010 480; sleep .6; screencap -p /data/local/tmp/irl-dock-layer-scroll.png'
    & $adb -s $serial emu screenrecord stop
    $ranked = Read-DockUi
    if (-not $ranked.SelectSingleNode('//node[@text="Your rank"]')) { throw 'Rapid switching did not finish on Ranked.' }
    foreach ($shot in @('ranked','scroll')) {
        & $adb -s $serial pull "/data/local/tmp/irl-dock-layer-$shot.png" (Join-Path $evidence "$Label-$shot.png")
        if ($LASTEXITCODE) { throw "Cannot retrieve dock screenshot $shot." }
    }
    'PASS rapid tab switching reaches Ranked and the glass can be inspected before and after scrolling'
}
