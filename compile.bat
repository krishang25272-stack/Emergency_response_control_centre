@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -d out -sourcepath src src/Main.java src/ConsoleMain.java TestRunner.java ResponseTest.java
if errorlevel 1 (
    echo Compilation failed.
    pause
    exit /b 1
)
echo Compilation successful.
pause
