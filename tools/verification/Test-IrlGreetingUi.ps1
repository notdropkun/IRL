param([switch]$ContinueFromHome)

$adb = 'C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$serial = 'emulator-5556'
$evidence = Join-Path $PSScriptRoot '../../artifacts/verification/premium-recovery'
if ((& $adb -s $serial emu avd name) -notcontains 'IRL_API_34') { throw 'Dedicated test AVD unavailable.' }
$catalogue = (Get-Content (Join-Path $PSScriptRoot '../mascot/dialogue.json') -Raw | ConvertFrom-Json).dialogue
$allGreetings = @($catalogue | Where-Object id -Match '^return_(morning|afternoon|evening|night)_[ab]$')

function Read-IrlGreetingUi {
    $path = '/sdcard/irl-greeting-ui.xml'
    & $adb -s $serial shell uiautomator dump $path | Out-Null
    if ($LASTEXITCODE) { throw 'UI hierarchy capture failed.' }
    [xml]((& $adb -s $serial shell cat $path | Out-String).Trim())
}

function Press-IrlGreetingText([string]$Label) {
    $node = (Read-IrlGreetingUi).SelectSingleNode("//node[@text='$Label' or @content-desc='$Label']")
    if (-not $node -or $node.bounds -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { throw "Control unavailable: $Label" }
    $x = [int](([int]$Matches[1]+[int]$Matches[3])/2)
    $y = [int](([int]$Matches[2]+[int]$Matches[4])/2)
    & $adb -s $serial shell "input tap $x $y; sleep .5"
}

function Find-IrlGreeting($Ui) {
    $renderedText = @($Ui.SelectNodes('//node[@package="com.irl.app" and @text!=""]') | ForEach-Object { $_.text })
    $allGreetings | Where-Object { $renderedText -contains $_.subtitle } | Select-Object -First 1
}

if (-not $ContinueFromHome) {
    & $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
    Start-Sleep -Seconds 4
    Press-IrlGreetingText 'Skip tutorial'
    Start-Sleep -Seconds 1
}
Press-IrlGreetingText 'Settings'
Press-IrlGreetingText 'Appearance'
Press-IrlGreetingText 'Mascot voice'
$ui = Read-IrlGreetingUi
if (-not $ui.SelectSingleNode('//node[@text="Mascot voice"]/ancestor-or-self::node[@checkable="true" and @checked="false"]')) {
    throw 'Voice mute did not turn on.'
}

& $adb -s $serial shell 'input tap 282 1495; sleep .45; input tap 125 1495; sleep .65'
$ui = Read-IrlGreetingUi
if (-not $ui.SelectSingleNode('//node[@text="Today"]') -or (Find-IrlGreeting $ui)) { throw 'A tab change triggered a greeting.' }
'PASS tab changes in the first foreground session remain quiet'

& $adb -s $serial shell 'input keyevent 3; sleep .65'
& $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
Start-Sleep -Seconds 1
& $adb -s $serial shell screencap -p /data/local/tmp/irl-return-caption.png
& $adb -s $serial pull /data/local/tmp/irl-return-caption.png (Join-Path $evidence 'greeting-optimized-return.png')
$ui = Read-IrlGreetingUi
$greeting = Find-IrlGreeting $ui
$hour = [int](& $adb -s $serial shell date +%H)
$period = switch ($hour) { { $_ -in 5..11 } { 'morning' } { $_ -in 12..16 } { 'afternoon' } { $_ -in 17..21 } { 'evening' } default { 'night' } }
if (-not $greeting -or $greeting.id -notmatch "^return_${period}_[ab]$") { throw 'Resuming IRL did not show the expected caption with voice muted.' }
"PASS returning to IRL with voice muted shows a caption for $period"

& $adb -s $serial shell 'input tap 282 1495; sleep .45; input tap 125 1495; sleep .55'
if (Find-IrlGreeting (Read-IrlGreetingUi)) { throw 'A greeting replayed after tab switching.' }
& $adb -s $serial shell 'input keyevent 3; sleep .65'
& $adb -s $serial shell monkey -p com.irl.app -c android.intent.category.LAUNCHER 1 2>&1 | Out-Null
Start-Sleep -Seconds 1
if (Find-IrlGreeting (Read-IrlGreetingUi)) { throw 'The greeting replayed during cooldown.' }
'PASS tab changes dismiss the caption and the cooldown suppresses another greeting'
