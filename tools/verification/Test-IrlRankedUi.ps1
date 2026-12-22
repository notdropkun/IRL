param([Parameter(Mandatory)][string]$OptimizedApk)

$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Dedicated test AVD unavailable.' }

function Read-RankedUi {
    $path = '/sdcard/irl-ranked-ui.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'UI hierarchy capture failed.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Find-RankedText([string]$Text) {
    (Read-RankedUi).SelectSingleNode("//node[@text='$Text' or @content-desc='$Text']")
}

function Get-RankedTap([string]$Text) {
    $node = Find-RankedText $Text
    if (-not $node -or $node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Control unavailable: $Text" }
    $x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    "$x $y"
}

function Open-Irl {
    & $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
    Start-Sleep -Seconds 3
}

$ordinary = Join-Path $PSScriptRoot '../../artifacts/historical/apks/irl-ranked-ordinary.apk'
& $adb -s $serial install -r $ordinary
if ($LASTEXITCODE) { throw 'Could not install the ordinary fixture APK.' }
Open-Irl
$skip = Get-RankedTap 'Skip tutorial'
& $adb -s $serial shell "input tap $skip; sleep .7"
if (-not (Find-RankedText 'Ranked')) { throw 'Home did not load after onboarding.' }
python (Join-Path $PSScriptRoot 'seed_ranked_demo.py')
if ($LASTEXITCODE) { throw 'Could not prepare the dedicated emulator fixture.' }

& $adb -s $serial install -r $OptimizedApk
if ($LASTEXITCODE) { throw 'Could not install the optimized Creator APK.' }
Open-Irl
$tab = Get-RankedTap 'Ranked'
if (Find-RankedText 'Rank advanced') { throw 'Earned reward appeared on the wrong tab.' }
$movie = Join-Path $evidence 'ranked-reveal-optimized.webm'
& $adb -s $serial emu screenrecord start --fps 24 --bit-rate 1600000 --time-limit 12 $movie
Start-Sleep -Milliseconds 750
& $adb -s $serial shell "input tap $tab; sleep 1; screencap -p /data/local/tmp/irl-ranked-reveal.png"
$reveal = Read-RankedUi
foreach ($label in @('Rank advanced', 'Achievement unlocked', 'Steady Pace')) {
    if (-not $reveal.SelectSingleNode("//node[@text='$label']")) { throw "Reveal missing: $label" }
}
Start-Sleep -Seconds 5
& $adb -s $serial shell screencap -p /data/local/tmp/irl-ranked-settled.png
& $adb -s $serial emu screenrecord stop
foreach ($state in @('reveal','settled')) {
    & $adb -s $serial pull "/data/local/tmp/irl-ranked-$state.png" (Join-Path $evidence "ranked-$state-optimized.png")
    if ($LASTEXITCODE) { throw "Could not retrieve Ranked screenshot: $state" }
}
if (Find-RankedText 'Rank advanced') { throw 'Transient reward reveal did not clear.' }
if (-not (Find-RankedText 'Silver')) { throw 'Silver rank missing after the reveal.' }
$homeTap = Get-RankedTap 'Home'
& $adb -s $serial shell "input tap $homeTap; sleep .65"
if ($LASTEXITCODE -or (Find-RankedText 'Your rank')) { throw 'Could not return to Home after the reveal.' }
& $adb -s $serial shell "input tap $tab; sleep .65"
if ($LASTEXITCODE -or -not (Find-RankedText 'Silver')) { throw 'Could not return to Ranked after the reveal.' }
if (Find-RankedText 'Achievement unlocked') { throw 'The reveal replayed on tab return.' }
& $adb -s $serial shell am force-stop com.irl.app
Open-Irl
& $adb -s $serial shell "input tap $tab; sleep .65"
$restarted = Read-RankedUi
if ($restarted.SelectSingleNode('//node[@text="Achievement unlocked"]') -or
    -not $restarted.SelectSingleNode('//node[@text="Silver"]')) { throw 'The rank or acknowledgement did not persist across restart.' }
'PASS the optimized APK reveals Silver and Steady Pace, then keeps the rank without replaying the reveal after restart'
