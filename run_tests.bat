@echo off
cd /d "%~dp0"
java -cp out TestRunner
if errorlevel 1 exit /b 1
java -cp out ResponseTest
pause
