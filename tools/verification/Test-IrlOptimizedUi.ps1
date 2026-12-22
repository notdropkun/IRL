$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$artifact = Join-Path $PSScriptRoot '../../artifacts/historical/apks/IRL-2.0-Optimized-Creator.apk'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Dedicated test AVD unavailable.' }

function Read-IrlUi {
    $path = '/sdcard/irl-optimized-ui.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'UI hierarchy capture failed.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Find-IrlText([string]$Text) {
    (Read-IrlUi).SelectSingleNode("//node[@text='$Text' or @content-desc='$Text']")
}

function Tap-IrlNode($Node, [string]$Label) {
    if (-not $Node -or $Node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Control unavailable: $Label" }
    $x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    & $adb -s $serial shell "input tap $x $y; sleep .35"
}

function Launch-Irl {
    & $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
    & $adb -s $serial shell 'sleep 2; input tap 282 1495; sleep .4'
}

Launch-Irl
Tap-IrlNode (Find-IrlText 'New task') 'New task'
$editor = (Read-IrlUi).SelectSingleNode("//node[@class='android.widget.EditText']")
Tap-IrlNode $editor 'Task name'
& $adb -s $serial shell 'input text IRL_optimized_smoke; input keyevent 4; sleep .3'
Tap-IrlNode (Find-IrlText '5 min') '5 min'
Tap-IrlNode (Find-IrlText 'Start task') 'Start task'
if (-not (Find-IrlText 'IRL_optimized_smoke')) { throw 'Created task is absent.' }
if (-not (Find-IrlText 'Pause')) { throw 'Created task is not running.' }
'PASS task creation and active timer'

& $adb -s $serial install -r $artifact
if ($LASTEXITCODE) { throw 'In-place APK update failed.' }
Launch-Irl
if (-not (Find-IrlText 'IRL_optimized_smoke') -or -not (Find-IrlText 'Pause')) { throw 'Running task was lost after update.' }
'PASS active task restored after in-place update'

Tap-IrlNode (Find-IrlText 'Pause') 'Pause'
Tap-IrlNode (Find-IrlText 'Resume') 'Resume'
Tap-IrlNode (Find-IrlText 'Mark done') 'Mark done'
if (-not (Find-IrlText 'Completed')) { throw 'Completed task is absent from history.' }
'PASS pause, resume, and completion'

& $adb -s $serial shell 'input tap 595 1495; sleep .45; input swipe 360 1250 360 590 430; sleep .5'
Tap-IrlNode (Find-IrlText 'Creator Tools') 'Creator Tools'
if (-not (Find-IrlText 'Sound and haptic preview')) {
    Tap-IrlNode (Find-IrlText 'Creator Mode') 'Creator Mode'
}
if (-not (Find-IrlText 'Sound and haptic preview')) { throw 'Creator sound controls are absent.' }
'PASS Creator Mode and sound preview controls'
