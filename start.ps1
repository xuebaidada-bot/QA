param([switch]$ApiOnly, [switch]$Offline)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
. "$PSScriptRoot\services.ps1"
if (!(Test-OaPort 8086)) {
    $opts = @("-Dmaven.repo.local=$HOME\.m2\repository",'-f','backend/pom.xml','package','-B')
    if ($Offline) { $opts += '-o' }
    & mvn @opts
    if ($LASTEXITCODE) { throw 'Build failed' }
    Start-OaService 'api' 'java.exe' "-Djava.io.tmpdir=""$local"" -Djdk.net.unixdomain.tmpdir=""$local\no-unix-sockets"" -jar ""$PSScriptRoot\backend\target\oa-1.0.0.jar""" 8086
}
$apiReady = $false
for ($i = 0; $i -lt 30; $i++) {
    try {
        $info = Invoke-RestMethod 'http://127.0.0.1:8086/api/config' -TimeoutSec 2
        if ($info.demo -eq $true) { $apiReady = $true; break }
    } catch { Start-Sleep -Milliseconds 500 }
}
if (!$apiReady) { throw 'Demo API is unavailable. Check port 8086 and .local\api.log.' }
if (!$ApiOnly -and !(Test-OaPort 5173)) {
    if (!(Test-Path 'frontend\node_modules\vite\bin\vite.js')) {
        npm.cmd --prefix frontend ci
        if ($LASTEXITCODE) { throw 'npm ci failed' }
    }
    Start-OaService 'web' 'node.exe' """$PSScriptRoot\frontend\node_modules\vite\bin\vite.js"" ""$PSScriptRoot\frontend"" --host 127.0.0.1 --port 5173 --strictPort" 5173
}
if (!$ApiOnly) { Write-Host 'http://127.0.0.1:5173/' }


