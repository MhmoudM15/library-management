@echo off
setlocal
cd /d "%~dp0"
title Library Management System - DSA Project

echo ==========================================
echo   Library Management System (DSA)
echo ==========================================
echo.

where javac >nul 2>&1
if errorlevel 1 (
    echo ERROR: Java JDK was not found. Please install a JDK from https://adoptium.net/
    pause
    exit /b 1
)

if not exist bin mkdir bin

echo Compiling source files...
javac -d bin src\datastructures\*.java src\model\*.java src\util\*.java src\undo\*.java src\service\*.java src\ui\*.java
if errorlevel 1 (
    echo.
    echo ERROR: Compilation failed.
    pause
    exit /b 1
)

echo Launching application...
java -cp bin ui.MainFrame
endlocal
