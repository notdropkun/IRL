param([ValidatePattern('^[a-z0-9-]+$')][string]$Label = 'optimized', [switch]$Record)

$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Dedicated test AVD unavailable.' }

function Read-IrlTutorialUi {
    $path = '/sdcard/irl-tutorial-ui.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'UI hierarchy capture failed.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Find-IrlTutorialText([string]$Text) {
    (Read-IrlTutorialUi).SelectSingleNode("//node[@text='$Text' or @content-desc='$Text']")
}

function Press-IrlTutorialText([string]$Text) {
    $node = Find-IrlTutorialText $Text
    if (-not $node) {
        & $adb -s $serial shell 'input swipe 370 1290 370 780 320; sleep .25'
        $node = Find-IrlTutorialText $Text
    }
    if (-not $node -or $node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Control unavailable: $Text" }
    $x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    & $adb -s $serial shell "input tap $x $y; sleep .5"
}

function Save-IrlTutorialFrame([string]$Name) {
    $path = "/data/local/tmp/irl-tutorial-$Name.png"
    & $adb -s $serial shell screencap -p $path
    & $adb -s $serial pull $path (Join-Path $evidence "tutorial-$Label-$Name.png")
    if ($LASTEXITCODE) { throw "Screenshot capture failed: $Name" }
}

if ($Record) {
    $movie = Join-Path $evidence "tutorial-$Label.webm"
    & $adb -s $serial emu screenrecord start --fps 24 --bit-rate 1500000 --time-limit 35 $movie
}
& $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
Start-Sleep -Seconds 4
if (-not (Find-IrlTutorialText 'What should I call you?')) { throw 'The first-run name step is not visible.' }
Save-IrlTutorialFrame 'name'
Press-IrlTutorialText 'Next'
Press-IrlTutorialText 'Next'
Press-IrlTutorialText 'Open Home'
$ui = Read-IrlTutorialUi
if (-not $ui.SelectSingleNode('//node[contains(@text,"Home has today")]')) { throw 'Home guide line absent.' }
Save-IrlTutorialFrame 'home-guide'
Press-IrlTutorialText 'Enable usage access'
$ui = Read-IrlTutorialUi
if (-not $ui.SelectSingleNode('//node[contains(@text,"read what") and @package="com.irl.app"]')) { throw 'IRL permission explanation absent.' }
Save-IrlTutorialFrame 'permission'
if ($Record) { & $adb -s $serial emu screenrecord stop }
Press-IrlTutorialText 'Close'
if (-not (Find-IrlTutorialText 'Today')) { throw 'Closing review did not preserve the Home walkthrough.' }
'PASS first-run name step, guided Home, and dismissal without leaving IRL'

Press-IrlTutorialText 'Enable usage access'
Press-IrlTutorialText 'Allow usage access'
$resumed = ((& $adb -s $serial shell dumpsys activity activities) | Select-String 'topResumedActivity' | Select-Object -Last 1).Line
if ($resumed -notmatch 'com\.android\.settings') { throw 'Confirmation did not open Android Settings.' }
& $adb -s $serial shell 'input keyevent 4; sleep 1'
$ui = Read-IrlTutorialUi
if (-not $ui.SelectSingleNode('//node[contains(@text,"No usage access, no measured app time") and @package="com.irl.app"]')) { throw 'Return without permission did not show the refusal caption.' }
Save-IrlTutorialFrame 'permission-declined'
'PASS confirmation opens Android Settings, and returning without changes preserves the tour'
