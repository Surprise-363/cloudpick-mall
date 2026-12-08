@echo off
setlocal
cd /d "%~dp0"
if exist "%~dp0db-config.cmd" call "%~dp0db-config.cmd"

set "JAVA_EXE=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if not defined JAVA_HOME if exist "%USERPROFILE%\.jdks\openjdk-21.0.2\bin\java.exe" set "JAVA_EXE=%USERPROFILE%\.jdks\openjdk-21.0.2\bin\java.exe"

if not exist "%~dp0server\target\mall-server.jar" (
  echo [ERROR] Jar not found. Run build-backend.cmd first.
  pause
  exit /b 1
)

echo Starting mall-server on port %SERVER_PORT% ...
"%JAVA_EXE%" -jar "%~dp0server\target\mall-server.jar"
pause