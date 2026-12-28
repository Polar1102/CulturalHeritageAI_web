param([Parameter(Mandatory)][string]$Delivery)
$ErrorActionPreference = 'Stop'
$runtime = Join-Path $env:LOCALAPPDATA 'HeritageIntegrationV2'
$project = Join-Path $runtime 'web-graph-source'
$source = New-Item -Force -ItemType Directory (Join-Path $project 'src/main/java')
Copy-Item (Join-Path $PSScriptRoot 'LocalGraph.java') -Destination $source.FullName -Force
Copy-Item (Join-Path $Delivery 'database/neo4j/local/pom.xml') -Destination $project -Force
$env:HERITAGE_GRAPH_HOME = Join-Path $runtime 'web-neo4j'
$env:HERITAGE_GRAPH_IMPORT = Join-Path $Delivery 'database/neo4j/import.cypher'
$env:MYSQL_PASSWORD = ConvertFrom-SecureString (Import-Clixml (Join-Path $runtime 'web-integration-logs/database.xml')) -AsPlainText
$jdk = Join-Path $runtime 'elasticsearch-7.17.15/jdk'
if (Test-Path "$jdk/bin/java.exe") { $env:JAVA_HOME = $jdk }
Push-Location $project
try {
  & (Join-Path $Delivery 'backend/mvnw.cmd') -B -q compile exec:java '-Dexec.mainClass=LocalGraph'
  if ($LASTEXITCODE) { throw 'Web Neo4j startup failed' }
} finally {
  Remove-Item Env:MYSQL_PASSWORD -ErrorAction SilentlyContinue
  Pop-Location
}
