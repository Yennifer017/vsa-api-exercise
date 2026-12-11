@REM ----------------------------------------------------------------------------
@REM Maven Wrapper (script-only) para Windows.
@REM Lee la version de Maven desde .mvn\wrapper\maven-wrapper.properties,
@REM la descarga la primera vez en %USERPROFILE%\.m2\wrapper\dists y ejecuta mvn.
@REM ----------------------------------------------------------------------------
@echo off
setlocal EnableExtensions

set "APP_HOME=%~dp0"
if "%APP_HOME:~-1%"=="\" set "APP_HOME=%APP_HOME:~0,-1%"
set "PROPS_FILE=%APP_HOME%\.mvn\wrapper\maven-wrapper.properties"

if not exist "%PROPS_FILE%" (
  echo mvnw: no se encontro %PROPS_FILE% 1>&2
  exit /b 1
)

set "DIST_URL="
for /f "usebackq tokens=1,* delims==" %%A in ("%PROPS_FILE%") do (
  if "%%A"=="distributionUrl" set "DIST_URL=%%B"
)
if not defined DIST_URL (
  echo mvnw: distributionUrl no esta definido en %PROPS_FILE% 1>&2
  exit /b 1
)

for %%F in ("%DIST_URL%") do set "DIST_FILE=%%~nxF"
set "DIST_NAME=%DIST_FILE:.zip=%"
set "MAVEN_DIR_NAME=%DIST_NAME:-bin=%"

if not defined MAVEN_USER_HOME set "MAVEN_USER_HOME=%USERPROFILE%\.m2"
set "INSTALL_DIR=%MAVEN_USER_HOME%\wrapper\dists\%DIST_NAME%"
set "MAVEN_HOME_DIR=%INSTALL_DIR%\%MAVEN_DIR_NAME%"
set "ZIP_FILE=%INSTALL_DIR%\%DIST_FILE%"

if exist "%MAVEN_HOME_DIR%\bin\mvn.cmd" goto run

echo Descargando Maven desde %DIST_URL% 1>&2
if not exist "%INSTALL_DIR%" mkdir "%INSTALL_DIR%"
powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; $ProgressPreference = 'SilentlyContinue'; Invoke-WebRequest -UseBasicParsing -Uri '%DIST_URL%' -OutFile '%ZIP_FILE%'; Expand-Archive -Force -Path '%ZIP_FILE%' -DestinationPath '%INSTALL_DIR%'; Remove-Item -Force '%ZIP_FILE%'"
if errorlevel 1 (
  echo mvnw: fallo la descarga o extraccion de Maven 1>&2
  exit /b 1
)

:run
set "MAVEN_PROJECTBASEDIR=%APP_HOME%"
call "%MAVEN_HOME_DIR%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
