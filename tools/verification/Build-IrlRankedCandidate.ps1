$sdk = 'C:/Users/Teseract/AppData/Local/Android/Sdk'
$adb = "$sdk/platform-tools/adb.exe"
$evidence = (Resolve-Path 'artifacts/verification/premium-recovery').Path
if ((& $adb -s emulator-5556 emu avd name) -contains 'IRL_API_34') { & $adb -s emulator-5556 emu kill }

.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest -PirlOptimizedCreator=true -I tools/gradle/premium-lint.init.gradle `
    '-Dlint.use.fir.uast=false' --offline --console=plain --max-workers=1 '-Dorg.gradle.jvmargs=-Xmx2000m -Dfile.encoding=UTF-8' 2>&1 |
    Tee-Object -FilePath "$evidence/ranked-optimized-build.log"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$built = 'app/build/outputs/apk/debug/app-debug.apk'
$candidate = 'artifacts/historical/apks/IRL-2.0-Ranked-Creator.apk'
& "$sdk/build-tools/36.0.0/apksigner.bat" verify --verbose $built | Tee-Object -FilePath "$evidence/ranked-optimized-signature.log"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Copy-Item -LiteralPath $built -Destination $candidate
$hash = (Get-FileHash -LiteralPath $candidate -Algorithm SHA256).Hash
if ($hash -ne (Get-FileHash -LiteralPath $built -Algorithm SHA256).Hash) { throw 'APK copy hash mismatch.' }
$hash | Tee-Object -FilePath "$evidence/ranked-optimized-sha256.txt"

if ((& $adb devices) -match '^emulator-5556\s') { throw 'Test AVD port occupied.' }
$avdOptions = @('-avd','IRL_API_34','-read-only','-port','5556','-no-snapshot','-gpu','host','-feature','-Vulkan',
    '-no-boot-anim','-no-window','-cores','2','-memory','1536')
Start-Process -FilePath "$sdk/emulator/emulator.exe" -ArgumentList $avdOptions -WindowStyle Hidden `
    -RedirectStandardOutput "$evidence/api34-ranked-optimized-emulator.log" `
    -RedirectStandardError "$evidence/api34-ranked-optimized-emulator-error.log" -PassThru | Select-Object Id
$ready = $false
for ($attempt = 0; $attempt -lt 45; $attempt++) {
    if ((& $adb -s emulator-5556 shell getprop sys.boot_completed 2>$null) -contains '1') { $ready = $true; break }
    Start-Sleep -Seconds 2
}
if (-not $ready -or (& $adb -s emulator-5556 emu avd name) -notcontains 'IRL_API_34') {
    throw 'Dedicated Android 14 test AVD did not finish booting.'
}

& (Join-Path $PSScriptRoot 'Test-IrlRankedUi.ps1') -OptimizedApk $candidate 2>&1 |
    Tee-Object -FilePath "$evidence/ranked-optimized-ui.log"
if (-not (Select-String -LiteralPath "$evidence/ranked-optimized-ui.log" -SimpleMatch 'PASS the optimized APK reveals' -Quiet)) {
    exit 3
}
