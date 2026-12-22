$serial = "emulator-5554"
function GetXml {
    adb -s $serial shell uiautomator dump --compressed /sdcard/w.xml | Out-Null
    adb -s $serial pull /sdcard/w.xml artifacts\verification\irl-2.0-t3\_w.xml | Out-Null
    [xml](Get-Content artifacts\verification\irl-2.0-t3\_w.xml -Raw)
}
# Go Home -> swipe left to go to empty page 2 (or add workspace page) -> open Widgets -> drag Daily widget to center-bottom of page (x=360, y=950 which is clear even on page 1!)
adb -s $serial shell input keyevent KEYCODE_HOME | Out-Null
Start-Sleep -Seconds 1
adb -s $serial shell input swipe 360 950 360 950 1200 | Out-Null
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
if ($irl) {
    $hasPreview = ($x.SelectNodes("//node[contains(@content-desc,'Daily screen time')]") | Select-Object -First 1) -ne $null
    if (-not $hasPreview -and $irl.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
        $cx = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
        $cy = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
        adb -s $serial shell input tap $cx $cy | Out-Null
        Start-Sleep -Seconds 1
    }
    adb -s $serial shell input swipe 360 1200 360 550 350 | Out-Null
    Start-Sleep -Seconds 1
    $x2 = GetXml
    $cell = $x2.SelectNodes("//node[@class='com.android.launcher3.widget.WidgetCell']") | Select-Object -First 1
    if ($cell -and $cell.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
        $px = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
        $py = [int](([int]$Matches[2] + [int]$Matches[4]) / 2) - 40
        Write-Host "Dragging WidgetCell from ($px,$py) to right edge (680,600)..."
        # Drag toward right edge to snap onto page 2, or center-bottom (450, 1000) which has empty 3x2 grid
        adb -s $serial shell input draganddrop $px $py 450 960 2200 | Out-Null
        Start-Sleep -Seconds 2
    }
}
adb -s $serial shell screencap -p /sdcard/irl_w3.png | Out-Null
adb -s $serial pull /sdcard/irl_w3.png artifacts\verification\irl-2.0-t3\12-widget-placed.png | Out-Null
adb -s $serial shell dumpsys appwidget | Select-String -Context 0,3 "cmp:ComponentInfo\{com\.irl\.app" | Out-File artifacts\verification\irl-2.0-t3\appwidget-placed.txt -Encoding utf8
adb -s $serial shell dumpsys appwidget | Select-String -Context 0,2 "Widgets:|com\.irl\.app"
