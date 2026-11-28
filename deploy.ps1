# Builds every service, packages the runnable jars into .\deploy and starts the whole platform from there.
# Usage:  powershell -ExecutionPolicy Bypass -File .\deploy.ps1 [-SkipTests]
param([switch]$SkipTests)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$dist = Join-Path $root 'deploy'
$logs = Join-Path $dist 'logs'

# Locate a JDK: JAVA_HOME, then PyCharm's bundled runtime, then java on PATH.
$java = $null
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\java.exe")) { $java = "$env:JAVA_HOME\bin\java.exe" }
if (-not $java) {
    $java = Get-ChildItem 'C:\Program Files\JetBrains' -Directory -ErrorAction SilentlyContinue |
            ForEach-Object { Join-Path $_.FullName 'jbr\bin\java.exe' } | Where-Object { Test-Path $_ } | Select-Object -First 1
}
if (-not $java) { $cmd = Get-Command java -ErrorAction SilentlyContinue; if ($cmd) { $java = $cmd.Source } }
if (-not $java) { throw 'No Java found. Install JDK 17+ or set JAVA_HOME.' }

Write-Host '1/4  Stopping any running VoyageCraft services...'
Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" |
    Where-Object { $_.CommandLine -match 'voyagecraft' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep 2

Write-Host '2/4  Building and testing all modules...'
$env:JAVA_HOME = Split-Path (Split-Path $java)
$mvn = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists" -Recurse -Filter mvn.cmd -ErrorAction SilentlyContinue | Select-Object -First 1
$mvnPath = if ($mvn) { $mvn.FullName } else { (Get-Command mvn -ErrorAction Stop).Source }
$mvnArgs = @('-B', '-q', '-f', "$root\pom.xml", 'clean', 'package')
if ($SkipTests) { $mvnArgs += '-DskipTests' }
& $mvnPath @mvnArgs
if ($LASTEXITCODE -ne 0) { throw 'Build or tests failed - nothing was deployed.' }

Write-Host '3/4  Packaging jars into deploy\ ...'
$modules = 'eureka-server', 'auth-service', 'payment-service', 'package-service', 'booking-service', 'api-gateway'
New-Item -ItemType Directory -Force $dist, $logs | Out-Null
foreach ($m in $modules) { Copy-Item "$root\$m\target\$m-1.0.0.jar" "$dist\$m.jar" -Force }

Write-Host '4/4  Starting the platform from deploy\ ...'
Remove-Item "$logs\pids.txt" -ErrorAction SilentlyContinue
function Start-Svc([string]$module, [int]$port, [string]$name = $module) {
    $p = Start-Process -FilePath $java -ArgumentList @("-Dserver.port=$port", '-jar', "`"$dist\$module.jar`"") `
         -RedirectStandardOutput "$logs\$name.log" -RedirectStandardError "$logs\$name.err.log" `
         -WindowStyle Hidden -PassThru
    Add-Content "$logs\pids.txt" $p.Id
}
function Wait-Port([int]$port, [int]$seconds = 120) {
    $deadline = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $deadline) {
        try { $c = New-Object Net.Sockets.TcpClient('localhost', $port); $c.Close(); return } catch { Start-Sleep -Milliseconds 700 }
    }
    throw "Port $port did not open within $seconds s - see $logs"
}

Start-Svc 'eureka-server' 8761;  Wait-Port 8761
Start-Svc 'auth-service' 8085
Start-Svc 'payment-service' 8083
Start-Svc 'package-service' 8081 'package-service-1'; Wait-Port 8081
Start-Svc 'package-service' 8091 'package-service-2'   # second replica for load balancing
Start-Svc 'booking-service' 8082
Start-Svc 'api-gateway' 8080
foreach ($p in 8085, 8083, 8091, 8082, 8080) { Wait-Port $p }

Write-Host ''
Write-Host 'DEPLOYED. Wait ~20 s for Eureka registration, then open:'
Write-Host '  Portal  : http://localhost:8080'
Write-Host '  Eureka  : http://localhost:8761'
Write-Host "  Logs    : $logs"
Write-Host 'Stop with .\stop-all.ps1'
