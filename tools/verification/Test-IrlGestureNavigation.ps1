param([switch]$HelpersOnly)

$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_GESTURES_API_34') { throw 'Disposable gesture AVD unavailable.' }
if ((& $adb -s $serial shell settings get secure navigation_mode) -notcontains '2') { throw 'Gesture navigation is not active.' }

function Read-GestureUi {
    $path = '/sdcard/irl-gesture-ui.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'Could not inspect the currently displayed screen.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Get-GestureLabel($Ui, [string]$Label) {
    $Ui.SelectSingleNode("//node[@package='com.irl.app' and (@text='$Label' or @content-desc='$Label')]")
}

function Get-GestureBounds($Node, [string]$Label) {
    if (-not $Node -or $Node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Missing bounds for $Label." }
    [pscustomobject]@{Left=[int]$Matches[1]; Top=[int]$Matches[2]; Right=[int]$Matches[3]; Bottom=[int]$Matches[4]}
}

function Get-DockTap($Ui, [string]$Label) {
    $node = $Ui.SelectNodes("//node[@package='com.irl.app' and @text='$Label']") |
        ForEach-Object { Get-GestureBounds $_ $Label } | Sort-Object Bottom -Descending | Select-Object -First 1
    if (-not $node) { throw "Dock tab unavailable: $Label." }
    $x = [int](($node.Left + $node.Right) / 2)
    $y = [int](($node.Top + $node.Bottom) / 2)
    "$x $y"
}

function Press-GestureLabel([string]$Label) {
    $node = Get-GestureBounds (Get-GestureLabel (Read-GestureUi) $Label) $Label
    $x = [int](($node.Left + $node.Right) / 2)
    $y = [int](($node.Top + $node.Bottom) / 2)
    & $adb -s $serial shell "input tap $x $y; sleep .6"
    if ($LASTEXITCODE) { throw "Could not select $Label." }
}

function Get-NavInset {
    $line = & $adb -s $serial shell dumpsys window displays |
        Select-String -Pattern 'type=navigationBars frame=.*visible=true' | Select-Object -First 1
    if (-not $line -or $line.Line -notmatch 'frame=\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
        throw 'The system has no visible navigation bar inset.'
    }
    [pscustomobject]@{Left=[int]$Matches[1]; Top=[int]$Matches[2]; Right=[int]$Matches[3]; Bottom=[int]$Matches[4]}
}

function Save-GestureShot([string]$Label) {
    $path = "/data/local/tmp/irl-gesture-$Label.png"
    & $adb -s $serial shell screencap -p $path
    & $adb -s $serial pull $path (Join-Path $evidence "gesture-$Label.png")
    if ($LASTEXITCODE) { throw "Could not save $Label screenshot." }
}

function Open-GestureIrl {
    & $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
    if ($LASTEXITCODE) { throw 'Could not open IRL through the launcher.' }
}

function Test-GestureBackFromImagePacks {
    Press-GestureLabel 'Notifications'
    Press-GestureLabel 'Image Packs'
    if (-not (Get-GestureLabel (Read-GestureUi) 'Image Packs')) { throw 'Image Packs did not open.' }
    $movie = Join-Path $evidence 'gesture-notification-back.webm'
    & $adb -s $serial emu screenrecord start --fps 30 --bit-rate 1600000 --time-limit 25 $movie
    try {
        Start-Sleep -Milliseconds 650
        & $adb -s $serial shell 'input swipe 4 690 245 690 300; sleep .7'
        if (-not (Get-GestureLabel (Read-GestureUi) 'Notification Images')) { throw 'Left-edge Back did not return to Notifications.' }
        & $adb -s $serial shell 'input swipe 716 690 464 690 300; sleep .7'
        if (-not (Get-GestureLabel (Read-GestureUi) 'Privacy and data')) { throw 'Right-edge Back did not return to the Settings index.' }
        & $adb -s $serial shell 'input swipe 4 690 245 690 300; sleep .7'
        if (-not (Get-GestureLabel (Read-GestureUi) 'Screen time today')) { throw 'Back from the Settings index did not return to the Home tab.' }
    } finally {
        & $adb -s $serial emu screenrecord stop
    }
    'PASS left and right Android Back gestures step from Image Packs to Notifications, Settings, and IRL Home'
}

if ($HelpersOnly) { return }

Open-GestureIrl
Start-Sleep -Seconds 3
if (Get-GestureLabel (Read-GestureUi) 'Skip tutorial') { Press-GestureLabel 'Skip tutorial' }
$portrait = Get-NavInset
$ui = Read-GestureUi
$tasksTap = Get-DockTap $ui 'Tasks'
$rankedTap = Get-DockTap $ui 'Ranked'
$settingsTap = Get-DockTap $ui 'Settings'
$homeTap = Get-DockTap $ui 'Home'
foreach ($label in @('Home', 'Tasks', 'Ranked', 'Settings')) {
    $bounds = $ui.SelectNodes("//node[@package='com.irl.app' and @text='$label']") |
        ForEach-Object { Get-GestureBounds $_ $label } | Sort-Object Bottom -Descending | Select-Object -First 1
    if (-not $bounds -or $bounds.Bottom -ge $portrait.Top) { throw "$label label overlaps the gesture bar." }
    "$label label bottom $($bounds.Bottom)px; navigation inset starts at $($portrait.Top)px"
}
Save-GestureShot 'portrait'

& $adb -s $serial shell "input tap $rankedTap; sleep .7; input swipe 350 1220 350 830 460; sleep .65"
$scrollBefore = Get-GestureBounds (Get-GestureLabel (Read-GestureUi) 'Legacy XP') 'Legacy XP'
$movie = Join-Path $evidence 'gesture-tab-restoration.webm'
& $adb -s $serial emu screenrecord start --fps 30 --bit-rate 1700000 --time-limit 18 $movie
Start-Sleep -Milliseconds 650
& $adb -s $serial shell "input tap $tasksTap; sleep .22; input tap $settingsTap; sleep .22; input tap $homeTap; sleep .22; input tap $rankedTap; sleep .75"
& $adb -s $serial emu screenrecord stop
$scrollAfter = Get-GestureBounds (Get-GestureLabel (Read-GestureUi) 'Legacy XP') 'Legacy XP'
if ($scrollBefore.Top -ne $scrollAfter.Top) { throw 'Ranked did not retain its scroll position after rapid tab switching.' }
"PASS rapid switching restores Ranked to the same scroll position at y=$($scrollAfter.Top)px"
Save-GestureShot 'ranked-restored'

$mid = [int](($portrait.Left + $portrait.Right) / 2)
$bottom = $portrait.Bottom - 4
& $adb -s $serial shell "input swipe $mid $bottom $mid 900 300; sleep .8"
$foreground = & $adb -s $serial shell dumpsys activity activities | Select-String -Pattern 'topResumedActivity=' | Select-Object -First 1
if (-not $foreground -or $foreground.Line -match 'com\.irl\.app' -or $foreground.Line -notmatch 'launcher') {
    throw 'Android Home gesture did not leave IRL for the launcher.'
}
Open-GestureIrl
Start-Sleep -Seconds 1
$scrollReturn = Get-GestureBounds (Get-GestureLabel (Read-GestureUi) 'Legacy XP') 'Legacy XP'
if ($scrollAfter.Top -ne $scrollReturn.Top) { throw 'IRL did not restore Ranked after returning from the launcher.' }
'PASS the bottom system gesture opens Android Home and returning restores Ranked and its scroll offset'

& $adb -s $serial shell "input tap $settingsTap; sleep .7"
Test-GestureBackFromImagePacks
