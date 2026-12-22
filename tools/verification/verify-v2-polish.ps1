$ErrorActionPreference = "Continue"
$serial = "emulator-5554"
$prevApk = "C:\Users\Teseract\OneDrive\Documents\IRL\artifacts\releases\IRL-2.0-Creator.apk"
$newApk = "C:\Users\Teseract\OneDrive\Documents\IRL\app\build\outputs\apk\debug\app-debug.apk"
$outDir = "C:\Users\Teseract\OneDrive\Documents\IRL\artifacts\verification\irl-2.0-polish"
New-Item -ItemType Directory -Force $outDir | Out-Null

function Capture($name) {
    $remote = "/sdcard/irl_p_cap.png"
    $local = Join-Path $outDir $name
    adb -s $serial shell screencap -p $remote 2>$null | Out-Null
    adb -s $serial pull $remote $local 2>$null | Out-Null
    adb -s $serial shell rm -f $remote 2>$null | Out-Null
    if (Test-Path $local) {
        Write-Host "Captured $name ($((Get-Item $local).Length) B)"
    }
}

function DumpUi {
    $localXml = Join-Path $outDir "_ui.xml"
    for ($attempt = 1; $attempt -le 10; $attempt++) {
        adb -s $serial shell rm -f /sdcard/irl_p_ui.xml 2>$null | Out-Null
        $out = adb -s $serial shell uiautomator dump --compressed /sdcard/irl_p_ui.xml 2>&1
        if ($LASTEXITCODE -eq 0 -and ($out -match "dumped to")) {
            adb -s $serial pull /sdcard/irl_p_ui.xml $localXml 2>$null | Out-Null
            if (Test-Path $localXml) {
                $raw = Get-Content $localXml -Raw
                if ($raw -and $raw.Contains("<hierarchy")) {
                    try {
                        $xml = [xml]$raw
                        if ($xml.SelectNodes("//node").Count -gt 0) { return $xml }
                    } catch {}
                }
            }
        }
        Start-Sleep -Milliseconds 450
    }
    return $null
}

function FindNode($xml, $pattern, $minY = 0) {
    if ($xml -eq $null) { return $null }
    foreach ($n in $xml.SelectNodes("//node")) {
        $text = $n.GetAttribute("text")
        $desc = $n.GetAttribute("content-desc")
        if (($text -and $text -match $pattern) -or ($desc -and $desc -match $pattern)) {
            $b = $n.GetAttribute("bounds")
            if ($b -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
                $cx = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
                $cy = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
                if ($cy -ge $minY) { return @{ x = $cx; y = $cy } }
            }
        }
    }
    return $null
}

function WaitForNode($pattern, $retries = 12, $minY = 0) {
    for ($try = 1; $try -le $retries; $try++) {
        $xml = DumpUi
        $hit = FindNode $xml $pattern $minY
        if ($hit -ne $null) { return $hit }
        Start-Sleep -Milliseconds 450
    }
    return $null
}

function TapWait($pattern, $retries = 6, $minY = 0) {
    $hit = WaitForNode $pattern $retries $minY
    if ($hit -ne $null) {
        adb -s $serial shell input tap $hit.x $hit.y | Out-Null
        Start-Sleep -Milliseconds 700
        Write-Host "Tapped [$pattern] at ($($hit.x),$($hit.y))"
        return $true
    }
    Write-Host "MISS [$pattern]"
    return $false
}

Write-Host "=== 1. In-place upgrade check ==="
adb -s $serial uninstall com.irl.app 2>$null | Out-Null
adb -s $serial install -r $prevApk | Out-Null
adb -s $serial shell appops set com.irl.app GET_USAGE_STATS allow
adb -s $serial shell pm grant com.irl.app android.permission.POST_NOTIFICATIONS
adb -s $serial shell am start -n com.irl.app/.DefaultLauncher | Out-Null
[void](WaitForNode "Skip tutorial" 12)
[void](TapWait "Skip tutorial")
[void](TapWait "New task" 4)
[void](TapWait "Task name" 4)
adb -s $serial shell input text "KeepData"
[void](TapWait "^5 min$" 4)
[void](TapWait "^Start task$" 4)
Start-Sleep -Seconds 1
adb -s $serial shell am force-stop com.irl.app

Write-Host "Upgrading in-place to R8 APK..."
adb -s $serial install -r $newApk | Out-Null
adb -s $serial shell am start -n com.irl.app/.DefaultLauncher | Out-Null
[void](WaitForNode "^Today$|^Home$" 14)
[void](TapWait "^Tasks$" 6 1200)
$upXml = DumpUi
$keepFound = (FindNode $upXml "KeepData") -ne $null
$skippedOk = (FindNode $upXml "What should I call you") -eq $null
"KeepData survived upgrade: $keepFound; onboarding skipped preserved: $skippedOk" | Out-File (Join-Path $outDir "upgrade-check.txt") -Encoding utf8
Write-Host "Upgrade KeepData=$keepFound Onboarded=$skippedOk"

Write-Host "=== 2. Fresh install Visual + Functional Verification ==="
adb -s $serial uninstall com.irl.app | Out-Null
adb -s $serial install $newApk | Out-Null
adb -s $serial shell appops set com.irl.app GET_USAGE_STATS allow
adb -s $serial shell pm grant com.irl.app android.permission.POST_NOTIFICATIONS
adb -s $serial shell am start -a android.settings.SETTINGS | Out-Null
Start-Sleep -Seconds 3
adb -s $serial shell am start -n com.irl.app/.DefaultLauncher | Out-Null
[void](WaitForNode "What should I call you" 14)
# Tap Rio to verify interactive movement & speech bubble on onboarding
[void](TapWait "Rio mascot" 4)
Start-Sleep -Milliseconds 600
Capture "01-onboarding-rio.png"

# Advance to Step 2 Interests ("Make time for life.") and select Music + Outdoors
[void](TapWait "^Next$" 5)
[void](WaitForNode "Make time for life" 8)
[void](TapWait "^Music$" 4)
[void](TapWait "^Outdoors$" 4)
Start-Sleep -Milliseconds 500
Capture "02-onboarding-interests.png"

# Skip tutorial into Home
[void](TapWait "Skip tutorial" 4)
[void](WaitForNode "^Today$" 10)
Start-Sleep -Milliseconds 800
# Create one sample task so Tasks widget displays real active task, then return to Home
[void](TapWait "\+ Tasks" 4)
[void](TapWait "Task name" 4)
adb -s $serial shell input text "Walk"
[void](TapWait "^5 min$" 4)
[void](TapWait "^Start task$" 4)
Start-Sleep -Milliseconds 600
[void](TapWait "^Home$" 5 1200)
Start-Sleep -Milliseconds 600
Capture "03-home-glass-silver.png"

# Draggable dock lens: drag from Home (154,1496) -> Tasks (375,1496)
adb -s $serial shell input swipe 154 1496 375 1496 420
Start-Sleep -Seconds 1
Capture "04-after-dock-drag-tasks.png"

# Ranked tab -> check Hero emblem centerpiece, 0 progress without right dot, Lunar Silver chrome
[void](TapWait "^Ranked$" 5 1200)
Start-Sleep -Seconds 1
Capture "05-ranked-hero-progress.png"

# Square Share default check (no checkboxes, 1080x1080 default)
[void](TapWait "Share rank" 4)
Start-Sleep -Milliseconds 800
Capture "06-share-square.png"
[void](TapWait "^Close$" 4)

# Settings -> Testing
[void](TapWait "^Settings$" 4)
Start-Sleep -Milliseconds 700
adb -s $serial shell input swipe 360 1150 360 550 350
Start-Sleep -Milliseconds 500
[void](TapWait "^Testing$" 4)
Start-Sleep -Seconds 1
Capture "07-settings-testing.png"

# Clean gfxinfo & meminfo sweep without uiautomator dump
[void](TapWait "^Back$" 4)
[void](TapWait "^Back$" 4)
[void](TapWait "^Home$" 5 1200)
Start-Sleep -Milliseconds 600
adb -s $serial shell dumpsys gfxinfo com.irl.app reset | Out-Null
adb -s $serial shell input tap 360 1496
Start-Sleep -Milliseconds 500
adb -s $serial shell input tap 567 1496
Start-Sleep -Milliseconds 500
adb -s $serial shell input tap 154 1496
Start-Sleep -Milliseconds 500
adb -s $serial shell input swipe 360 1100 360 450 350
Start-Sleep -Milliseconds 500
adb -s $serial shell dumpsys gfxinfo com.irl.app > (Join-Path $outDir "gfxinfo-v2.txt")
adb -s $serial shell dumpsys meminfo com.irl.app > (Join-Path $outDir "meminfo-v2.txt")
adb -s $serial logcat -d -t 250 *:E > (Join-Path $outDir "logcat-v2-errors.txt")

# Launcher3 widget picker: verify only 2 widgets ("Screen time today" & "Tasks")
adb -s $serial shell input keyevent KEYCODE_HOME | Out-Null
Start-Sleep -Seconds 1
adb -s $serial shell input swipe 360 800 360 800 1200 | Out-Null
Start-Sleep -Seconds 1
[void](TapWait "Widgets" 5)
Start-Sleep -Seconds 1
for ($k=0; $k -lt 6; $k++) {
    $wXml = DumpUi
    if ((FindNode $wXml "^IRL$") -ne $null) { break }
    adb -s $serial shell input swipe 360 1100 360 450 350
    Start-Sleep -Milliseconds 500
}
[void](TapWait "^IRL$" 4)
Start-Sleep -Milliseconds 700
adb -s $serial shell input swipe 360 1100 360 450 350
Start-Sleep -Seconds 1
Capture "08-widgets-picker.png"
# Place Tasks widget onto Launcher3 home screen if preview is visible
$tasksWidget = WaitForNode "Tasks" 3
if ($tasksWidget -ne $null) {
    adb -s $serial shell input swipe $tasksWidget.x $tasksWidget.y 360 420 900
    Start-Sleep -Seconds 1
    Capture "09-widgets-placed.png"
}
adb -s $serial shell dumpsys appwidget | Out-File (Join-Path $outDir "appwidget-v2.txt") -Encoding utf8
Write-Host "=== Done ==="
