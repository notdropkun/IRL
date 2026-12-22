$adb='C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial='emulator-5556'
$evidence=(Resolve-Path artifacts/verification/premium-recovery).Path
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') {throw 'Dedicated test AVD unavailable'}
function Read-UpgradeUi {
    $path='/sdcard/irl-upgrade-ui.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) {throw 'UI hierarchy capture failed'}
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}
function Find-UpgradeControl([string]$label) {
    (Read-UpgradeUi).SelectSingleNode("//node[@text='$label' or @content-desc='$label']")
}
function Tap-UpgradeNode($node,[string]$label) {
    if (-not $node -or $node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {throw "Control unavailable: $label"}
    $x=[int](([int]$Matches[1]+[int]$Matches[3])/2)
    $y=[int](([int]$Matches[2]+[int]$Matches[4])/2)
    & $adb -s $serial shell "input tap $x $y; sleep .4"
}
function Press-UpgradeControl([string]$label) { Tap-UpgradeNode (Find-UpgradeControl $label) $label }
function Capture-UpgradeView([string]$name) {
    $remote="/data/local/tmp/irl-upgrade-$name.png"
    & $adb -s $serial shell screencap -p $remote
    & $adb -s $serial pull $remote (Join-Path $evidence "upgrade-$name.png")
    if ($LASTEXITCODE) {throw "Could not save screenshot $name"}
}
function Launch-UpgradeIrl {
    & $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
}
