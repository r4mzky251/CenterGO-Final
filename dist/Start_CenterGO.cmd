@echo off
setlocal
title Center GO — Executable JAR Launcher
cd /d "%~dp0"
set "PORT=%~1"
if "%PORT%"=="" set "PORT=8080"
set "JAVA=java"
if defined JAVA_HOME (
  if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
)
echo Starting Center GO from dist\CenterGO.jar on http://127.0.0.1:%PORT% ...
"%JAVA%" -jar "CenterGO.jar" "%PORT%" "..\frontend"
set "CODE=%ERRORLEVEL%"
if not "%CODE%"=="0" (
  echo Center GO stopped with exit code %CODE%.
  echo %CMDCMDLINE% | find /i "/c" >nul && pause
  exit /b %CODE%
)
