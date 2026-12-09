@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -d out -sourcepath src src/Main.java TestRunner.java
if errorlevel 1 (
    echo Compilation failed.
    pause
    exit /b 1
)
echo Compilation successful.
pause
