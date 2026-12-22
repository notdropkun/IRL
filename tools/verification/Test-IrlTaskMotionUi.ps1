param([switch]$CheckExpiry)

$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Dedicated test AVD unavailable.' }

function Read-IrlTaskUi {
    $path = '/sdcard/irl-task-motion.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'UI hierarchy capture failed.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Find-IrlTaskText([string]$Label) {
    (Read-IrlTaskUi).SelectSingleNode("//node[@text='$Label' or @content-desc='$Label']")
}

function Get-IrlTaskPoint($Node, [string]$Label) {
    if (-not $Node -or $Node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Control unavailable: $Label" }
    $x = [int](([int]$Matches[1]+[int]$Matches[3])/2)
    $y = [int](([int]$Matches[2]+[int]$Matches[4])/2)
    "$x $y"
}

function Press-IrlTaskText([string]$Label) {
    $point = Get-IrlTaskPoint (Find-IrlTaskText $Label) $Label
    & $adb -s $serial shell "input tap $point; sleep .5"
}

& $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
Start-Sleep -Seconds 4
Press-IrlTaskText 'Skip tutorial'
Start-Sleep -Seconds 1
Press-IrlTaskText 'Tasks'
Press-IrlTaskText 'New task'
$nameField = (Read-IrlTaskUi).SelectSingleNode("//node[@class='android.widget.EditText']")
$point = Get-IrlTaskPoint $nameField 'Task name'
& $adb -s $serial shell "input tap $point; input text Read%sa%schapter; input keyevent 4; sleep .3"
Press-IrlTaskText '5 min'
Press-IrlTaskText 'Start task'
if (-not (Find-IrlTaskText 'Pause')) { throw 'The task did not start a timer.' }

$movie = Join-Path $evidence 'task-completion-caption-optimized.webm'
& $adb -s $serial emu screenrecord start --fps 24 --bit-rate 1500000 --time-limit 24 $movie
Start-Sleep -Milliseconds 450
Press-IrlTaskText 'Pause'
Press-IrlTaskText 'Resume'
$complete = Get-IrlTaskPoint (Find-IrlTaskText 'Mark done') 'Mark done'

& $adb -s $serial shell "input tap $complete; sleep .75; screencap -p /data/local/tmp/irl-task-confirmed.png; sleep 3.3; screencap -p /data/local/tmp/irl-task-history.png"
& $adb -s $serial emu screenrecord stop
foreach ($state in @('confirmed','history')) {
    & $adb -s $serial pull "/data/local/tmp/irl-task-$state.png" (Join-Path $evidence "task-motion-caption-$state.png")
    if ($LASTEXITCODE) { throw "Missing screenshot: $state" }
}
if (Find-IrlTaskText 'Task complete') { throw 'The temporary completion confirmation stayed visible.' }
if (-not (Find-IrlTaskText 'Completed')) {
    & $adb -s $serial shell 'input swipe 350 1280 350 780 430; sleep .45'
    if (-not (Find-IrlTaskText 'Completed')) { throw 'The task did not reach History.' }
}
'PASS task creation, pause, resume, and durable completion in History'

if ($CheckExpiry) {
    Press-IrlTaskText 'New task'
    $fields = (Read-IrlTaskUi).SelectNodes("//node[@class='android.widget.EditText']")
    $namePoint = Get-IrlTaskPoint $fields[0] 'Task name'
    & $adb -s $serial shell "input tap $namePoint; sleep .55; input text Minute%scheck; input keyevent 4; sleep .55"
    $fields = (Read-IrlTaskUi).SelectNodes("//node[@class='android.widget.EditText']")
    $minutePoint = Get-IrlTaskPoint $fields[1] 'Minutes'
    & $adb -s $serial shell "input tap $minutePoint; sleep .55; input keyevent 123 67 67; input text 1; input keyevent 4; sleep .55"
    if (-not (Find-IrlTaskText '1')) { throw 'The editor did not accept a one-minute duration.' }
    Press-IrlTaskText 'Start task'
    Start-Sleep -Seconds 52
    $expiry = Join-Path $evidence 'task-expiry-caption-optimized.webm'
    & $adb -s $serial emu screenrecord start --fps 24 --bit-rate 1400000 --time-limit 16 $expiry
    Start-Sleep -Seconds 11
    & $adb -s $serial shell screencap -p /data/local/tmp/irl-task-expired.png
    & $adb -s $serial emu screenrecord stop
    & $adb -s $serial pull /data/local/tmp/irl-task-expired.png (Join-Path $evidence 'task-motion-caption-expired.png')
    if ($LASTEXITCODE) { throw 'Missing task expiry screenshot.' }
    $expiredUi = Read-IrlTaskUi
    if (-not $expiredUi.SelectSingleNode('//node[@text="Time''s up"]') -or $expiredUi.SelectSingleNode('//node[@text="Pause"]')) {
        throw 'The expiry label and the available controls are out of sync.'
    }
    'PASS the one-minute task displays expiry and removes Pause at its actual deadline'
}
