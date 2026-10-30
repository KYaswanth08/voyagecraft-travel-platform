# Stops every process started by start-all.ps1.
$pids = Join-Path $PSScriptRoot 'logs\pids.txt'
if (-not (Test-Path $pids)) { Write-Host 'Nothing to stop.'; return }
Get-Content $pids | ForEach-Object {
    try { Stop-Process -Id ([int]$_) -Force -ErrorAction Stop; Write-Host "Stopped pid $_" } catch { }
}
Remove-Item $pids
