@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 --release 21 --module-path lib\win --add-modules javafx.controls -d out src\api\*.java src\server\*.java src\client\*.java
if errorlevel 1 (pause & exit /b 1)
copy /Y src\client\theme.css out\client\ >nul
