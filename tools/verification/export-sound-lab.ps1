$ErrorActionPreference = "Stop"
$outDir = "C:\Users\Teseract\OneDrive\Documents\IRL\assets\sound-lab\exports"
New-Item -ItemType Directory -Force $outDir | Out-Null

$s = "soundlab-export"
agent-browser --session $s --download-path $outDir open https://www.reactbits.dev/tools/sound-lab
agent-browser --session $s wait --load networkidle
agent-browser --session $s find role button click --name "Close announcement"
agent-browser --session $s wait 400

$presets = @("Felt", "Popover", "Clasp", "Unclasp", "Breeze", "Chime", "Upgrade", "Lantern", "Banner")

foreach ($name in $presets) {
    Write-Host "=== Exporting $name ==="
    agent-browser --session $s find role button click --name "Interface 100" 2>$null | Out-Null
    agent-browser --session $s find placeholder "Search sounds" fill $name
    agent-browser --session $s wait 300
    $clicked = $false
    try {
        agent-browser --session $s eval "(() => { const btns = Array.from(document.querySelectorAll('button')); const b = btns.find(x => x.textContent && x.textContent.trim().startsWith('$name')); if (!b) throw new Error('missing'); b.click(); return b.textContent.trim(); })()"
        $clicked = $true
    } catch {
        $clicked = $false
    }
    if (-not $clicked) {
        agent-browser --session $s find role button click --name "Video 100"
        agent-browser --session $s wait 300
        agent-browser --session $s find placeholder "Search sounds" fill $name
        agent-browser --session $s wait 300
        agent-browser --session $s eval "(() => { const btns = Array.from(document.querySelectorAll('button')); const b = btns.find(x => x.textContent && x.textContent.trim().startsWith('$name')); if (!b) throw new Error('missing in Video too: $name'); b.click(); return b.textContent.trim(); })()"
    }
    agent-browser --session $s wait 300
    agent-browser --session $s find role button click --name "Export"
    agent-browser --session $s wait 300
    agent-browser --session $s find role button click --name "Audio"
    agent-browser --session $s wait 300
    agent-browser --session $s find role button click --name "WAV"
    agent-browser --session $s find role button click --name "16-bit"
    agent-browser --session $s find role button click --name "48k"
    agent-browser --session $s find role button click --name "Stereo"
    agent-browser --session $s wait 200
    agent-browser --session $s find role button click --name "Download"
    agent-browser --session $s wait 900
    agent-browser --session $s find role button click --name "Close"
    agent-browser --session $s wait 250
}

agent-browser --session $s close
Get-ChildItem $outDir | Select-Object Name, Length
