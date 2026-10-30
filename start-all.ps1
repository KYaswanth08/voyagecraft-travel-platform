# Starts the whole VoyageCraft platform locally (Eureka first, then the services, then the gateway).
# Usage:  powershell -ExecutionPolicy Bypass -File .\start-all.ps1 [-Build]
param([switch]$Build)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$logs = Join-Path $root 'logs'
New-Item -ItemType Directory -Force $logs | Out-Null

# Locate a JDK: JAVA_HOME, then PyCharm's bundled runtime, then java on PATH.
$java = $null
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\java.exe")) { $java = "$env:JAVA_HOME\bin\java.exe" }
if (-not $java) {
    $jbr = Get-ChildItem 'C:\Program Files\JetBrains' -Directory -ErrorAction SilentlyContinue |
           ForEach-Object { Join-Path $_.FullName 'jbr\bin\java.exe' } | Where-Object { Test-Path $_ } | Select-Object -First 1
    if ($jbr) { $java = $jbr }
}
if (-not $java) { $cmd = Get-Command java -ErrorAction SilentlyContinue; if ($cmd) { $java = $cmd.Source } }
if (-not $java) { throw 'No Java found. Install JDK 17+ or set JAVA_HOME.' }
Write-Host "Using Java: $java"

if ($Build) {
    $env:JAVA_HOME = Split-Path (Split-Path $java)
    $mvn = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists" -Recurse -Filter mvn.cmd -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $mvn) { $m = Get-Command mvn -ErrorAction SilentlyContinue; if ($m) { $mvn = $m } }
    if (-not $mvn) { throw 'Maven not found.' }
    $mvnPath = if ($mvn.FullName) { $mvn.FullName } else { $mvn.Source }
    & $mvnPath -B -q -f "$root\pom.xml" clean package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
}

function Start-Svc([string]$module, [int]$port, [string]$name = $module) {
    $jar = Get-ChildItem "$root\$module\target" -Filter "$module-*.jar" -ErrorAction SilentlyContinue |
           Where-Object { $_.Name -notlike '*.original' } | Select-Object -First 1
    if (-not $jar) { throw "Jar for $module not found. Run with -Build first." }
    $p = Start-Process -FilePath $java -ArgumentList @("-Dserver.port=$port", '-jar', "`"$($jar.FullName)`"") `
         -RedirectStandardOutput "$logs\$name.log" -RedirectStandardError "$logs\$name.err.log" `
         -WindowStyle Hidden -PassThru
    Add-Content "$logs\pids.txt" $p.Id
    Write-Host ("Started {0,-18} port {1}  (pid {2})" -f $name, $port, $p.Id)
}

function Wait-Port([int]$port, [int]$seconds = 120) {
    $deadline = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $deadline) {
        try { $c = New-Object Net.Sockets.TcpClient('localhost', $port); $c.Close(); return } catch { Start-Sleep -Milliseconds 700 }
    }
    throw "Port $port did not open within $seconds s"
}

Remove-Item "$logs\pids.txt" -ErrorAction SilentlyContinue

Start-Svc 'eureka-server' 8761
Wait-Port 8761
Start-Svc 'auth-service' 8085
Start-Svc 'payment-service' 8083
Start-Svc 'package-service' 8081 'package-service-1'
Wait-Port 8081
Start-Svc 'package-service' 8091 'package-service-2'   # second replica for load balancing
Start-Svc 'booking-service' 8082
Start-Svc 'api-gateway' 8080
@(8085, 8083, 8091, 8082, 8080) | ForEach-Object { Wait-Port $_ }

Write-Host ''
Write-Host 'All services are up. Give Eureka ~15 s to register everyone, then open:'
Write-Host '  Traveler portal : http://localhost:8080'
Write-Host '  Eureka dashboard: http://localhost:8761'
Write-Host "Logs are in $logs.  Stop everything with .\stop-all.ps1"
