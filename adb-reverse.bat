@echo off
set "ADB=adb"
where adb >nul 2>nul
if errorlevel 1 set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not exist "%ADB%" if defined ANDROID_HOME set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
for %%p in (8001 8002 8003 8004 8005 8006) do "%ADB%" reverse tcp:%%p tcp:%%p
"%ADB%" reverse --list