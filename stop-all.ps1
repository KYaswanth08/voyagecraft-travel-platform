# Stops every VoyageCraft service, whether started by start-all.ps1, deploy.ps1 or STS.
$stopped = 0
Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" |
    Where-Object { $_.CommandLine -match 'voyagecraft' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue; Write-Host "Stopped pid $($_.ProcessId)"; $stopped++ }
if ($stopped -eq 0) { Write-Host 'Nothing to stop.' }
Remove-Item (Join-Path $PSScriptRoot 'logs\pids.txt'), (Join-Path $PSScriptRoot 'deploy\logs\pids.txt') -ErrorAction SilentlyContinue
