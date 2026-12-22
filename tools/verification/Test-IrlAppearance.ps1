$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Dedicated test AVD unavailable.' }

function Read-IrlAppearanceUi {
    $path = '/sdcard/irl-appearance-ui.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'UI hierarchy capture failed.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Find-IrlAppearanceText([string]$Text) {
    (Read-IrlAppearanceUi).SelectSingleNode("//node[@text='$Text' or @content-desc='$Text']")
}

function Press-IrlAppearanceText([string]$Text) {
    $node = Find-IrlAppearanceText $Text
    if (-not $node -or $node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Control unavailable: $Text" }
    $x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    & $adb -s $serial shell "input tap $x $y; sleep .45"
}

function Save-IrlAppearance([string]$Label) {
    $path = "/data/local/tmp/irl-$Label.png"
    & $adb -s $serial shell screencap -p $path
    & $adb -s $serial pull $path (Join-Path $evidence "appearance-$Label.png")
    if ($LASTEXITCODE) { throw "Screenshot capture failed: $Label" }
}

& $adb -s $serial shell 'input tap 440 1495; sleep .6'
Press-IrlAppearanceText 'Preview share card'
if (-not (Find-IrlAppearanceText 'Share image')) { throw 'Rank share dialog unavailable.' }
Save-IrlAppearance 'rank-card'
& $adb -s $serial shell 'input keyevent 4; sleep .4; input tap 595 1495; sleep .45'
'PASS local rank share preview opens and closes'

Press-IrlAppearanceText 'Appearance'
Press-IrlAppearanceText 'Light'
Press-IrlAppearanceText 'Glass finishes and icons'
& $adb -s $serial shell 'input swipe 347 1240 347 650 360; sleep .4'
Press-IrlAppearanceText 'Soft Glass'
Save-IrlAppearance 'soft-glass-controls'
& $adb -s $serial shell 'input swipe 347 450 347 1070 360; sleep .4'
Press-IrlAppearanceText 'Reduce motion'
$motion = (Read-IrlAppearanceUi).SelectSingleNode("//node[@text='Reduce motion']/ancestor-or-self::node[@checked='true']")
if (-not $motion) { throw 'Reduced motion did not become checked.' }
& $adb -s $serial shell 'input tap 120 1495; sleep .45'
Save-IrlAppearance 'soft-glass-home'
'PASS Light, Soft Glass, and reduced-motion settings on the installed APK'
