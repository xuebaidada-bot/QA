param([string]$MySQLBin = 'C:\Program Files\MySQL\MySQL Server 8.4\bin')
$ErrorActionPreference = 'Stop'
$local = Join-Path $PSScriptRoot '.local'
New-Item -ItemType Directory -Path $local -Force | Out-Null
function Test-OaPort([int]$Port) {
    $tcp = [Net.Sockets.TcpClient]::new()
    try { $tcp.Connect('127.0.0.1', $Port); return $true }
    catch { return $false }
    finally { $tcp.Dispose() }
}
function Start-OaService($Name, $Executable, $Arguments, $Port) {
    $pidFile = Join-Path $local "$Name.pid"
    if (Test-OaPort $Port) {
        if ((Test-Path $pidFile) -and (Get-Process -Id (Get-Content $pidFile) -ErrorAction SilentlyContinue)) { return }
        throw "Port $Port in use by another process."
    }
    $process = Start-Process $Executable -ArgumentList $Arguments -WorkingDirectory $local -WindowStyle Hidden -PassThru -RedirectStandardOutput "$local\$Name.log" -RedirectStandardError "$local\$Name.err"
    $process.Id | Set-Content $pidFile
    for ($i = 0; $i -lt 90; $i++) {
        if ($process.HasExited) { throw "See $local\$Name.err" }
        if (Test-OaPort $Port) { return }
        Start-Sleep -Milliseconds 500
    }
    throw "Timeout waiting for $Name"
}
$mysqld = Join-Path $MySQLBin 'mysqld.exe'
$datadir = Join-Path $local 'mysql'
$secrets = Join-Path $local 'demo.json'
if (!(Test-Path $secrets)) {
    @{ db = [guid]::NewGuid().ToString('N'); jwt = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N'); redis = [guid]::NewGuid().ToString('N') } | ConvertTo-Json | Set-Content $secrets
}
$config = Get-Content $secrets | ConvertFrom-Json
if (!(Test-Path "$datadir\mysql")) {
    & $mysqld --no-defaults --initialize-insecure "--datadir=$datadir" --console
    if ($LASTEXITCODE) { throw 'MySQL initialization failed' }
}
$initFile = Join-Path $local 'init.sql'
if (!(Test-Path $initFile)) {
@"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$([guid]::NewGuid().ToString("N"))';
CREATE DATABASE IF NOT EXISTS yunxu CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'yunxu'@'localhost' IDENTIFIED BY '$($config.db)';
GRANT ALL ON yunxu.* TO 'yunxu'@'localhost';
"@ | Set-Content -Encoding Ascii $initFile
}
Start-OaService 'db' $mysqld "--no-defaults --datadir=""$datadir"" --bind-address=127.0.0.1 --port=13316 --mysqlx=OFF --init-file=""$initFile"" --console" 13316
Start-OaService 'redis' 'redis-server.exe' "--bind 127.0.0.1 --port 16379 --requirepass $($config.redis)" 16379
$env:OA_DB_PASSWORD = $config.db
$env:OA_JWT_SECRET = $config.jwt
$env:OA_REDIS_PASSWORD = $config.redis
$env:OA_DB_PORT = '13316'
$env:OA_DB_HOST = '127.0.0.1'
$env:OA_DB_NAME = 'yunxu'
$env:OA_DB_USER = 'yunxu'
$env:OA_REDIS_HOST = '127.0.0.1'
$env:OA_REDIS_PORT = '16379'
$env:OA_BIND = '127.0.0.1'
$env:OA_PORT = '8086'
$env:OA_DEMO = 'true'
