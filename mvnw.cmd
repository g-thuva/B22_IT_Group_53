@REM ----------------------------------------------------------------------------
@REM Minimal Maven launcher for Windows.
@REM Uses "mvn" if it is installed; otherwise downloads Apache Maven once into
@REM %USERPROFILE%\.m2\wrapper\dists and runs it from there.
@REM Usage: mvnw.cmd test        (same arguments as mvn)
@REM ----------------------------------------------------------------------------
@echo off
setlocal

set "MVN_VERSION=3.9.11"
set "MVN_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MVN_VERSION%"
set "MVN_CMD=%MVN_HOME%\apache-maven-%MVN_VERSION%\bin\mvn.cmd"
set "MVN_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MVN_VERSION%/apache-maven-%MVN_VERSION%-bin.zip"

where mvn >nul 2>nul
if not errorlevel 1 goto useInstalled

if exist "%MVN_CMD%" goto useDownloaded

echo Downloading Apache Maven %MVN_VERSION% ...
if not exist "%MVN_HOME%" mkdir "%MVN_HOME%"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri '%MVN_URL%' -OutFile '%MVN_HOME%\maven.zip'; Expand-Archive -Path '%MVN_HOME%\maven.zip' -DestinationPath '%MVN_HOME%' -Force; Remove-Item '%MVN_HOME%\maven.zip'"
if exist "%MVN_CMD%" goto useDownloaded
echo Could not download Maven. Install it manually from https://maven.apache.org/download.cgi
exit /b 1

:useInstalled
call mvn %*
goto end

:useDownloaded
call "%MVN_CMD%" %*

:end
exit /b %ERRORLEVEL%
