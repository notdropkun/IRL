. (Join-Path $PSScriptRoot 'Test-IrlGestureNavigation.ps1') -HelpersOnly

& $adb -s $serial shell 'settings put secure show_ime_with_hard_keyboard 1; settings put system accelerometer_rotation 0; settings put system user_rotation 1; sleep 2'
$landscape = Get-NavInset
if ($landscape.Right -le $landscape.Bottom) { throw 'The disposable emulator did not rotate to landscape.' }
$landscapeUi = Read-GestureUi
foreach ($label in @('Home','Tasks','Ranked','Settings')) {
    $bounds = $landscapeUi.SelectNodes("//node[@package='com.irl.app' and @text='$label']") |
        ForEach-Object { Get-GestureBounds $_ $label } | Sort-Object Bottom -Descending | Select-Object -First 1
    if (-not $bounds -or $bounds.Bottom -ge $landscape.Top) { throw "Landscape tab overlaps the gesture bar: $label." }
    "Landscape $label label bottom $($bounds.Bottom)px; navigation inset starts at $($landscape.Top)px"
}
Save-GestureShot 'landscape'
$tasksTap = Get-DockTap $landscapeUi 'Tasks'
& $adb -s $serial shell "input tap $tasksTap; sleep .75"
Press-GestureLabel 'New task'
$field = (Read-GestureUi).SelectSingleNode("//node[@package='com.irl.app' and @class='android.widget.EditText']")
$fieldBounds = Get-GestureBounds $field 'Task name'
$x = [int](($fieldBounds.Left + $fieldBounds.Right)/2)
$y = [int](($fieldBounds.Top + $fieldBounds.Bottom)/2)
& $adb -s $serial shell "input tap $x $y; sleep .8; input text Rotate%scheck; sleep .5"

$ime = & $adb -s $serial shell dumpsys window displays |
    Select-String -Pattern 'type=ime frame=.*visible=true' | Select-Object -First 1
if (-not $ime -or $ime.Line -notmatch 'frame=\[\d+,(\d+)\]') { throw 'The Android keyboard did not become visibly active.' }
$imeTop = [int]$Matches[1]
$typing = Read-GestureUi
$testTitle = $typing.SelectSingleNode("//node[@text='Rotate check' and @class='android.widget.EditText']")
$typingBounds = Get-GestureBounds $testTitle 'typed task name'
if ($typingBounds.Bottom -gt $imeTop) { throw 'The typed field is covered by the landscape keyboard.' }
"PASS the typed task field is visible at y=$($typingBounds.Bottom)px above the landscape IME at y=${imeTop}px"
Save-GestureShot 'landscape-ime'

& $adb -s $serial shell 'settings put system user_rotation 0; sleep 2'
$portrait = Get-NavInset
if ($portrait.Right -ge $portrait.Bottom -or -not (Get-GestureLabel (Read-GestureUi) 'Rotate check')) {
    throw 'Task draft did not survive rotation back to portrait.'
}
Save-GestureShot 'portrait-draft-restored'
& $adb -s $serial shell 'input swipe 4 690 245 690 300; sleep .75'
if (-not (Get-GestureLabel (Read-GestureUi) 'Rotate check')) { throw 'The first Back gesture cleared the editor instead of hiding the keyboard.' }
& $adb -s $serial shell 'input swipe 4 690 245 690 300; sleep .75'
if (Get-GestureLabel (Read-GestureUi) 'Start task') { throw 'The second Back gesture did not close the editor.' }
'PASS the draft survives orientation change, then Back hides the keyboard and closes the editor in order'
