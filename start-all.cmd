@echo off
setlocal
start "mall-backend" cmd /c "%~dp0start-backend.cmd"
start "mall-admin" cmd /c "%~dp0start-admin.cmd"
echo Backend: http://localhost:8080
echo Admin  : http://localhost:5173  (admin / admin123)