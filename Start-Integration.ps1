param(
  [string]$Delivery = (Join-Path $PSScriptRoot 'integration-delivery'),
  [switch]$RebuildBackend
)

$ErrorActionPreference = 'Stop'
$runtime = Join-Path $env:LOCALAPPDATA 'HeritageIntegrationV2'
$mysql = Join-Path $runtime 'mysql-8.0.36-winx64/bin'
$downloadedMysql = Join-Path $runtime 'mysql-8.0.44-winx64/bin'
if (!(Test-Path "$mysql/mysqld.exe")) {
  $mysql = $downloadedMysql
  if (!(Test-Path "$mysql/mysqld.exe")) {
    New-Item -ItemType Directory -Force $runtime | Out-Null
    $archive = Join-Path $runtime 'mysql-8.0.44-winx64.zip'
    Write-Output 'Downloading MySQL 8.0.44 for this local test environment...'
    Invoke-WebRequest 'https://cdn.mysql.com/Downloads/MySQL-8.0/mysql-8.0.44-winx64.zip' -OutFile $archive
    Expand-Archive -LiteralPath $archive -DestinationPath $runtime -Force
  }
}
$elastic = Join-Path $runtime 'elasticsearch-7.17.15'
$data = Join-Path $runtime 'web-integration-db'
$backend = Join-Path $runtime 'web-backend-source'
$appBackend = Join-Path $Delivery 'backend'
$env:HERITAGE_GRAPH_BOLT_PORT = '17687'
$graphDir = Join-Path $runtime 'web-graph-source'
$logs = Join-Path $runtime 'web-integration-logs'
$credentialFile = Join-Path $logs 'database.xml'
$jwtFile = Join-Path $logs 'jwt.xml'

function Test-Port($port) {
  $client = [Net.Sockets.TcpClient]::new()
  try { return $client.ConnectAsync('127.0.0.1', $port).Wait(300) }
  catch { return $false }
  finally { $client.Dispose() }
}

function Wait-Http($url) {
  for ($attempt = 0; $attempt -lt 60; $attempt++) {
    try { return Invoke-RestMethod $url -NoProxy -TimeoutSec 2 }
    catch { Start-Sleep -Seconds 1 }
  }
  throw "Service unavailable: $url. Logs: $logs"
}

function Run-Sql($statement) {
  & "$mysql/mysql.exe" --no-defaults -h 127.0.0.1 -P 13307 -u root --default-character-set=utf8mb4 -N -e $statement
  if ($LASTEXITCODE) { throw 'MySQL command failed' }
}

function Get-LocalSecret($path) {
  if (!(Test-Path $path)) {
    $secret = [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
    ConvertTo-SecureString $secret -AsPlainText -Force | Export-Clixml $path
  }
  ConvertFrom-SecureString (Import-Clixml $path) -AsPlainText
}

function Start-IntegrationGraph {
  $graphProject = $graphDir
  if (Test-Port 17687) {
    $listener = Get-NetTCPConnection -LocalAddress '127.0.0.1' -LocalPort 17687 -State Listen -ErrorAction SilentlyContinue |
      Select-Object -First 1
    if (!$listener) { throw 'Port 17687 belongs to another service' }
    $process = Get-CimInstance Win32_Process -Filter "ProcessId = $($listener.OwningProcess)"
    $command = $process.CommandLine
    $projectArgument = [regex]::Escape("-Dmaven.multiModuleProjectDirectory=$graphProject")
    if ($process.Name -ne 'java.exe' -or $command -notmatch "(?:^|[\s`"])$projectArgument(?:[\s`"]|$)" -or
        $command -notmatch '(?:^|[\s"])-Dexec\.mainClass=LocalGraph(?:[\s"]|$)') {
      throw 'Port 17687 belongs to another service'
    }
    Stop-Process -Id $listener.OwningProcess
    Wait-Process -Id $listener.OwningProcess -Timeout 15 -ErrorAction SilentlyContinue
    for ($attempt = 0; $attempt -lt 30 -and (Test-Port 17687); $attempt++) {
      Start-Sleep -Milliseconds 500
    }
    if (Test-Port 17687) { throw 'Previous Neo4j instance did not release port 17687' }
  }

  $script = Join-Path $PSScriptRoot 'scripts/Start-WebGraph.ps1'
  $stdout = Join-Path $logs 'neo4j.log'
  $stderr = Join-Path $logs 'neo4j.err'
  $process = Start-Process -FilePath (Get-Process -Id $PID).Path `
    -ArgumentList "-NoProfile -File `"$script`" -Delivery `"$Delivery`"" -WorkingDirectory $PSScriptRoot -WindowStyle Hidden `
    -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru

  # Bolt starts before the import finishes. Wait for the import confirmation too.
  for ($attempt = 0; $attempt -lt 240; $attempt++) {
    if ($process.HasExited) { throw "Neo4j startup or import failed. See $stdout and $stderr" }
    if ((Select-String -LiteralPath $stdout -Pattern '^Neo4j ready:' -Quiet) -and (Test-Port 17687)) {
      Get-Content -LiteralPath $stdout | Where-Object { $_ -match '^(Nodes:|Relationships:|Neo4j ready:)' }
      return
    }
    Start-Sleep -Seconds 1
  }
  throw "Timed out waiting for Neo4j import. See $stdout and $stderr"
}

foreach ($path in "$mysql/mysqld.exe", "$appBackend/mvnw.cmd", "$PSScriptRoot/scripts/Start-WebGraph.ps1", "$PSScriptRoot/node_modules/vite/bin/vite.js") {
  if (!(Test-Path $path)) { throw "Missing dependency: $path" }
}
New-Item -ItemType Directory -Force $logs | Out-Null
$dbPassword = Get-LocalSecret $credentialFile
if (!(Test-Path "$data/mysql")) {
  & "$mysql/mysqld.exe" --no-defaults --initialize-insecure "--datadir=$data" --console
  if ($LASTEXITCODE) { throw 'MySQL initialization failed' }
}
if (!(Test-Port 13307)) {
  Start-Process "$mysql/mysqld.exe" -ArgumentList "--no-defaults --datadir=`"$data`" --bind-address=127.0.0.1 --port=13307 --mysqlx=OFF" -WindowStyle Hidden
  for ($i = 0; $i -lt 45 -and !(Test-Port 13307); $i++) { Start-Sleep -Seconds 1 }
}
$env:MYSQL_PWD = $dbPassword
$actualData = & "$mysql/mysql.exe" --no-defaults -h 127.0.0.1 -P 13307 -u root -N -e 'SELECT @@datadir' 2>$null
if ($LASTEXITCODE) {
  Remove-Item Env:MYSQL_PWD
  $actualData = Run-Sql 'SELECT @@datadir'
}
if ([IO.Path]::GetFullPath($actualData).TrimEnd('\') -ne [IO.Path]::GetFullPath($data).TrimEnd('\')) {
  throw 'Port 13307 belongs to another database'
}
if (!$env:MYSQL_PWD) {
  Run-Sql "ALTER USER 'root'@'localhost' IDENTIFIED BY '$dbPassword';"
  $env:MYSQL_PWD = $dbPassword
}
Run-Sql 'CREATE DATABASE IF NOT EXISTS heritage_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;'
Push-Location (Join-Path $Delivery 'database/mysql')
try {
  $seeded = Run-Sql "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='heritage_demo' AND table_name='integration_seed_v2';"
  if ($seeded -eq '0') {
    foreach ($file in '01_schema.sql','06_embroidery_facepaint.sql','02_procedures.sql','03_triggers.sql','08_frontend_demo.sql') {
      & "$mysql/mysql.exe" --no-defaults -h 127.0.0.1 -P 13307 -u root --default-character-set=utf8mb4 heritage_demo -e "source $file"
      if ($LASTEXITCODE) { throw "SQL import failed: $file" }
    }
    Run-Sql 'CREATE TABLE heritage_demo.integration_seed_v2 (id INT PRIMARY KEY);'
  }
  $hasRequestId = Run-Sql "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='heritage_demo' AND table_name='recognition_tasks' AND column_name='request_id';"
  if ($hasRequestId -eq '0') {
    Run-Sql 'ALTER TABLE heritage_demo.recognition_tasks ADD request_id VARCHAR(64) NULL, ADD UNIQUE KEY uq_recognition_request (user_id, request_id);'
  }
  $hasKeywords = Run-Sql "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='heritage_demo' AND table_name='works' AND column_name='keywords';"
  if ($hasKeywords -eq '0') {
    Run-Sql 'ALTER TABLE heritage_demo.works ADD keywords JSON NULL;'
  }
} finally {
  Pop-Location
  Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}

Start-IntegrationGraph

$modelScript = Join-Path $PSScriptRoot 'scripts/replay-model.mjs'
$modelSamples = Join-Path $Delivery '02-api'
if (!(Test-Port 18082)) {
  Start-Process node.exe -ArgumentList "`"$modelScript`" `"$modelSamples`"" -WindowStyle Hidden -RedirectStandardOutput "$logs/model-replay.log" -RedirectStandardError "$logs/model-replay.err"
}
if ((Wait-Http 'http://127.0.0.1:18082/health').mode -ne 'fixture-replay') { throw 'Unexpected model replay service' }

if (!(Test-Port 19200) -and (Test-Path "$elastic/bin/elasticsearch.bat")) {
  $env:ES_JAVA_OPTS = '-Xms512m -Xmx512m'
  Start-Process "$elastic/bin/elasticsearch.bat" -ArgumentList "-Ediscovery.type=single-node -Enetwork.host=127.0.0.1 -Ehttp.port=19200 -Etransport.port=19300 -Epath.data=`"$runtime/web-search-data`"" -WindowStyle Hidden -RedirectStandardOutput "$logs/search.log" -RedirectStandardError "$logs/search.err"
}
if ($RebuildBackend -or !(Test-Port 18081)) {
  New-Item -ItemType Directory -Force $backend | Out-Null
  foreach ($item in 'src','pom.xml') { Copy-Item -LiteralPath (Join-Path $appBackend $item) -Destination $backend -Recurse -Force }
  $env:AI_MODEL_URL = 'http://127.0.0.1:18082'
  $env:AI_MODEL_PREDICT_ENDPOINT = '/predict/file'
  $env:AI_MODEL_SERVICE_TOKEN = ''
  $env:ELASTICSEARCH_URIS = 'http://127.0.0.1:19200'
  $env:MYSQL_URL = 'jdbc:mysql://127.0.0.1:13307/heritage_demo?serverTimezone=Asia/Shanghai'
  $env:MYSQL_USER = 'root'
  $env:MYSQL_PASSWORD = $dbPassword
  $env:JWT_SECRET = Get-LocalSecret $jwtFile
  $env:SERVER_PORT = '18081'
  $env:SERVER_ADDRESS = '127.0.0.1'
  $env:FILE_UPLOAD_DIR = Join-Path $runtime 'web-integration-uploads'
  $env:NEO4J_URI = 'bolt://127.0.0.1:17687'
  $env:NEO4J_USER = 'neo4j'
  $env:NEO4J_PASSWORD = ''
  foreach ($service in 'ELASTICSEARCH','NEO4J','REDIS') {
    [Environment]::SetEnvironmentVariable("MANAGEMENT_HEALTH_${service}_ENABLED", 'false', 'Process')
  }
  $runningJar = Join-Path $logs 'heritage-web-backend.jar'
  $existingJar = Get-ChildItem "$backend/target" -Filter 'heritage-platform-backend-*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
  if (Test-Port 18081) {
    $listener = Get-NetTCPConnection -LocalPort 18081 -State Listen | Select-Object -First 1
    $process = Get-CimInstance Win32_Process -Filter "ProcessId = $($listener.OwningProcess)"
    if (!$process.CommandLine -or !($process.CommandLine.Contains($runningJar) -or
        ($existingJar -and $process.CommandLine.Contains($existingJar.FullName)))) {
      throw 'Port 18081 belongs to another backend'
    }
    Stop-Process -Id $listener.OwningProcess
    Wait-Process -Id $listener.OwningProcess -Timeout 10 -ErrorAction SilentlyContinue
  }
  Push-Location $backend
  try {
    & "$appBackend/mvnw.cmd" -q -DskipTests package
    if ($LASTEXITCODE) { throw 'Backend build failed' }
  } finally { Pop-Location }
  $jar = Get-ChildItem "$backend/target" -Filter 'heritage-platform-backend-*.jar' | Select-Object -First 1
  Copy-Item -LiteralPath $jar.FullName -Destination $runningJar -Force
  Start-Process java.exe -ArgumentList "-jar `"$runningJar`"" -WorkingDirectory $backend -WindowStyle Hidden -RedirectStandardOutput "$logs/backend.log" -RedirectStandardError "$logs/backend.err"
}
$health = Wait-Http 'http://127.0.0.1:18081/actuator/health'
if ($health.status -ne 'UP') { throw 'Backend health check failed' }
$null = Wait-Http 'http://127.0.0.1:18081/api/works/public/page?size=1'
if (Test-Path "$elastic/bin/elasticsearch.bat") {
  $null = Wait-Http 'http://127.0.0.1:19200'
  $index = Invoke-WebRequest 'http://127.0.0.1:19200/knowledge_index' -Method Head -NoProxy -SkipHttpErrorCheck
  if ($index.StatusCode -eq 404) {
    $null = Invoke-RestMethod 'http://127.0.0.1:19200/knowledge_index' -Method Put -ContentType 'application/json' -InFile (Join-Path $Delivery 'database/elasticsearch/knowledge_index.json') -NoProxy
  }
  $login = Invoke-RestMethod 'http://127.0.0.1:18081/api/auth/login' -Method Post -ContentType 'application/json' -Body '{"username":"demo_expert","password":"LocalDemo-2026"}' -NoProxy
  $null = Invoke-RestMethod 'http://127.0.0.1:18081/api/admin/sync-to-es' -Method Post -Headers @{Authorization="Bearer $($login.token)"} -NoProxy
  $null = Invoke-RestMethod 'http://127.0.0.1:19200/knowledge_index/_refresh' -Method Post -NoProxy
}
if (!(Test-Port 5173)) {
  $env:VITE_BACKEND_TARGET = 'http://127.0.0.1:18081'
  $env:VITE_RECOGNITION_REPLAY = 'true'
  Start-Process node.exe -ArgumentList 'node_modules/vite/bin/vite.js --host 127.0.0.1 --port 5173 --strictPort' -WorkingDirectory $PSScriptRoot -WindowStyle Hidden -RedirectStandardOutput "$logs/web.log" -RedirectStandardError "$logs/web.err"
}
$null = Wait-Http 'http://127.0.0.1:5173/api/works/public'
$null = Wait-Http 'http://127.0.0.1:5173/api/graph/works/101/subgraph'
Write-Output "Web: http://127.0.0.1:5173/ | Backend: http://127.0.0.1:18081 | Neo4j: bolt://127.0.0.1:17687 | Logs: $logs"
