@echo off
setlocal EnableExtensions
cd /d "%~dp0"
if exist ".env" (
  for /f "usebackq eol=# tokens=1,* delims==" %%A in (".env") do set "%%A=%%B"
)
set "APP_PORT=8080"
if defined ERRORBOOK_PORT set "APP_PORT=%ERRORBOOK_PORT%"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-app.ps1" -Port %APP_PORT%
echo.
pause
