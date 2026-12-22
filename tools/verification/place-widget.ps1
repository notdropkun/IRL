$serial = "emulator-5554"
function GetXml {
    adb -s $serial shell uiautomator dump --compressed /sdcard/w.xml | Out-Null
    adb -s $serial pull /sdcard/w.xml artifacts\verification\irl-2.0-t3\_w.xml | Out-Null
    [xml](Get-Content artifacts\verification\irl-2.0-t3\_w.xml -Raw)
}
adb -s $serial shell input keyevent KEYCODE_HOME | Out-Null
Start-Sleep -Seconds 1
adb -s $serial shell input swipe 360 800 360 800 1200 | Out-Null
Start-Sleep -Seconds 1
$x0 = GetXml
$wBtn = $x0.SelectNodes("//node[@text='Widgets']") | Select-Object -First 1
if ($wBtn -and $wBtn.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
    $wx = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $wy = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    adb -s $serial shell input tap $wx $wy | Out-Null
    Start-Sleep -Seconds 1
}
for ($k=0; $k -lt 5; $k++) {
    $x = GetXml
    $irl = $x.SelectNodes("//node[@text='IRL']") | Select-Object -First 1
    if ($irl) { break }
    adb -s $serial shell input swipe 360 1100 360 450 350 | Out-Null
    Start-Sleep -Milliseconds 600
}
if ($irl -and $irl.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
    $cx = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $cy = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    adb -s $serial shell input tap $cx $cy | Out-Null
    Start-Sleep -Seconds 1
    adb -s $serial shell input swipe 360 1200 360 550 350 | Out-Null
    Start-Sleep -Seconds 1
    $x2 = GetXml
    $p = $x2.SelectNodes("//node[@resource-id='com.android.launcher3:id/widget_preview_container']") | Select-Object -First 1
    if ($p -and $p.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
        $px = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
        $py = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
        Write-Host "Dragging widget preview at ($px,$py)..."
        adb -s $serial shell input draganddrop $px $py 360 450 2000 | Out-Null
        Start-Sleep -Seconds 2
    } else {
        Write-Host "No widget_preview_container found"
    }
}
adb -s $serial shell screencap -p /sdcard/irl_w2.png | Out-Null
adb -s $serial pull /sdcard/irl_w2.png artifacts\verification\irl-2.0-t3\12-widget-placed.png | Out-Null
adb -s $serial shell dumpsys appwidget | Out-File artifacts\verification\irl-2.0-t3\appwidget-dump.txt -Encoding utf8
Get-Content artifacts\verification\irl-2.0-t3\appwidget-dump.txt | Select-String -Context 0,3 "cmp:ComponentInfo\{com\.irl\.app|id="
