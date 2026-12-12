@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0prepara-ftp.ps1"
if errorlevel 1 echo Preparazione FTP non riuscita. Non pubblicare file vecchi.
pause
