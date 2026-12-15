@echo off
setlocal
title Center GO — Automated Test Suite
cd /d "%~dp0"
if not exist "out" mkdir "out"
if not exist "test-out" mkdir "test-out"
echo Compiling main backend sources...
javac --release 17 -d out src\centergo\*.java
if errorlevel 1 exit /b 1
echo Compiling test suite...
javac --release 17 -cp "out" -d test-out test\centergo\CenterGoTestSuite.java
if errorlevel 1 exit /b 1
echo.
if "%~1"=="" (
  java -cp "out;test-out" centergo.CenterGoTestSuite
) else (
  java -cp "out;test-out" centergo.CenterGoTestSuite "%~1"
)
