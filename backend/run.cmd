@echo off
setlocal
title Center GO Backend
rem Center GO backend launcher (double-click or run from terminal)
rem
rem   run.cmd        -> http://127.0.0.1:8080
rem   run.cmd 9090   -> http://127.0.0.1:9090

cd /d "%~dp0"

rem Check that the local MySQL84 Windows service is running (non-fatal).
sc query MySQL84 2>nul | findstr /I "RUNNING" >nul
if errorlevel 1 (
  echo Note: MySQL84 service does not appear to be running. Start it in Services if the console shows Database unreachable.
)

set "JAVAC=javac"
set "JAVA=java"
if defined JAVA_HOME (
  set "JAVAC=%JAVA_HOME%\bin\javac.exe"
  set "JAVA=%JAVA_HOME%\bin\java.exe"
)

echo Compiling Center GO backend...
if not exist "out" mkdir "out"
"%JAVAC%" --release 17 -d out src\centergo\*.java
if errorlevel 1 (
  echo.
  echo Compilation failed. Check that JDK 17+ is installed.
  echo %CMDCMDLINE% | find /i "/c" >nul && pause
  exit /b 1
)

set "PORT=%~1"
if "%PORT%"=="" set "PORT=8080"

echo Starting Center GO on http://127.0.0.1:%PORT% ...
"%JAVA%" -cp "out;lib\*" centergo.Server "%PORT%" "%~dp0..\frontend"
set "CODE=%ERRORLEVEL%"
if not "%CODE%"=="0" (
  echo.
  echo Center GO stopped with exit code %CODE%.
  echo %CMDCMDLINE% | find /i "/c" >nul && pause
  exit /b %CODE%
)
