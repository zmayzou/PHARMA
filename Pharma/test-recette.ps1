$ErrorActionPreference='Stop'
Set-Location -LiteralPath $PSScriptRoot
& "$PSScriptRoot\setup-demo.ps1"
if($LASTEXITCODE -ne 0){throw 'MySQL demo non disponible'}
$homeMysql=$env:PHARMA_MYSQL_HOME
if(!$homeMysql){$homeMysql=(Get-ChildItem 'C:\wamp64\bin\mysql' -Directory | Where-Object {Test-Path (Join-Path $_.FullName 'bin\mysql.exe')} | Sort-Object Name -Descending | Select-Object -First 1).FullName}
$client=Join-Path $homeMysql 'bin\mysql.exe'
$dump=Join-Path $homeMysql 'bin\mysqldump.exe'
$base='pharma_recette_'+[Guid]::NewGuid().ToString('N').Substring(0,12)
$restore=$base+'_restore'
$root=Join-Path $PSScriptRoot '.local\root.cnf'
$pwdLine=Get-Content -LiteralPath 'config.properties' | Where-Object {$_ -like 'db.password=*'}
$env:PHARMA_TEST_PASSWORD=$pwdLine.Substring(12)
$env:PHARMA_TEST_USER='pharma'
$env:PHARMA_TEST_URL="jdbc:mysql://127.0.0.1:33327/$base`?serverTimezone=UTC&allowPublicKeyRetrieval=true&sslMode=DISABLED"
& $client "--defaults-extra-file=$root" -e "CREATE DATABASE $base CHARACTER SET utf8mb4; GRANT ALL ON $base.* TO 'pharma'@'127.0.0.1'; CREATE DATABASE $restore CHARACTER SET utf8mb4;"
if($LASTEXITCODE -ne 0){throw 'Creation base recette echouee'}
$mvn="$env:USERPROFILE\JavaFX-Cours\outils\apache-maven-3.9.16\bin\mvn.cmd"
if(!(Test-Path -LiteralPath $mvn)){$mvn='mvn.cmd'}
& $mvn -B test
if($LASTEXITCODE -ne 0){throw 'JUnit recette echouee'}
$file=Join-Path $PSScriptRoot "target\recette.sql"
& $dump "--defaults-extra-file=$root" --single-transaction --no-tablespaces --set-gtid-purged=OFF "--result-file=$file" $base
if($LASTEXITCODE -ne 0){throw 'Dump recette echoue'}
$sourceFile=$file.Replace('\','/')
& $client "--defaults-extra-file=$root" --database=$restore -e "source $sourceFile"
if($LASTEXITCODE -ne 0){throw 'Restauration recette echouee'}
$query='SELECT produit_id,numero,quantite FROM lot ORDER BY produit_id,numero; SELECT DATE(date_heure),COUNT(*),SUM(total) FROM vente GROUP BY DATE(date_heure);'
$before=(& $client "--defaults-extra-file=$root" --database=$base --batch -e $query) -join "`n"
$after=(& $client "--defaults-extra-file=$root" --database=$restore --batch -e $query) -join "`n"
if($before -ne $after){throw 'T07 restauration differente'}
Write-Output 'T07: sauvegarde restauree, quantites et totaux identiques.'

