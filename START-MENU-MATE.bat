@echo off
REM ===================================================================
REM  Menu Mate - ONE CLICK START
REM  First time: asks your MySQL password, creates the database itself.
REM  After that: just starts the website and opens the browser.
REM ===================================================================
title Menu Mate
cd /d "%~dp0"
set "MYSQL=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
set "FIND=%SystemRoot%\System32\find.exe"
set "FINDSTR=%SystemRoot%\System32\findstr.exe"

REM --- already running? just open the browser ---
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient('localhost',8081)).Close(); exit 0 } catch { exit 1 }"
if not errorlevel 1 (
    start "" http://localhost:8081
    exit /b 0
)

if not exist "%MYSQL%" (
    echo [ERROR] MySQL was not found at %MYSQL%
    pause
    exit /b 1
)

REM --- make sure MySQL is running ---
sc query MySQL80 | "%FIND%" "RUNNING" >nul
if errorlevel 1 (
    echo MySQL is not running. Trying to start it...
    net start MySQL80 >nul 2>nul
    sc query MySQL80 | "%FIND%" "RUNNING" >nul
    if errorlevel 1 (
        echo [ERROR] Please start MySQL: Windows Search - "Services" - MySQL80 - Start. Then run this file again.
        pause
        exit /b 1
    )
)

REM --- MySQL password: saved in config.properties after the first time ---
set "PW="
for /f "usebackq tokens=1,* delims==" %%a in (`""%FINDSTR%" /b "db.password=" config.properties"`) do set "PW=%%b"
if "%PW%"=="your_mysql_password" set "PW="
set TRIES=0

:checkPassword
if not defined PW set /p "PW=Type your MySQL password (the one you use in MySQL Workbench) and press Enter: "
set "MYSQL_PWD=%PW%"
"%MYSQL%" -u root -e "SELECT 1" >nul 2>nul
if not errorlevel 1 goto passwordOk
set /a TRIES+=1
echo Wrong password, please try again.
set "PW="
if %TRIES% GEQ 3 (
    echo [ERROR] Could not log in to MySQL.
    pause
    exit /b 1
)
goto checkPassword

:passwordOk
REM save the password so you are not asked again
powershell -NoProfile -Command "(Get-Content config.properties) -replace '^db.password=.*', ('db.password=' + $env:MYSQL_PWD) | Set-Content config.properties"

REM --- create the database the first time (runs database.sql) ---
"%MYSQL%" -u root -e "USE menumate" >nul 2>nul
if errorlevel 1 (
    echo Creating the menumate database from database.sql ...
    "%MYSQL%" -u root < database.sql
    if errorlevel 1 (
        echo [ERROR] database.sql could not be run.
        pause
        exit /b 1
    )
)
set "MYSQL_PWD="

REM --- compile and start the website (opens the browser) ---
call "%~dp0run.bat"
