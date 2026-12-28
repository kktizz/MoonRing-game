@echo off
cd /d "%~dp0"
set "JAVA=java"
if exist "runtime\bin\java.exe" set "JAVA=runtime\bin\java.exe"
"%JAVA%" -jar MoonRing.jar --trial
if errorlevel 1 pause

