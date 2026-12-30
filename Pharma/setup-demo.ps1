$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$local=Join-Path $PSScriptRoot '.local'
if(!(Test-Path -LiteralPath $local)){New-Item -ItemType Directory -Path $local | Out-Null}
$mysqlHome=$env:PHARMA_MYSQL_HOME
if(!$mysqlHome){
 $candidate=Get-ChildItem 'C:\wamp64\bin\mysql' -Directory -ErrorAction SilentlyContinue | Where-Object {Test-Path (Join-Path $_.FullName 'bin\mysqld.exe')} | Sort-Object Name -Descending | Select-Object -First 1
 if($candidate){$mysqlHome=$candidate.FullName}
}
if(!$mysqlHome -or !(Test-Path (Join-Path $mysqlHome 'bin\mysqld.exe'))){throw 'MySQL 8 introuvable. Indiquez son dossier avec PHARMA_MYSQL_HOME.'}
$server=Join-Path $mysqlHome 'bin\mysqld.exe'
$client=Join-Path $mysqlHome 'bin\mysql.exe'
$data=Join-Path $local 'mysql-data'
$config=Join-Path $PSScriptRoot 'config.properties'
$clientCfg=Join-Path $local 'client.cnf'
$rootCfg=Join-Path $local 'root.cnf'
$port=33327
$log=Join-Path $local 'mysql.log'
$init=Join-Path $local 'init.sql'
$first=!(Test-Path -LiteralPath (Join-Path $data 'mysql'))
function Check-Local {
 if(!(Test-Path -LiteralPath $clientCfg)){return $false}
 & $client "--defaults-extra-file=$clientCfg" --connect-timeout=2 --batch --skip-column-names -e "SELECT DATABASE()" 2>$null | Out-Null
 return ($LASTEXITCODE -eq 0)
}
if(Check-Local){Write-Output 'MySQL PHARMA deja actif.';exit 0}
if(Test-NetConnection -ComputerName 127.0.0.1 -Port $port -InformationLevel Quiet -WarningAction SilentlyContinue){throw "Le port $port est utilise par un autre service. Aucun changement effectue."}
if($first){
 if(Test-Path -LiteralPath $config){throw 'Une configuration existe deja; ne pas ecraser.'}
 $pwd=[Guid]::NewGuid().ToString('N')+[Guid]::NewGuid().ToString('N')
 $rootPwd=[Guid]::NewGuid().ToString('N')+[Guid]::NewGuid().ToString('N')
 New-Item -ItemType Directory -Force -Path $data | Out-Null
 & $server --no-defaults --initialize-insecure "--basedir=$mysqlHome" "--datadir=$data" "--log-error=$log"
 if($LASTEXITCODE -ne 0){throw "Initialisation MySQL echouee. Voir $log"}
 @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$rootPwd';
CREATE DATABASE IF NOT EXISTS pharma CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'pharma'@'127.0.0.1' IDENTIFIED BY '$pwd';
GRANT ALL PRIVILEGES ON pharma.* TO 'pharma'@'127.0.0.1';
"@ | Set-Content -LiteralPath $init -Encoding ascii
 @"
db.url=jdbc:mysql://127.0.0.1:33327/pharma?serverTimezone=UTC&allowPublicKeyRetrieval=true&sslMode=DISABLED
db.user=pharma
db.password=$pwd
"@ | Set-Content -LiteralPath $config -Encoding ascii
 @"
[client]
host=127.0.0.1
port=$port
user=pharma
password=$pwd
protocol=TCP
"@ | Set-Content -LiteralPath $clientCfg -Encoding ascii
 @"
[client]
host=127.0.0.1
port=$port
user=root
password=$rootPwd
protocol=TCP
"@ | Set-Content -LiteralPath $rootCfg -Encoding ascii
}
$arguments=@('--no-defaults',("--basedir=`"$mysqlHome`""),("--datadir=`"$data`""),"--port=$port",'--bind-address=127.0.0.1','--mysqlx=0',("--log-error=`"$log`""))
if(Test-Path -LiteralPath $init){$arguments+=("--init-file=`"$init`"")}
$process=Start-Process -FilePath $server -ArgumentList $arguments -WindowStyle Hidden -PassThru
$process.Id | Set-Content -LiteralPath (Join-Path $local 'mysql.pid')
for($i=0;$i -lt 50;$i++){
 Start-Sleep -Milliseconds 500
 if(Check-Local){
  if(Test-Path -LiteralPath $init){Remove-Item -LiteralPath $init}
  Write-Output 'MySQL PHARMA pret sur 127.0.0.1:33327.'
  exit 0
 }
 if($process.HasExited){throw "MySQL s'est arrete. Voir $log"}
}
throw "MySQL non disponible. Voir $log"

