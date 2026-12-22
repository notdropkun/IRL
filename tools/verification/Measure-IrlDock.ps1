param([ValidatePattern('^[a-z0-9-]+$')][string]$Label, [switch]$Trace)

$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$avd = & $adb -s $serial emu avd name
if ($avd -notcontains 'IRL_API_34') { throw 'Dedicated profiling AVD is unavailable.' }

$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
$sweep = 'input tap 280 1495; sleep .4; input tap 440 1495; sleep .4; input tap 595 1495; sleep .4; input tap 120 1495; sleep .4'
& $adb -s $serial shell $sweep
& $adb -s $serial shell $sweep
& $adb -s $serial shell dumpsys gfxinfo com.irl.app reset | Out-Null

if ($Trace) {
    $deviceTrace = "/data/misc/perfetto-traces/irl-dock-$Label.pftrace"
    Get-Content (Join-Path $PSScriptRoot 'irl-dock.pftxt') -Raw | & $adb -s $serial shell perfetto --background-wait --txt -c - -o $deviceTrace
    if ($LASTEXITCODE) { throw 'Unable to start Perfetto.' }
}

& $adb -s $serial shell "$sweep; $sweep; sleep .4"
if ($LASTEXITCODE) { throw 'Unable to inject the tab sweep.' }
& $adb -s $serial shell dumpsys gfxinfo com.irl.app framestats | Set-Content (Join-Path $evidence "gfx-profile-$Label.log")

if ($Trace) {
    Start-Sleep -Seconds 6
    & $adb -s $serial pull $deviceTrace (Join-Path $evidence "dock-$Label.pftrace")
    if ($LASTEXITCODE) { throw 'Unable to save the Perfetto trace.' }
}
