@echo off
chcp 65001 >nul
title Uttargram B/L High School - Windows Desktop Software

set "APP_DIR=%~dp0"
set "APP_FILE=%APP_DIR%Uttargram_School_Software.html"
set "APP_URL=file:///%APP_FILE:\=/%"
set "DATA_DIR=%LOCALAPPDATA%\UttargramSchoolApp"

if not exist "%APP_FILE%" (
    echo [Error] Uttargram_School_Software.html not found in "%APP_DIR%".
    pause
    exit /b 1
)

if not exist "%DATA_DIR%" mkdir "%DATA_DIR%" >nul 2>&1

set "EDGE_X86=%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe"
set "EDGE_X64=%ProgramFiles%\Microsoft\Edge\Application\msedge.exe"
set "CHROME_X64=%ProgramFiles%\Google\Chrome\Application\chrome.exe"
set "CHROME_X86=%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe"

if exist "%EDGE_X86%" (
    start "" "%EDGE_X86%" --app="%APP_URL%" --user-data-dir="%DATA_DIR%" --window-size=1280,820
    exit /b 0
)

if exist "%EDGE_X64%" (
    start "" "%EDGE_X64%" --app="%APP_URL%" --user-data-dir="%DATA_DIR%" --window-size=1280,820
    exit /b 0
)

if exist "%CHROME_X64%" (
    start "" "%CHROME_X64%" --app="%APP_URL%" --user-data-dir="%DATA_DIR%" --window-size=1280,820
    exit /b 0
)

if exist "%CHROME_X86%" (
    start "" "%CHROME_X86%" --app="%APP_URL%" --user-data-dir="%DATA_DIR%" --window-size=1280,820
    exit /b 0
)

start "" "%APP_FILE%"
exit /b 0
