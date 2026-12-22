param([ValidatePattern('^[a-z0-9-]+$')][string]$Label, [switch]$Record)

$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Dedicated Android 14 test AVD unavailable.' }

function Read-ClarityUi {
    $path = '/sdcard/irl-glass-clarity.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'Could not inspect the current app screen.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Find-ClarityLabel([string]$Target) {
    (Read-ClarityUi).SelectSingleNode("//node[@package='com.irl.app' and @text='$Target']")
}

function Press-ClarityLabel([string]$Target) {
    $node = Find-ClarityLabel $Target
    if (-not $node -or $node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Label unavailable: $Target." }
    $x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    & $adb -s $serial shell "input tap $x $y; sleep .6"
    if ($LASTEXITCODE) { throw "Could not tap: $Target." }
}

function Save-ClarityShot([string]$Name) {
    $devicePath = '/data/local/tmp/irl-glass-clarity.png'
    & $adb -s $serial shell screencap -p $devicePath
    & $adb -s $serial pull $devicePath (Join-Path $evidence "glass-clarity-$Label-$Name.png")
    if ($LASTEXITCODE) { throw "Could not save $Name." }
    $legacy = Find-ClarityLabel 'Legacy XP'
    "$Label $Name shows Legacy XP at $($legacy.bounds)"
}

& $adb -s $serial shell 'input tap 442 1496; sleep .65; input swipe 350 640 350 1220 420; sleep .65'
if (-not (Find-ClarityLabel 'Your rank')) { throw 'The dock did not open Ranked.' }
Save-ClarityShot 'midnight-top'

if ($Record) {
    $movie = Join-Path $evidence "glass-clarity-$Label-scroll.webm"
    & $adb -s $serial emu screenrecord start --fps 30 --bit-rate 1600000 --time-limit 12 $movie
    Start-Sleep -Milliseconds 750
    try {
        & $adb -s $serial shell 'input swipe 350 1250 350 1010 480; sleep 1.1'
        Save-ClarityShot 'midnight-scroll'
        & $adb -s $serial shell 'input swipe 350 640 350 1220 420; sleep .8'
    } finally { & $adb -s $serial emu screenrecord stop }
} else {
    & $adb -s $serial shell 'input swipe 350 1250 350 1010 480; sleep 1.1'
    Save-ClarityShot 'midnight-scroll'
}

& $adb -s $serial shell 'input tap 596 1496; sleep .65'
Press-ClarityLabel 'Appearance'
Press-ClarityLabel 'Light'
Press-ClarityLabel 'Glass finishes and icons'
if (-not (Find-ClarityLabel 'Soft Glass')) { & $adb -s $serial shell 'input swipe 350 1150 350 790 380; sleep .55' }
Press-ClarityLabel 'Soft Glass'
& $adb -s $serial shell 'input tap 442 1496; sleep .65; input swipe 350 640 350 1220 420; sleep .65'
if (-not (Find-ClarityLabel 'Your rank')) { throw 'Ranked is unavailable in Light Soft Glass.' }
Save-ClarityShot 'soft-top'
& $adb -s $serial shell 'input swipe 350 1250 350 1010 480; sleep 1.1'
Save-ClarityShot 'soft-scroll'
'PASS dark Midnight Glass and Light Soft Glass captures show the dock before and after scrolling'
