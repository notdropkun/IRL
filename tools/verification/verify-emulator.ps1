$ErrorActionPreference = "Continue"
$serial = "emulator-5554"
$oldApk = "C:\Users\Teseract\OneDrive\Documents\IRL\artifacts\historical\apks\IRL-2.0-Mascot-Creator.apk"
$newApk = "C:\Users\Teseract\OneDrive\Documents\IRL\app\build\outputs\apk\debug\app-debug.apk"
$outDir = "C:\Users\Teseract\OneDrive\Documents\IRL\artifacts\verification\irl-2.0-t3"
New-Item -ItemType Directory -Force $outDir | Out-Null

function Capture($name) {
    $remote = "/sdcard/irl_cap.png"
    $local = Join-Path $outDir $name
    adb -s $serial shell screencap -p $remote 2>$null | Out-Null
    adb -s $serial pull $remote $local 2>$null | Out-Null
    adb -s $serial shell rm -f $remote 2>$null | Out-Null
    if (Test-Path $local) {
        Write-Host "Captured $name ($((Get-Item $local).Length) B)"
    } else {
        Write-Host "FAILED capture $name"
    }
}

function DumpUi {
    $localXml = Join-Path $outDir "_ui.xml"
    for ($attempt = 1; $attempt -le 10; $attempt++) {
        adb -s $serial shell rm -f /sdcard/irl_ui.xml 2>$null | Out-Null
        $out = adb -s $serial shell uiautomator dump --compressed /sdcard/irl_ui.xml 2>&1
        if ($LASTEXITCODE -eq 0 -and ($out -match "dumped to")) {
            adb -s $serial pull /sdcard/irl_ui.xml $localXml 2>$null | Out-Null
            if (Test-Path $localXml) {
                $raw = Get-Content $localXml -Raw
                if ($raw -and $raw.Contains("<hierarchy")) {
                    try {
                        $xml = [xml]$raw
                        if ($xml.SelectNodes("//node").Count -gt 0) {
                            return $xml
                        }
                    } catch {}
                }
            }
        }
        Start-Sleep -Milliseconds 500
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
                if ($cy -ge $minY) {
                    return @{ x = $cx; y = $cy; text = $text; desc = $desc }
                }
            }
        }
    }
    return $null
}

function WaitForNode($pattern, $retries = 10, $minY = 0) {
    for ($try = 1; $try -le $retries; $try++) {
        $xml = DumpUi
        $hit = FindNode $xml $pattern $minY
        if ($hit -ne $null) { return $hit }
        Start-Sleep -Milliseconds 500
    }
    return $null
}

function TapWait($pattern, $retries = 6, $minY = 0) {
    $hit = WaitForNode $pattern $retries $minY
    if ($hit -ne $null) {
        adb -s $serial shell input tap $hit.x $hit.y | Out-Null
        Start-Sleep -Milliseconds 800
        Write-Host "Tapped [$pattern] (minY=$minY) at ($($hit.x),$($hit.y))"
        return $true
    }
    Write-Host "MISS [$pattern] (minY=$minY)"
    return $false
}

Write-Host "=== 1. In-place upgrade verification (R01) ==="
adb -s $serial uninstall com.irl.app 2>$null | Out-Null
adb -s $serial install -r $oldApk
adb -s $serial shell appops set com.irl.app GET_USAGE_STATS allow
adb -s $serial shell pm grant com.irl.app android.permission.POST_NOTIFICATIONS
adb -s $serial shell am start -n com.irl.app/.DefaultLauncher
[void](WaitForNode "Skip tutorial|What should I call you" 12)
[void](TapWait "Skip tutorial")
Start-Sleep -Milliseconds 600
if (-not (TapWait "New task|Add task" 3)) {
    [void](TapWait "^Tasks$" 4 1200)
    [void](TapWait "Add task|New task" 4)
}
Start-Sleep -Milliseconds 500
[void](TapWait "Task name" 3)
adb -s $serial shell input text "UpgradeKeep"
Start-Sleep -Milliseconds 300
[void](TapWait "^5 min$")
[void](TapWait "^Start task$")
Start-Sleep -Seconds 1
adb -s $serial shell am force-stop com.irl.app

Write-Host "Upgrading in-place to new APK..."
adb -s $serial install -r $newApk
adb -s $serial shell am start -n com.irl.app/.DefaultLauncher
[void](WaitForNode "^Today$|^Home$" 12)
[void](TapWait "^Tasks$" 6 1200)
Start-Sleep -Seconds 1
$xmlUp = DumpUi
$upgradeFound = (FindNode $xmlUp "UpgradeKeep") -ne $null
$tutorialSkipped = (FindNode $xmlUp "What should I call you") -eq $null
"UpgradeKeep survived in-place upgrade: $upgradeFound; onboarding stayed skipped: $tutorialSkipped" | Out-File (Join-Path $outDir "upgrade-check.txt") -Encoding utf8
Write-Host "UpgradeKeep survived: $upgradeFound (onboarding stayed skipped: $tutorialSkipped)"

Write-Host "=== 2. Fresh install & UI verification ==="
adb -s $serial uninstall com.irl.app | Out-Null
adb -s $serial install $newApk
adb -s $serial shell appops set com.irl.app GET_USAGE_STATS allow
adb -s $serial shell pm grant com.irl.app android.permission.POST_NOTIFICATIONS
# Use Android Settings briefly so UsageStats records foreground usage
adb -s $serial shell am start -a android.settings.SETTINGS
Start-Sleep -Seconds 3
adb -s $serial shell am start -n com.irl.app/.DefaultLauncher
[void](WaitForNode "What should I call you" 12)
Start-Sleep -Milliseconds 700
Capture "01-onboarding.png"
[void](TapWait "Skip tutorial")
Start-Sleep -Seconds 1
Capture "02-home-caption.png"

# Scroll Home down to check 7-day chart & Moments & floating header refraction
adb -s $serial shell input swipe 360 1100 360 450 400
Start-Sleep -Seconds 1
Capture "03-home-scrolled.png"

# Open Tasks tab (dock bottom: minY=1200) & create a task
[void](TapWait "^Tasks$" 6 1200)
Start-Sleep -Seconds 1
[void](TapWait "Add task|New task" 5)
Start-Sleep -Milliseconds 600
Capture "04b-new-task-sheet.png"
[void](TapWait "Task name" 3)
adb -s $serial shell input text "ReadBook"
Start-Sleep -Milliseconds 300
[void](TapWait "^5 min$")
[void](TapWait "^Start task$")
Start-Sleep -Seconds 1
Capture "04-tasks.png"

# Open Ranked tab (dock bottom: minY=1200)
[void](TapWait "^Ranked$" 6 1200)
Start-Sleep -Seconds 1
Capture "05-ranked.png"

# Inspect 3D Rank Emblem (Gravity Forge 3D inspection mode)
[void](TapWait "Inspect .* emblem" 5)
Start-Sleep -Seconds 2
Capture "06-forge-3d.png"
adb -s $serial shell input swipe 220 700 500 620 450
Start-Sleep -Seconds 1
Capture "06b-forge-rotated.png"
[void](TapWait "^Continue$|^Close reveal$" 5)
Start-Sleep -Milliseconds 700

# Open Rank Share Preview
[void](TapWait "^Share rank$" 5)
Start-Sleep -Seconds 1
Capture "07-rank-share.png"
[void](TapWait "^Close$" 5)
Start-Sleep -Milliseconds 600

# Open Settings -> Ranks and unlocks -> expand FAQ
[void](TapWait "^Settings$" 5)
Start-Sleep -Seconds 1
[void](TapWait "Ranks and unlocks" 5)
Start-Sleep -Seconds 1
adb -s $serial shell input swipe 360 1150 360 350 400
Start-Sleep -Milliseconds 700
[void](TapWait "What counts as screen time" 5)
Start-Sleep -Milliseconds 700
Capture "08-settings-ranks-faq.png"

# Check Light (Soft Glass) mode from Settings -> then back twice to Ranked -> Home tab
[void](TapWait "^Back$" 5)
Start-Sleep -Milliseconds 500
[void](TapWait "Look and feel|Appearance" 5)
Start-Sleep -Milliseconds 600
if (TapWait "^Light$" 4) {
    Start-Sleep -Milliseconds 800
    [void](TapWait "^Back$" 4)
    [void](TapWait "^Back$" 4)
    [void](TapWait "^Home$" 5 1200)
    Start-Sleep -Seconds 1
    Capture "08b-home-light-soft-glass.png"
    # Restore Midnight Glass (Dark)
    [void](TapWait "^Settings$" 5)
    [void](TapWait "Look and feel|Appearance" 5)
    [void](TapWait "^Dark$" 4)
    [void](TapWait "^Back$" 4)
    [void](TapWait "^Back$" 4)
    [void](TapWait "^Home$" 5 1200)
    Start-Sleep -Milliseconds 600
}

# Frame pacing (P02) over a steady tab & scroll sweep
adb -s $serial shell dumpsys gfxinfo com.irl.app reset | Out-Null
[void](TapWait "^Tasks$" 5 1200)
[void](TapWait "^Ranked$" 5 1200)
[void](TapWait "^Home$" 5 1200)
adb -s $serial shell input swipe 360 1100 360 450 400
Start-Sleep -Milliseconds 600
adb -s $serial shell input swipe 360 450 360 1100 400
Start-Sleep -Seconds 1
adb -s $serial shell dumpsys gfxinfo com.irl.app > (Join-Path $outDir "gfxinfo.txt")
adb -s $serial shell dumpsys meminfo com.irl.app > (Join-Path $outDir "meminfo.txt")
adb -s $serial logcat -d -t 250 *:E > (Join-Path $outDir "logcat-errors.txt")

# Usage access revoked state check
adb -s $serial shell appops set com.irl.app GET_USAGE_STATS ignore
adb -s $serial shell am force-stop com.irl.app
adb -s $serial shell am start -n com.irl.app/.DefaultLauncher
[void](WaitForNode "Allow usage access|Usage access|Today" 12)
Start-Sleep -Milliseconds 600
Capture "11-usage-access-revoked.png"
adb -s $serial shell appops set com.irl.app GET_USAGE_STATS allow

# Launcher Widget Picker & placement check (U07)
adb -s $serial shell input keyevent KEYCODE_HOME
Start-Sleep -Seconds 1
adb -s $serial shell input swipe 360 800 360 800 1200
Start-Sleep -Seconds 1
[void](TapWait "Widgets" 5)
Start-Sleep -Seconds 1
for ($k=0; $k -lt 6; $k++) {
    $wXml = DumpUi
    if ((FindNode $wXml "^IRL$") -ne $null) { break }
    adb -s $serial shell input swipe 360 1100 360 500 350
    Start-Sleep -Milliseconds 600
}
[void](TapWait "^IRL$" 4)
Start-Sleep -Seconds 1
Capture "09-widget-picker.png"
adb -s $serial shell input swipe 360 1200 360 600 350
Start-Sleep -Milliseconds 800
Capture "10-widget-previews.png"
# Long-press drag the Daily screen time widget preview onto Launcher3 workspace
$wXml2 = DumpUi
$previewNode = $null
if ($wXml2 -ne $null) {
    foreach ($n in $wXml2.SelectNodes("//node")) {
        if ($n.GetAttribute("resource-id") -eq "com.android.launcher3:id/widget_preview_container") {
            $b = $n.GetAttribute("bounds")
            if ($b -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
                $previewNode = @{
                    x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
                    y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
                }
                break
            }
        }
    }
}
if ($previewNode -ne $null) {
    adb -s $serial shell input swipe $previewNode.x $previewNode.y 360 350 1400
    Start-Sleep -Seconds 2
    Capture "12-widget-placed.png"
}
adb -s $serial shell dumpsys appwidget > (Join-Path $outDir "appwidget-dump.txt")

Write-Host "=== Done ==="
