@echo off
cd /d "%~dp0"
javac src\*.java TestRunner.java
if errorlevel 1 pause & exit /b 1
echo Compilation successful.
pause
