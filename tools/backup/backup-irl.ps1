param(
    [Parameter(Mandatory = $true)]
    [string]$Destination
)

$ErrorActionPreference = "Stop"

# This script lives in tools/backup/, so the project root is two levels up.
$projectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot "../..")).Path
$destinationPath = [System.IO.Path]::GetFullPath($Destination)
$projectPrefix = $projectRoot.TrimEnd([System.IO.Path]::DirectorySeparatorChar) +
    [System.IO.Path]::DirectorySeparatorChar

if ($destinationPath.StartsWith($projectPrefix, [System.StringComparison]::OrdinalIgnoreCase)) {
    throw "Choose a backup destination outside the project folder."
}

New-Item -ItemType Directory -Path $destinationPath -Force | Out-Null
$date = Get-Date -Format "yyyy-MM-dd-HHmm"
$archivePath = Join-Path $destinationPath "IRL-backup-$date.zip"

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive = [System.IO.Compression.ZipFile]::Open(
    $archivePath,
    [System.IO.Compression.ZipArchiveMode]::Create
)

try {
    Get-ChildItem -LiteralPath $projectRoot -File -Recurse -Force |
        Where-Object {
            $relativePath = [System.IO.Path]::GetRelativePath($projectRoot, $_.FullName)
            $parts = $relativePath -split '[\\/]'
            $parts -notcontains ".git" -and
            $parts -notcontains ".gradle" -and
            $parts -notcontains ".kotlin" -and
            $parts -notcontains "build" -and
            $_.Name -notlike "IRL-backup-*.zip" -and
            $_.Name -ne "local.properties" -and
            $_.Extension -notin @(".jks", ".keystore", ".p12")
        } |
        ForEach-Object {
            $relativePath = [System.IO.Path]::GetRelativePath($projectRoot, $_.FullName)
            $entryPath = $relativePath.Replace([System.IO.Path]::DirectorySeparatorChar, "/")
            [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $archive,
                $_.FullName,
                $entryPath,
                [System.IO.Compression.CompressionLevel]::Optimal
            ) | Out-Null
        }
}
finally {
    $archive.Dispose()
}

$hash = (Get-FileHash -LiteralPath $archivePath -Algorithm SHA256).Hash
Write-Output "Created $archivePath"
Write-Output "SHA-256 $hash"
