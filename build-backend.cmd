@echo off
setlocal
cd /d "%~dp0\server"

if not defined JAVA_HOME if exist "%USERPROFILE%\.jdks\openjdk-21.0.2" set "JAVA_HOME=%USERPROFILE%\.jdks\openjdk-21.0.2"

set "MVN_CMD=mvn"
if exist "D:\apache-maven-3.8.4\bin\mvn.cmd" set "MVN_CMD=D:\apache-maven-3.8.4\bin\mvn.cmd"

call "%MVN_CMD%" -o -llr -DskipTests package
if errorlevel 1 (
  echo.
  echo [WARN] Offline build failed. Retrying with network access...
  call "%MVN_CMD%" -DskipTests package
)
pause