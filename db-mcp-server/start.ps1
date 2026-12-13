[CmdletBinding()]
param([string]$ConfigFile = (Join-Path $PSScriptRoot 'assets.yml'))
$ErrorActionPreference = 'Stop'
$jar = Join-Path $PSScriptRoot 'target/db-mcp-server.jar'
if (!(Test-Path -LiteralPath $jar -PathType Leaf)) {
    throw 'Build from the project root: mvn -pl db-mcp-server -am package'
}
$javaArgs = @('-jar', $jar)
if (Test-Path -LiteralPath $ConfigFile -PathType Leaf) {
    $configUri = [Uri](Get-Item -LiteralPath $ConfigFile).FullName
    $javaArgs += "--spring.config.additional-location=$($configUri.AbsoluteUri)"
} elseif ($PSBoundParameters.ContainsKey('ConfigFile')) {
    throw 'Config file not found'
} else {
    Write-Host 'No assets.yml; starting with an empty inventory.'
}
$prompted = !$env:DB_MCP_TOKEN
try {
    if ($prompted) {
        $secret = Read-Host 'DB_MCP_TOKEN (random, 32+ characters)' -AsSecureString
        $env:DB_MCP_TOKEN = [Net.NetworkCredential]::new('', $secret).Password
    }
    & java @javaArgs
    if ($LASTEXITCODE -ne 0) { throw "Server exited: $LASTEXITCODE" }
} finally {
    if ($prompted) { Remove-Item Env:DB_MCP_TOKEN -ErrorAction SilentlyContinue }
}
