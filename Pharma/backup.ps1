$ErrorActionPreference='Stop'
Set-Location -LiteralPath $PSScriptRoot
$homeMysql=$env:PHARMA_MYSQL_HOME
if(!$homeMysql){$homeMysql=(Get-ChildItem 'C:\wamp64\bin\mysql' -Directory -ErrorAction SilentlyContinue | Where-Object {Test-Path (Join-Path $_.FullName 'bin\mysqldump.exe')} | Sort-Object Name -Descending | Select-Object -First 1).FullName}
$exe=Join-Path $homeMysql 'bin\mysqldump.exe'
$cfg=Join-Path $PSScriptRoot '.local\client.cnf'
if(!(Test-Path -LiteralPath $cfg)){throw 'Configurez un fichier client.cnf prive pour MySQL.'}
$dir=Join-Path $PSScriptRoot '.local\backups';New-Item -ItemType Directory -Force -Path $dir | Out-Null
$dest=Join-Path $dir ('pharma_'+(Get-Date -Format 'yyyy-MM-dd_HHmmss')+'.sql')
& $exe "--defaults-extra-file=$cfg" --single-transaction --no-tablespaces --set-gtid-purged=OFF "--result-file=$dest" pharma
if($LASTEXITCODE -ne 0){throw 'Sauvegarde echouee.'}
Write-Output "Sauvegarde : $dest"

