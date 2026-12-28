@echo off
cd /d "%~dp0"
chcp 65001 >nul
set "JAVA=java"
if exist "runtime\bin\java.exe" set "JAVA=runtime\bin\java.exe"
"%JAVA%" -Dfile.encoding=UTF-8 -cp MoonRing.jar com.ui.Main
pause
