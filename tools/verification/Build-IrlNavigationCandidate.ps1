param([Parameter(Mandatory)][string]$GestureAvdRoot, [switch]$VerifyOnly)

$sdk = 'C:/Users/Teseract/AppData/Local/Android/Sdk'
$adb = "$sdk/platform-tools/adb.exe"
$evidence = (Resolve-Path 'artifacts/verification/premium-recovery').Path
$avdName = 'IRL_GESTURES_API_34'
if (-not (Test-Path -LiteralPath (Join-Path $GestureAvdRoot "$avdName.ini"))) { throw 'Temporary gesture profile missing.' }
if ((& $adb -s emulator-5556 emu avd name) -contains $avdName) { & $adb -s emulator-5556 emu kill }

$candidate = 'artifacts/historical/apks/IRL-2.0-Navigation-Creator.apk'
if (-not $VerifyOnly) {
    .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest -PirlOptimizedCreator=true -I tools/gradle/premium-lint.init.gradle `
        '-Dlint.use.fir.uast=false' --offline --console=plain --max-workers=1 '-Dorg.gradle.jvmargs=-Xmx2000m -Dfile.encoding=UTF-8' 2>&1 |
        Tee-Object -FilePath "$evidence/navigation-optimized-build.log"
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    $built = 'app/build/outputs/apk/debug/app-debug.apk'
    & "$sdk/build-tools/36.0.0/apksigner.bat" verify --verbose $built | Tee-Object -FilePath "$evidence/navigation-optimized-signature.log"
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    Copy-Item -LiteralPath $built -Destination $candidate
    $hash = (Get-FileHash -LiteralPath $candidate -Algorithm SHA256).Hash
    if ($hash -ne (Get-FileHash -LiteralPath $built -Algorithm SHA256).Hash) { throw 'Creator APK copy did not match the verified build.' }
    $hash | Tee-Object -FilePath "$evidence/navigation-optimized-sha256.txt"
}
$expectedHash = (Get-Content "$evidence/navigation-optimized-sha256.txt").Trim()
if ((Get-FileHash -LiteralPath $candidate -Algorithm SHA256).Hash -ne $expectedHash) { throw 'Creator APK does not match its recorded checksum.' }

for ($attempt = 0; $attempt -lt 15; $attempt++) {
    if (-not ((& $adb devices) -match '^emulator-5556\s')) { break }
    Start-Sleep -Seconds 1
}
if ((& $adb devices) -match '^emulator-5556\s') { throw 'Gesture AVD port occupied.' }
$freshData = Join-Path $GestureAvdRoot "first-run-$([guid]::NewGuid().ToString('N')).img"
$previousAvdPath = $env:ANDROID_AVD_HOME
try {
    $env:ANDROID_AVD_HOME = $GestureAvdRoot
    $options = @('-avd',$avdName,'-data',$freshData,'-port','5556','-no-snapshot','-gpu','host','-feature','-Vulkan',
        '-no-boot-anim','-no-window','-cores','2','-memory','1536')
    Start-Process -FilePath "$sdk/emulator/emulator.exe" -ArgumentList $options -WindowStyle Hidden `
        -RedirectStandardOutput "$evidence/api34-navigation-optimized-emulator.log" `
        -RedirectStandardError "$evidence/api34-navigation-optimized-emulator-error.log" -PassThru | Select-Object Id
} finally {
    $env:ANDROID_AVD_HOME = $previousAvdPath
}
$ready = $false
for ($attempt = 0; $attempt -lt 50; $attempt++) {
    if ((& $adb -s emulator-5556 shell getprop sys.boot_completed 2>$null) -contains '1') { $ready = $true; break }
    Start-Sleep -Seconds 2
}
if (-not $ready -or (& $adb -s emulator-5556 emu avd name) -notcontains $avdName) { throw 'The fresh gesture AVD did not boot.' }
& $adb -s emulator-5556 shell cmd overlay enable-exclusive --category --user 0 com.android.internal.systemui.navbar.gestural
if ($LASTEXITCODE) { exit $LASTEXITCODE }
for ($attempt = 0; $attempt -lt 15; $attempt++) {
    if ((& $adb -s emulator-5556 shell settings get secure navigation_mode) -contains '2') { break }
    Start-Sleep -Seconds 2
}
& $adb -s emulator-5556 install -r $candidate
if ($LASTEXITCODE) { exit $LASTEXITCODE }

& {
    . (Join-Path $PSScriptRoot 'Test-IrlGestureNavigation.ps1') -HelpersOnly
    Open-GestureIrl
    Start-Sleep -Seconds 3
    Press-GestureLabel 'Skip tutorial'
    Start-Sleep -Milliseconds 550
    Save-GestureShot 'final-skip-caption'
    $ui = Read-GestureUi
    if (-not (Get-GestureLabel $ui 'Screen time today')) { throw 'Home did not open after skipping onboarding.' }
    'Captured first-run Home for visual inspection with gesture navigation enabled'
    $rankedTap = Get-DockTap $ui 'Ranked'
    & $adb -s $serial shell "input tap $rankedTap; sleep .65"
    if (-not (Get-GestureLabel (Read-GestureUi) 'Your rank')) { throw 'Ranked did not open.' }
    & $adb -s $serial shell 'input swipe 4 690 245 690 300; sleep .7'
    if (-not (Get-GestureLabel (Read-GestureUi) 'Screen time today')) { throw 'Back did not return to IRL Home.' }
    'PASS the verified signed APK opens Ranked and returns to Home with Android edge Back'
} 2>&1 | Tee-Object -FilePath "$evidence/navigation-optimized-ui.log"
