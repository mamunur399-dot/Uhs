$ErrorActionPreference = 'Stop'

$AppDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$HtmlPath = Join-Path $AppDir 'Uttargram_School_Software.html'
$IconPath = Join-Path $AppDir 'assets\school_logo.ico'
$DataDir = Join-Path $env:LOCALAPPDATA 'UttargramSchoolApp'

if (-not (Test-Path $HtmlPath)) {
    Write-Error "Uttargram_School_Software.html not found at $HtmlPath"
    exit 1
}

if (-not (Test-Path $DataDir)) {
    New-Item -ItemType Directory -Path $DataDir -Force | Out-Null
}

$FileUri = ([System.Uri]$HtmlPath).AbsoluteUri

$Candidates = @(
    "$env:ProgramFiles(x86)\Microsoft\Edge\Application\msedge.exe",
    "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe",
    "$env:ProgramFiles\Google\Chrome\Application\chrome.exe",
    "$env:ProgramFiles(x86)\Google\Chrome\Application\chrome.exe"
)

$BrowserExe = $Candidates | Where-Object { Test-Path $_ } | Select-Object -First 1

$WshShell = New-Object -ComObject WScript.Shell
$DesktopDir = [Environment]::GetFolderPath('Desktop')
$StartMenuDir = Join-Path ([Environment]::GetFolderPath('Programs')) 'Uttargram School'
if (-not (Test-Path $StartMenuDir)) {
    New-Item -ItemType Directory -Path $StartMenuDir -Force | Out-Null
}

$ShortcutTargets = @(
    (Join-Path $DesktopDir 'Uttargram School.lnk'),
    (Join-Path $StartMenuDir 'Uttargram School.lnk')
)

foreach ($LnkPath in $ShortcutTargets) {
    $Shortcut = $WshShell.CreateShortcut($LnkPath)
    if ($BrowserExe) {
        $Shortcut.TargetPath = $BrowserExe
        $Shortcut.Arguments = "--app=""$FileUri"" --user-data-dir=""$DataDir"" --window-size=1280,820"
    } else {
        $Shortcut.TargetPath = Join-Path $AppDir 'Start_Uttargram_School.bat'
    }
    $Shortcut.WorkingDirectory = $AppDir
    $Shortcut.Description = 'Uttargram B/L High School Desktop Software'
    if (Test-Path $IconPath) {
        $Shortcut.IconLocation = "$IconPath,0"
    }
    $Shortcut.Save()
}

Write-Host "Desktop and Start Menu shortcuts created successfully for Uttargram School." -ForegroundColor Green
