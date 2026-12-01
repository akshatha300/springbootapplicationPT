$ErrorActionPreference = 'Stop'

$serviceName = 'MySQL80'
$mysqlBin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin'
$defaultsFile = 'C:\ProgramData\MySQL\MySQL Server 8.0\my.ini'
$mysql = Join-Path $mysqlBin 'mysql.exe'
$mysqlAdmin = Join-Path $mysqlBin 'mysqladmin.exe'
$mysqlServer = Join-Path $mysqlBin 'mysqld.exe'
$tempRoot = $env:TEMP
$sqlFile = Join-Path $tempRoot ('gather-init-' + [guid]::NewGuid().ToString('N') + '.sql')
$rootOptions = Join-Path $tempRoot ('gather-root-' + [guid]::NewGuid().ToString('N') + '.cnf')
$appOptions = Join-Path $tempRoot ('gather-app-' + [guid]::NewGuid().ToString('N') + '.cnf')
$stdout = Join-Path $tempRoot ('gather-mysqld-' + [guid]::NewGuid().ToString('N') + '.out')
$stderr = Join-Path $tempRoot ('gather-mysqld-' + [guid]::NewGuid().ToString('N') + '.err')
$serverProcess = $null
$rootPassword = $null
$appPassword = $null

function New-StrongSecret {
    $bytes = New-Object byte[] 48
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    [Convert]::ToBase64String($bytes).TrimEnd('=').Replace('+', '-').Replace('/', '_')
}

function Test-MySqlClient([string] $optionFile, [string] $database) {
    & $mysql "--defaults-extra-file=$optionFile" -N -D $database -e 'SELECT 1' 2>$null | Out-Null
    return $LASTEXITCODE -eq 0
}

try {
    $identity = [Security.Principal.WindowsIdentity]::GetCurrent()
    $principal = New-Object Security.Principal.WindowsPrincipal($identity)
    if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
        throw 'Run this script from PowerShell opened with Run as administrator.'
    }
    if (-not (Test-Path -LiteralPath $mysqlServer) -or -not (Test-Path -LiteralPath $defaultsFile)) {
        throw 'MySQL Server 8.0 was not found at its standard Windows install path.'
    }
    $envFile = Join-Path (Split-Path -Parent $PSScriptRoot) '.env'
    if (Test-Path -LiteralPath $envFile) {
        throw 'A .env file already exists. Keep it safe; move it aside before running this setup again.'
    }

    $rootPassword = New-StrongSecret
    $appPassword = New-StrongSecret
    $jwtSecret = New-StrongSecret
    $sql = @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$rootPassword';
CREATE DATABASE IF NOT EXISTS event_management CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'event_app'@'localhost' IDENTIFIED BY '$appPassword';
ALTER USER 'event_app'@'localhost' IDENTIFIED BY '$appPassword';
CREATE USER IF NOT EXISTS 'event_app'@'127.0.0.1' IDENTIFIED BY '$appPassword';
ALTER USER 'event_app'@'127.0.0.1' IDENTIFIED BY '$appPassword';
GRANT ALL PRIVILEGES ON event_management.* TO 'event_app'@'localhost';
GRANT ALL PRIVILEGES ON event_management.* TO 'event_app'@'127.0.0.1';
"@
    Set-Content -LiteralPath $sqlFile -Value $sql -Encoding Ascii

    Stop-Service -Name $serviceName -Force
    (Get-Service -Name $serviceName).WaitForStatus('Stopped', [TimeSpan]::FromSeconds(30))

    $arguments = '--defaults-file="' + $defaultsFile + '" --init-file="' + $sqlFile + '" --console'
    $serverProcess = Start-Process -FilePath $mysqlServer -ArgumentList $arguments -PassThru -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr
    $deadline = (Get-Date).AddSeconds(60)
    $portReady = $false
    while ((Get-Date) -lt $deadline) {
        $serverProcess.Refresh()
        if ($serverProcess.HasExited) { break }
        $tcp = New-Object System.Net.Sockets.TcpClient
        try { $tcp.Connect('127.0.0.1', 3306); $portReady = $true; break }
        catch { Start-Sleep -Milliseconds 700 }
        finally { $tcp.Dispose() }
    }
    if (-not $portReady -or $serverProcess.HasExited) {
        $log = if (Test-Path $stderr) { Get-Content -LiteralPath $stderr -Raw } else { '' }
        if (-not $log -and (Test-Path $stdout)) { $log = Get-Content -LiteralPath $stdout -Raw }
        throw "Temporary MySQL startup failed. $log"
    }

    $newline = [Environment]::NewLine
    Set-Content -LiteralPath $rootOptions -Value ("[client]$newline user=root$newline password=$rootPassword$newline host=127.0.0.1$newline protocol=TCP$newline") -Encoding Ascii
    Set-Content -LiteralPath $appOptions -Value ("[client]$newline user=event_app$newline password=$appPassword$newline host=127.0.0.1$newline protocol=TCP$newline") -Encoding Ascii

    $rootReady = $false
    $deadline = (Get-Date).AddSeconds(40)
    while ((Get-Date) -lt $deadline) {
        & $mysql "--defaults-extra-file=$rootOptions" -N -e 'SELECT 1' 2>$null | Out-Null
        if ($LASTEXITCODE -eq 0) { $rootReady = $true; break }
        Start-Sleep -Milliseconds 700
    }
    if (-not $rootReady) { throw 'MySQL started, but the new root login did not verify.' }
    Write-Host "New MySQL root password (save this): $rootPassword" -ForegroundColor Yellow
    if (-not (Test-MySqlClient $appOptions 'event_management')) { throw 'The event database or app account did not verify.' }

    & $mysqlAdmin "--defaults-extra-file=$rootOptions" shutdown 2>$null
    if ($LASTEXITCODE -ne 0) { throw 'Could not shut down the temporary MySQL process cleanly.' }
    $serverProcess.WaitForExit(30000)
    if (-not $serverProcess.HasExited) { throw 'Temporary MySQL did not stop after shutdown.' }
    $serverProcess = $null

    Start-Service -Name $serviceName
    (Get-Service -Name $serviceName).WaitForStatus('Running', [TimeSpan]::FromSeconds(30))
    if (-not (Test-MySqlClient $appOptions 'event_management')) { throw 'The app account failed after the MySQL service restarted.' }

    @(
        'DB_URL=jdbc:mysql://127.0.0.1:3306/event_management?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
        'DB_USERNAME=event_app'
        "DB_PASSWORD=$appPassword"
        "JWT_SECRET=$jwtSecret"
    ) | Set-Content -LiteralPath $envFile -Encoding Ascii
    Write-Host 'MySQL is running. Database event_management and restricted user event_app are ready.' -ForegroundColor Green
    Write-Host 'Local app credentials were written to the Git-ignored .env file.' -ForegroundColor Green
}
catch {
    Write-Error $_
    exit 1
}
finally {
    if ($serverProcess -and -not $serverProcess.HasExited) {
        try { Stop-Process -Id $serverProcess.Id -Force -ErrorAction SilentlyContinue } catch { }
    }
    if ((Get-Service -Name $serviceName -ErrorAction SilentlyContinue).Status -ne 'Running') {
        try {
            Start-Service -Name $serviceName -ErrorAction SilentlyContinue
            (Get-Service -Name $serviceName).WaitForStatus('Running', [TimeSpan]::FromSeconds(25))
        } catch { }
    }
    Remove-Item -LiteralPath $sqlFile, $rootOptions, $appOptions, $stdout, $stderr -Force -ErrorAction SilentlyContinue
}
