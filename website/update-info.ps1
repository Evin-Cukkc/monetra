# Membuat/memperbarui website\apk-info.json (versi, ukuran, SHA-256) dari website\Monetra.apk
param([string]$Version = "2.0.0")
$apk = Join-Path $PSScriptRoot "Monetra.apk"
if (-not (Test-Path $apk)) { Write-Host "Monetra.apk belum ada di folder website." -ForegroundColor Red; return }
$f = Get-Item $apk
$data = [ordered]@{
    version = $Version
    sizeMB  = [math]::Round($f.Length / 1MB, 1)
    sha256  = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLower()
    updated = (Get-Date -Format "yyyy-MM-dd")
}
[System.IO.File]::WriteAllText((Join-Path $PSScriptRoot "apk-info.json"), ($data | ConvertTo-Json), (New-Object System.Text.UTF8Encoding $false))
Write-Host "apk-info.json diperbarui: $($data.sizeMB) MB, v$Version" -ForegroundColor Green