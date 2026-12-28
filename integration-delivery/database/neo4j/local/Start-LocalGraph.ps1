$ErrorActionPreference = 'Stop'
$runtime = Join-Path $env:LOCALAPPDATA 'HeritageIntegrationV2'
$env:HERITAGE_GRAPH_HOME = Join-Path $runtime 'neo4j-local'
$credential = Join-Path $runtime 'web-integration-logs/database.xml'
if (!(Test-Path $credential)) { throw 'Start the Web integration environment before importing graph data.' }
if (Get-NetTCPConnection -LocalPort 7687 -State Listen -ErrorAction SilentlyContinue) {
  throw 'Port 7687 already has a listener. Stop the previous local graph before importing again.'
}
$env:MYSQL_PASSWORD = ConvertFrom-SecureString (Import-Clixml $credential) -AsPlainText
$bundledJdk = Join-Path $runtime 'elasticsearch-7.17.15/jdk'
if (Test-Path "$bundledJdk/bin/java.exe") { $env:JAVA_HOME = $bundledJdk }
Push-Location $PSScriptRoot
try {
  & ../../../backend/mvnw.cmd -B -q compile exec:java '-Dexec.mainClass=LocalGraph'
  if ($LASTEXITCODE) { throw "Neo4j exited with code $LASTEXITCODE" }
} finally {
  Remove-Item Env:MYSQL_PASSWORD -ErrorAction SilentlyContinue
  Pop-Location
}
