@echo off
chcp 65001 >nul
title Install Uttargram School Desktop Shortcut
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0Install_Desktop_Shortcut.ps1"
if %errorlevel% equ 0 (
    echo.
    echo [Success] Desktop & Start Menu shortcut created! You can now open "Uttargram School" from your Desktop.
) else (
    echo.
    echo [Notice] Shortcut installation encountered a permission issue. You can still run Start_Uttargram_School.bat directly.
)
pause
