@echo off
REM Copy this file to db-config.cmd and fill in your own database settings.
set "DB_HOST=127.0.0.1"
set "DB_PORT=3306"
set "DB_NAME=mall"
set "DB_USER=root"
set "DB_PASSWORD=change-me"
set "SERVER_PORT=8080"
REM set "JWT_SECRET=please-change-me-to-a-random-string-of-at-least-32-chars"
REM Optional: real WeChat mini program credentials
REM set "WECHAT_APPID="
REM set "WECHAT_SECRET="