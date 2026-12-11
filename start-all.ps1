# Builds and starts Kafka, the four services and the API gateway in the background. Logs go to .\logs.
# Needs JDK 21 and MySQL on localhost:3306 (see README). Stop everything with .\stop-all.ps1
param([switch]$SkipBuild)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$logs = Join-Path $root 'logs'
New-Item -ItemType Directory -Force $logs | Out-Null

function Test-Port([int]$Port) {
    [bool](Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue)
}

function Wait-Until([scriptblock]$Condition, [string]$Name, [int]$Seconds = 180) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    while (-not (& $Condition)) {
        if ((Get-Date) -gt $deadline) { throw "$Name did not start. Check the logs in $logs" }
        Start-Sleep -Seconds 2
    }
    Write-Host "  $Name is up"
}

$services = [ordered]@{
    'student-service'      = 8081
    'course-service'       = 8082
    'enrollment-service'   = 8083
    'notification-service' = 8084
    'api-gateway'          = 8080
}

$busy = @($services.Values) | Where-Object { Test-Port $_ }
if ($busy) { throw "Port(s) $($busy -join ', ') already in use. Run .\stop-all.ps1 first." }

if (-not $SkipBuild) {
    Write-Host 'Building...'
    & "$root\mvnw.cmd" -f "$root\pom.xml" -q -B clean package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
}

# Small heaps and one service at a time, so the whole system fits on a machine with 4 GB of RAM.
$jvm = '-Xms32m -Xmx192m -XX:+UseSerialGC -XX:TieredStopAtLevel=1'

# Kafka: reuse whatever already listens on 9092 (for example docker compose), else start the local one.
if (Test-Port 9092) {
    Write-Host 'Using the Kafka already listening on 9092'
} else {
    # run the broker class directly: going through Maven would keep a second JVM alive
    $module = "$root\enrollment-service"
    $argFile = "$module\target\local-kafka.args"
    if (-not (Test-Path $argFile)) {
        & "$root\mvnw.cmd" -f "$root\pom.xml" -q -B -pl enrollment-service test-compile dependency:build-classpath "-Dmdep.outputFile=target/test-classpath.txt"
        if ($LASTEXITCODE -ne 0) { throw 'Could not prepare the local Kafka' }
        $classpath = "$module\target\test-classes;$module\target\classes;" + (Get-Content "$module\target\test-classpath.txt" -Raw).Trim()
        [IO.File]::WriteAllText($argFile, "-cp `"$($classpath.Replace('\', '/'))`"")
    }
    Start-Process -FilePath 'java' -WorkingDirectory $root -WindowStyle Hidden `
        -ArgumentList "-Xms64m -Xmx256m -XX:+UseSerialGC `"@$argFile`" com.sms.enrollment.LocalKafkaBroker" `
        -RedirectStandardOutput "$logs\kafka.log" -RedirectStandardError "$logs\kafka.err.log"
    Wait-Until { Test-Port 9092 } 'kafka'
}

foreach ($name in $services.Keys) {
    Start-Process -FilePath 'java' -WorkingDirectory $root -WindowStyle Hidden `
        -ArgumentList "$jvm -jar `"$root\$name\target\$name-0.0.1-SNAPSHOT.jar`"" `
        -RedirectStandardOutput "$logs\$name.log" -RedirectStandardError "$logs\$name.err.log"
    $url = "http://localhost:$($services[$name])/actuator/health"
    Wait-Until { try { (Invoke-RestMethod $url -TimeoutSec 3).status -eq 'UP' } catch { $false } } $name 300
}
Write-Host 'Everything is running. API: http://localhost:8080/api'
