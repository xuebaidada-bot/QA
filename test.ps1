$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
. "$PSScriptRoot\services.ps1"
mvn "-Dmaven.repo.local=$HOME\.m2\repository" -f backend/pom.xml "-Dtest=OfficeIT" "-DargLine=-Djdk.net.unixdomain.tmpdir=target/no-unix-sockets" test -B
if ($LASTEXITCODE) { throw 'Integration tests failed' }
