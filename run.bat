@echo off
cd /d "%~dp0"
java --module-path lib\win --add-modules javafx.controls -cp out client.Main
if errorlevel 1 pause
