param([Parameter(Mandatory)][ValidateSet(2,4)][int]$Cores, [ValidateRange(1,3)][int]$Runs=3)
$ErrorActionPreference='Stop'
$sdk='C:/Users/Teseract/AppData/Local/Android/Sdk'
$adb="$sdk/platform-tools/adb.exe"
$serial='emulator-5556'
$avd='IRL_API_34'
$evidence=(Resolve-Path "$PSScriptRoot/../../artifacts/verification/premium-recovery").Path
& $adb start-server
if ((& $adb -s $serial get-state 2>$null) -eq 'device') {throw 'The test emulator is already running'}
$options=@('-avd',$avd,'-read-only','-port','5556','-no-snapshot','-gpu','host','-feature','-Vulkan','-no-boot-anim','-no-window','-cores',"$Cores",'-memory','1536')
$proc=Start-Process -FilePath "$sdk/emulator/emulator.exe" -ArgumentList $options -WindowStyle Hidden -RedirectStandardOutput "$evidence/api34-vcpu-$Cores.log" -RedirectStandardError "$evidence/api34-vcpu-$Cores-error.log" -PassThru
try {
    $ready=$false
    for($i=0;$i -lt 30;$i++) {
        if ((& $adb -s $serial shell getprop sys.boot_completed 2>$null) -eq '1') {
            $ready=$true
            break
        }
        Start-Sleep -Seconds 2
    }
    if (-not $ready -or (& $adb -s $serial emu avd name) -notcontains $avd) {throw 'Test AVD did not boot'}
    & $adb -s $serial install -r "$PSScriptRoot/../../artifacts/historical/apks/IRL-2.0-Mascot-Creator.apk"
    if ($LASTEXITCODE) {throw 'Creator installation failed'}
    & $adb -s $serial shell 'input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard; monkey -p com.irl.app -c android.intent.category.LAUNCHER 1; sleep 2; input tap 560 124'
    if ($LASTEXITCODE) {throw 'Creator launch failed'}
    Start-Sleep -Seconds 15
    & {
        & $adb -s $serial shell 'wm size; wm density; getprop init.svc.console; grep -c ^processor /proc/cpuinfo'
        & $adb -s $serial shell dumpsys SurfaceFlinger | Select-String 'GLES:'
        & $adb -s $serial shell 'dumpsys window' | Select-String 'mCurrentFocus'
    } | Tee-Object -FilePath "$evidence/gfx-vcpu-$Cores-settings.log"
    for ($run=1;$run -le $Runs;$run++) {
        & "$PSScriptRoot/Measure-IrlDock.ps1" -Label "vcpu-$Cores-$run"
        Get-Content "$evidence/gfx-profile-vcpu-$Cores-$run.log" | Select-String 'Total frames rendered:|Janky frames:|95th percentile:'
    }
} finally {
    if ((& $adb -s $serial emu avd name 2>$null) -contains $avd) { & $adb -s $serial emu kill }
}
