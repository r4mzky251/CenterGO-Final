@echo off
setlocal
title Center GO — Database Importer
cd /d "%~dp0"
echo Importing center_go_dump.sql into local MySQL...
set "MYSQL=mysql"
if exist "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" (
  set "MYSQL=C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe"
)
"%MYSQL%" --defaults-extra-file="app.ini" < "center_go_dump.sql"
if errorlevel 1 (
  echo Import failed. Make sure MySQL 8.4 is running and database\app.ini has valid credentials.
  pause
  exit /b 1
)
echo Database center_go imported successfully!
pause
