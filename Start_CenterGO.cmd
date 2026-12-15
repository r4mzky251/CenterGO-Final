@echo off
setlocal
title Center GO — Municipal Barangay Health and Emergency Information System
rem One-click launcher using the packaged executable JAR (dist\CenterGO.jar)
rem Usage:
rem   Start_CenterGO.cmd          -> http://127.0.0.1:8080
rem   Start_CenterGO.cmd 9090     -> http://127.0.0.1:9090

cd /d "%~dp0"

set "PORT=%~1"
if "%PORT%"=="" set "PORT=8080"

rem Check MySQL84 Windows service status (non-fatal)
sc query MySQL84 2>nul | findstr /I "RUNNING" >nul
if errorlevel 1 (
  echo [Note] MySQL84 service does not appear to be running.
  echo        Start MySQL84 in Windows Services if the console reports Database unreachable.
  echo.
)

set "JAVA=java"
if defined JAVA_HOME (
  if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
)

if not exist "dist\CenterGO.jar" (
  echo dist\CenterGO.jar not found. Falling back to backend\run.cmd...
  call "backend\run.cmd" "%PORT%"
  exit /b %ERRORLEVEL%
)

echo ============================================================================
echo   Center GO — Municipal Barangay Health and Emergency Information System
echo   Mabini Colleges, Inc. ^| CC 104 Data Structures and Algorithms in Java
echo ============================================================================
echo   Public Portal : http://127.0.0.1:%PORT%/
echo   Medicine Board: http://127.0.0.1:%PORT%/medicines/
echo   Admin Console : http://127.0.0.1:%PORT%/admin/
echo   Health Check  : http://127.0.0.1:%PORT%/api/health
echo   Press Ctrl+C to stop the server.
echo ============================================================================
echo.

"%JAVA%" -jar "dist\CenterGO.jar" "%PORT%" "%~dp0frontend"
set "CODE=%ERRORLEVEL%"
if not "%CODE%"=="0" (
  echo.
  echo Center GO stopped with exit code %CODE%.
  echo %CMDCMDLINE% | find /i "/c" >nul && pause
  exit /b %CODE%
)
