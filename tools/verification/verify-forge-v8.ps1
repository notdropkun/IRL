$ErrorActionPreference = "Continue"
$serial = "emulator-5554"
$apk = "C:\Users\Teseract\OneDrive\Documents\IRL\app\build\outputs\apk\debug\app-debug.apk"
$outDir = "C:\Users\Teseract\OneDrive\Documents\IRL\artifacts\verification\irl-2.0-polish"
New-Item -ItemType Directory -Force $outDir | Out-Null

function Capture($name) {
    $remote = "/sdcard/irl_f_cap.png"
    $local = Join-Path $outDir $name
    adb -s $serial shell screencap -p $remote 2>$null | Out-Null
    adb -s $serial pull $remote $local 2>$null | Out-Null
    adb -s $serial shell rm -f $remote 2>$null | Out-Null
    if (Test-Path $local) {
        Write-Host "Captured $name ($((Get-Item $local).Length) B)"
    }
}

function DumpUi {
    $localXml = Join-Path $outDir "_forge_ui.xml"
    for ($attempt = 1; $attempt -le 10; $attempt++) {
        adb -s $serial shell rm -f /sdcard/irl_f_ui.xml 2>$null | Out-Null
        $out = adb -s $serial shell uiautomator dump --compressed /sdcard/irl_f_ui.xml 2>&1
        if ($LASTEXITCODE -eq 0 -and ($out -match "dumped to")) {
            adb -s $serial pull /sdcard/irl_f_ui.xml $localXml 2>$null | Out-Null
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
        Start-Sleep -Milliseconds 350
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
        Start-Sleep -Milliseconds 400
    }
    return $null
}

function TapWait($pattern, $retries = 8, $minY = 0) {
    $hit = WaitForNode $pattern $retries $minY
    if ($hit -ne $null) {
        adb -s $serial shell input tap $hit.x $hit.y | Out-Null
        Start-Sleep -Milliseconds 600
        Write-Host "Tapped [$pattern] at ($($hit.x),$($hit.y))"
        return $true
    }
    Write-Host "MISS [$pattern]"
    return $false
}

Write-Host "=== Installing R8 Creator APK ==="
adb -s $serial uninstall com.irl.app 2>$null | Out-Null
adb -s $serial install $apk | Out-Null
adb -s $serial shell appops set com.irl.app GET_USAGE_STATS allow
adb -s $serial shell pm grant com.irl.app android.permission.POST_NOTIFICATIONS
Start-Sleep -Seconds 2
adb -s $serial logcat -c
adb -s $serial shell am start -W -n com.irl.app/.DefaultLauncher | Out-Null

[void](WaitForNode "Skip tutorial" 16)
[void](TapWait "Skip tutorial" 8)
[void](WaitForNode "^Today$" 12)
[void](TapWait "^Settings$" 8)
Start-Sleep -Milliseconds 500
adb -s $serial shell input swipe 360 1150 360 550 350
Start-Sleep -Milliseconds 400
[void](TapWait "^Testing$" 8)
Start-Sleep -Milliseconds 600
adb -s $serial shell input swipe 360 1050 360 650 350
Start-Sleep -Milliseconds 400

$results = New-Object System.Collections.Generic.List[string]

$launchBtn = WaitForNode "^Launch Bronze" 10
if ($launchBtn -eq $null) {
    Write-Host "ERROR: Launch Bronze button not found"
    exit 2
}

Write-Host "=== Recording Bronze -> Silver uninterrupted (11s) ==="
adb -s $serial shell rm -f /sdcard/forge_bs.mp4 2>$null | Out-Null
$recProc = Start-Process -FilePath "adb" -ArgumentList @("-s",$serial,"shell","screenrecord","--time-limit","11","/sdcard/forge_bs.mp4") -NoNewWindow -PassThru
Start-Sleep -Milliseconds 500
adb -s $serial shell input tap $launchBtn.x $launchBtn.y
Start-Sleep -Milliseconds 10800
if (-not $recProc.HasExited) { $recProc.WaitForExit(4000) | Out-Null }
$bsMp4 = Join-Path $outDir "forge-bronze-silver.mp4"
adb -s $serial pull /sdcard/forge_bs.mp4 $bsMp4 2>$null | Out-Null
adb -s $serial shell rm -f /sdcard/forge_bs.mp4 2>$null | Out-Null
Write-Host "Pulled forge-bronze-silver.mp4 ($((Get-Item $bsMp4).Length) B)"

# Verify settled inspection + 3D drag + tap ripple + Continue
$cont = WaitForNode "^Continue$" 10
$results.Add("Pair 1 [Launch Bronze -> Silver]: Continue=$($cont -ne $null)")
# Drag 3D model and tap for ripple
adb -s $serial shell input swipe 220 680 500 680 350
Start-Sleep -Milliseconds 450
Capture "forge-07-settled-inspect.png"
[void](TapWait "^Continue$" 6)
Start-Sleep -Milliseconds 500

# Extract key phase frames from forge-bronze-silver.mp4 using ffmpeg
# Launch tap happens at ~0.50s of recording; phases:
# 0.00-1.10s levitate (~1.05s rec)
# 1.10-3.15s melt (early ~1.75s, mid ~2.35s, bottom ~2.95s, empty suspense ~3.45s rec)
# 3.15-4.85s rise (early ~4.00s, reconstruct ~4.75s rec)
# 4.85-6.35s source hold (~6.00s rec)
# 6.35-7.75s edge-first plate (~7.50s rec)
# 7.75-8.60s sweep + BlurText (~8.65s rec)
$frames = @(
    @{ ts = "00:00:01.050"; name = "forge-01-levitate.png" },
    @{ ts = "00:00:01.750"; name = "forge-02a-melt-early.png" },
    @{ ts = "00:00:02.350"; name = "forge-02-melt.png" },
    @{ ts = "00:00:02.950"; name = "forge-02b-melt-bottom.png" },
    @{ ts = "00:00:03.480"; name = "forge-02c-empty-suspense.png" },
    @{ ts = "00:00:04.050"; name = "forge-03a-rise-early.png" },
    @{ ts = "00:00:04.800"; name = "forge-03-reconstruct.png" },
    @{ ts = "00:00:06.050"; name = "forge-04-source-hold.png" },
    @{ ts = "00:00:07.500"; name = "forge-05-edge-plate.png" },
    @{ ts = "00:00:08.650"; name = "forge-06-sweep-blurtext.png" }
)
foreach ($f in $frames) {
    $dst = Join-Path $outDir $f.name
    & ffmpeg -y -ss $f.ts -i $bsMp4 -frames:v 1 -q:v 2 $dst 2>$null
    if (Test-Path $dst) {
        Write-Host "Extracted $($f.name) ($((Get-Item $dst).Length) B)"
    }
}

# Verify remaining 6 adjacent rank transitions (including Silver -> Gold mp4)
$pairs = @(
    @{ idx = 2; pattern = "^Launch Silver" },
    @{ idx = 3; pattern = "^Launch Gold" },
    @{ idx = 4; pattern = "^Launch Platinum" },
    @{ idx = 5; pattern = "^Launch Diamond" },
    @{ idx = 6; pattern = "^Launch Ascendant" },
    @{ idx = 7; pattern = "^Launch Immortal" }
)

foreach ($p in $pairs) {
    [void](TapWait "^Next pair$" 6)
    Start-Sleep -Milliseconds 350
    $btn = WaitForNode $p.pattern 8
    if ($btn -eq $null) {
        $results.Add("Pair $($p.idx) [$($p.pattern)]: LAUNCH_BUTTON_MISSING")
        continue
    }
    if ($p.idx -eq 2) {
        adb -s $serial shell rm -f /sdcard/forge_sg.mp4 2>$null | Out-Null
        $sgRec = Start-Process -FilePath "adb" -ArgumentList @("-s",$serial,"shell","screenrecord","--time-limit","11","/sdcard/forge_sg.mp4") -NoNewWindow -PassThru
        Start-Sleep -Milliseconds 400
        adb -s $serial shell input tap $btn.x $btn.y
        Start-Sleep -Milliseconds 10500
        if (-not $sgRec.HasExited) { $sgRec.WaitForExit(4000) | Out-Null }
        $sgMp4 = Join-Path $outDir "forge-silver-gold.mp4"
        adb -s $serial pull /sdcard/forge_sg.mp4 $sgMp4 2>$null | Out-Null
        adb -s $serial shell rm -f /sdcard/forge_sg.mp4 2>$null | Out-Null
        Write-Host "Pulled forge-silver-gold.mp4 ($((Get-Item $sgMp4).Length) B)"
    } else {
        adb -s $serial shell input tap $btn.x $btn.y
        Start-Sleep -Milliseconds 9500
    }
    $c = WaitForNode "^Continue$" 10
    $results.Add("Pair $($p.idx) [$($p.pattern -replace '\^','')]: Continue=$($c -ne $null)")
    Capture "forge-pair-$($p.idx).png"
    [void](TapWait "^Continue$" 6)
    Start-Sleep -Milliseconds 400
}

$results | Out-File (Join-Path $outDir "forge-7pairs.txt") -Encoding utf8
adb -s $serial logcat -d -t 400 *:E | Out-File (Join-Path $outDir "forge-logcat-errors.txt") -Encoding utf8
Write-Host "=== 7-pair results ==="
$results | ForEach-Object { Write-Host $_ }
