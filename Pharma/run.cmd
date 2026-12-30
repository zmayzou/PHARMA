@echo off
setlocal
cd /d "%~dp0"
if exist "dist\Pharma\Pharma.exe" (
 start "" /wait "dist\Pharma\Pharma.exe"
 exit /b
)
if not defined JAVA_HOME for /d %%J in ("C:\Program Files\Eclipse Adoptium\jdk-21*") do set "JAVA_HOME=%%~fJ"
if exist "%USERPROFILE%\JavaFX-Cours\outils\apache-maven-3.9.16\bin\mvn.cmd" (
 call "%USERPROFILE%\JavaFX-Cours\outils\apache-maven-3.9.16\bin\mvn.cmd" javafx:run
) else (
 call mvn javafx:run
)
if errorlevel 1 pause

