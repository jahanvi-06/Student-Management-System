# Stops the Java processes listening on the application ports. MySQL is left running.
param([int[]]$Ports = @(8080, 8081, 8082, 8083, 8084, 9092))

Get-NetTCPConnection -State Listen -LocalPort $Ports -ErrorAction SilentlyContinue |
    Select-Object -ExpandProperty OwningProcess -Unique |
    ForEach-Object {
        $process = Get-Process -Id $_ -ErrorAction SilentlyContinue
        if ($process.ProcessName -eq 'java') {
            Stop-Process -Id $_ -Force
            Write-Host "Stopped java process $_"
        }
    }
