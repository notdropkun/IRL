param([switch]$BaselineOnly)

$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Dedicated test AVD unavailable.' }
# Keep window and Compose animation enabled at Android's normal scale on this disposable AVD.
& $adb -s $serial shell 'settings put global window_animation_scale 1; settings put global transition_animation_scale 1; settings put global animator_duration_scale 1'
if ($LASTEXITCODE) { throw 'Could not set the dedicated AVD to the standard animation scale.' }
$scales = & $adb -s $serial shell 'settings get global window_animation_scale; settings get global transition_animation_scale; settings get global animator_duration_scale'
"AVD animation scales (window, transition, animator): $($scales -join ', ')"

function Read-DialogUi {
    $path = '/sdcard/irl-dialog-motion.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'Could not inspect the dialog UI.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Find-DialogText([string]$Label) {
    (Read-DialogUi).SelectSingleNode("//node[@text='$Label' or @content-desc='$Label']")
}

function Get-DialogPoint($Node, [string]$Label) {
    if (-not $Node -or $Node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Control unavailable: $Label" }
    $x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    "$x $y"
}

function Press-DialogText([string]$Label) {
    $point = Get-DialogPoint (Find-DialogText $Label) $Label
    & $adb -s $serial shell "input tap $point; sleep .55"
    if ($LASTEXITCODE) { throw "Could not select $Label." }
}

function Record-Dialog([string]$Label) {
    $newTask = Get-DialogPoint (Find-DialogText 'New task') 'New task'
    $movie = Join-Path $evidence "dialog-motion-$Label.webm"
    & $adb -s $serial emu screenrecord start --fps 30 --bit-rate 1800000 --time-limit 10 $movie
    Start-Sleep -Milliseconds 700
    & $adb -s $serial shell "input tap $newTask; sleep 1.1; screencap -p /data/local/tmp/irl-dialog-$Label.png; sleep .4; input keyevent 4; sleep .7"
    & $adb -s $serial emu screenrecord stop
    & $adb -s $serial pull "/data/local/tmp/irl-dialog-$Label.png" (Join-Path $evidence "dialog-motion-$Label.png")
    if ($LASTEXITCODE -or (Find-DialogText 'Start task')) { throw "Back failed to dismiss the $Label dialog." }
    "PASS Android Back dismisses the task editor with $Label motion"
}

& $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
Start-Sleep -Seconds 4
$skip = Find-DialogText 'Skip tutorial'
if ($skip) { Press-DialogText 'Skip tutorial' }
Press-DialogText 'Tasks'
if ($BaselineOnly) {
    Record-Dialog 'baseline'
    return
}
Record-Dialog 'standard'

Press-DialogText 'New task'
if (-not (Find-DialogText 'Start task')) { throw 'Task editor did not open.' }
& $adb -s $serial shell 'input tap 16 150; sleep .55'
if (Find-DialogText 'Start task') { throw 'Outside tap did not dismiss the task editor.' }
'PASS an outside tap dismisses the native dialog'

Press-DialogText 'Settings'
Press-DialogText 'Appearance'
Press-DialogText 'Reduce motion'
$motionToggle = (Read-DialogUi).SelectSingleNode("//node[@text='Reduce motion']/ancestor-or-self::node[@checked='true']")
if (-not $motionToggle) { throw 'Reduced motion did not become checked.' }
Press-DialogText 'Tasks'
Record-Dialog 'reduced'

Press-DialogText 'New task'
$nameField = (Read-DialogUi).SelectSingleNode("//node[@class='android.widget.EditText']")
$namePoint = Get-DialogPoint $nameField 'Task name'
& $adb -s $serial shell "input tap $namePoint; sleep .45; input text Check%splant; input keyevent 4; sleep .55"
if (-not (Find-DialogText 'Check plant')) { throw 'The keyboard did not enter and preserve the task title.' }
Press-DialogText '5 min'
Press-DialogText 'Start task'
if (-not (Find-DialogText 'Check plant') -or (Find-DialogText 'Start task')) { throw 'The task editor did not save and close.' }
'PASS the keyboard, presets, task creation and save dismissal still work'

Press-DialogText 'Ranked'
Press-DialogText 'Preview share card'
if (-not (Find-DialogText 'Preview rank card')) { throw 'The rank share dialog did not open.' }
& $adb -s $serial shell 'input keyevent 4; sleep .55'
if (Find-DialogText 'Preview rank card') { throw 'The rank share dialog did not close.' }
'PASS the rank share preview uses the shared dialog and dismisses with Back'
