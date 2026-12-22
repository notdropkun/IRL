$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Dedicated Android 14 test AVD unavailable.' }

function Read-MascotUi {
    $path = '/sdcard/irl-home-mascot.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'Could not inspect the Home screen.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Find-MascotLabel($Ui, [string]$Label) {
    $Ui.SelectNodes('//node[@package="com.irl.app" and (@text!="" or @content-desc!="")]') |
        Where-Object { $_.text -ceq $Label -or $_.'content-desc' -ceq $Label } | Select-Object -First 1
}

function Get-MascotBounds($Node, [string]$Label) {
    if (-not $Node -or $Node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Missing bounds for $Label." }
    [pscustomobject]@{ Left=[int]$Matches[1]; Top=[int]$Matches[2]; Right=[int]$Matches[3]; Bottom=[int]$Matches[4] }
}

function Get-MascotTap($Ui, [string]$Label) {
    $bounds = Get-MascotBounds (Find-MascotLabel $Ui $Label) $Label
    $x = [int](($bounds.Left + $bounds.Right)/2)
    $y = [int](($bounds.Top + $bounds.Bottom)/2)
    "$x $y"
}

function Save-MascotShot([string]$Label) {
    $path = "/data/local/tmp/irl-home-mascot-$Label.png"
    & $adb -s $serial shell screencap -p $path
    & $adb -s $serial pull $path (Join-Path $evidence "home-mascot-$Label.png")
    if ($LASTEXITCODE) { throw "Cannot retrieve $Label screenshot." }
}

function Find-HomeResponse($Ui) {
    $catalogue = Get-Content -LiteralPath (Join-Path $PSScriptRoot '../mascot/dialogue.json') -Raw -Encoding UTF8 | ConvertFrom-Json
    $captions = $catalogue.dialogue | Where-Object { $_.id -match '^(return_|tab_home|permission_usage_declined|usage_data_missing)' } |
        ForEach-Object subtitle
    $Ui.SelectNodes('//node[@package="com.irl.app" and @text!=""]') |
        Where-Object { $captions -ccontains $_.text } | Select-Object -First 1
}

$skipLine = 'Straight to the good stuff. You can replay the tour in Settings.'
& $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
Start-Sleep -Seconds 4
$skipTap = Get-MascotTap (Read-MascotUi) 'Skip tutorial'
$movie = Join-Path $evidence 'home-mascot-caption-transition.webm'
& $adb -s $serial emu screenrecord start --fps 30 --bit-rate 1700000 --time-limit 23 $movie
try {
    Start-Sleep -Milliseconds 650
    & $adb -s $serial shell "input tap $skipTap; sleep .7"
    Save-MascotShot 'caption-open'
    $opened = Read-MascotUi
    $caption = Get-MascotBounds (Find-MascotLabel $opened $skipLine) 'post-skip caption'
    $title = Get-MascotBounds (Find-MascotLabel $opened 'Today') 'Today'
    $robot = Get-MascotBounds (Find-MascotLabel $opened 'IRL mascot') 'IRL mascot'
    $settings = Get-MascotBounds (Find-MascotLabel $opened 'Settings') 'Settings'
    if ($caption.Bottom -gt $title.Top -or $robot.Right -gt $settings.Left -or $robot.Bottom -gt $caption.Top) {
        throw 'The caption, heading, or masthead controls overlap.'
    }
    "PASS greeting is below the robot and ends at y=$($caption.Bottom) above Today at y=$($title.Top)"
    Start-Sleep -Seconds 12
    Save-MascotShot 'caption-closed'
} finally { & $adb -s $serial emu screenrecord stop }
$closed = Read-MascotUi
if (Find-MascotLabel $closed $skipLine) { throw 'The Home greeting did not dismiss.' }
$settledTitle = Get-MascotBounds (Find-MascotLabel $closed 'Today') 'Today'
$settledRobot = Get-MascotBounds (Find-MascotLabel $closed 'IRL mascot') 'IRL mascot'
if ($settledTitle.Top -ge $title.Top -or $settledRobot.Top -ne $robot.Top -or $settledRobot.Left -ne $robot.Left) {
    throw 'The caption did not release its space or the robot moved out of its masthead slot.'
}
"PASS the caption releases its space and the mascot button remains fixed; Today returns to y=$($settledTitle.Top)"

$idleClip = Join-Path $evidence 'home-mascot-idle.webm'
& $adb -s $serial emu screenrecord start --fps 30 --bit-rate 1300000 --time-limit 10 $idleClip
Start-Sleep -Seconds 7
& $adb -s $serial emu screenrecord stop

& $adb -s $serial shell 'input swipe 350 1230 350 745 500; sleep .7'
$beforeTap = Read-MascotUi
$scrolledTitle = Find-MascotLabel $beforeTap 'Today'
if ($scrolledTitle -and (Get-MascotBounds $scrolledTitle 'Today').Top -ge $settledTitle.Top) { throw 'Home did not scroll.' }
$robotTap = Get-MascotTap $beforeTap 'IRL mascot'
& $adb -s $serial shell "input tap $robotTap; sleep .65"
$scrolled = Read-MascotUi
if (-not (Find-HomeResponse $scrolled)) { throw 'Tapping the mascot while scrolled did not reveal its response.' }
Save-MascotShot 'tapped-while-scrolled'
$tasks = Get-MascotTap $scrolled 'Tasks'
& $adb -s $serial shell "input tap $tasks; sleep .65"
$homeTap = Get-MascotTap (Read-MascotUi) 'Home'
& $adb -s $serial shell "input tap $homeTap; sleep .65"
if (Find-HomeResponse (Read-MascotUi)) { throw 'The Home response remained after leaving the tab.' }
'PASS a tap still reveals a caption while Home is scrolled, and leaving clears the response'

$originalFont = (& $adb -s $serial shell settings get system font_scale | Select-Object -First 1).Trim()
try {
    & $adb -s $serial shell 'settings put system font_scale 1.5; sleep 2; input swipe 350 620 350 1260 430; sleep .65'
    $large = Read-MascotUi
    if (-not (Find-HomeResponse $large)) {
        $largeTap = Get-MascotTap $large 'IRL mascot'
        & $adb -s $serial shell "input tap $largeTap; sleep .65"
        $large = Read-MascotUi
    }
    $largeCaption = Get-MascotBounds (Find-HomeResponse $large) 'large-font mascot caption'
    $largeTitle = Get-MascotBounds (Find-MascotLabel $large 'Today') 'large-font Today heading'
    if ($largeCaption.Bottom -gt $largeTitle.Top) { throw 'The large-font caption covers Today.' }
    Save-MascotShot 'large-font'
    "PASS at Android font scale 1.5, the caption ends at y=$($largeCaption.Bottom) above Today at y=$($largeTitle.Top)"
} finally {
    if ($originalFont -match '^\d+(\.\d+)?$') {
        & $adb -s $serial shell settings put system font_scale $originalFont
    } else {
        & $adb -s $serial shell settings delete system font_scale
    }
}
