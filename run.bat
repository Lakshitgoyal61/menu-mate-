@echo off
REM ===============================================================
REM  Menu Mate - double-click to run.
REM  Before the first run: 1) run database.sql in MySQL Workbench
REM                        2) put your MySQL password in config.properties
REM ===============================================================
title Menu Mate
cd /d "%~dp0"

echo Compiling the Java code...
if exist out rmdir /s /q out
javac -d out -cp "lib/*" src\*.java
if errorlevel 1 (
    echo [ERROR] Compiling failed. You need the JDK - javac - version 17 or newer.
    pause
    exit /b 1
)

start "" /b powershell -NoProfile -WindowStyle Hidden -Command "for ($i=0; $i -lt 60; $i++) { try { (New-Object Net.Sockets.TcpClient('localhost',8081)).Close(); Start-Process 'http://localhost:8081'; break } catch { Start-Sleep 1 } }"

echo Starting Menu Mate on http://localhost:8081  (close this window to stop)
java -cp "out;lib/*" Main
pause
