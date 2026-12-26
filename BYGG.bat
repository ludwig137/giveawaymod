@chcp 65001 >nul
@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo BYGGET MISSLYCKADES - ta en skärmbild av texten ovanför och skicka till Claude.
) else (
  echo.
  echo KLART! Lägg in filen donut-giveaway-1.1.1.jar i din launcher.
  start "" "build\libs"
)
pause
