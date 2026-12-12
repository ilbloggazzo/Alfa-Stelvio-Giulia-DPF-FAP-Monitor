@echo off
cd /d "%~dp0"
if not exist "%~dp0compila-apk.ps1" (
 echo Estrarre tutti i file dello ZIP prima di avviare.
 pause
 exit /b 1
)
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0compila-apk.ps1"
set "RC=%ERRORLEVEL%"
if "%RC%"=="2" (
 echo APK compilato. Preparazione FTP da riprovare con PREPARA_FTP.bat.
) else if not "%RC%"=="0" (
 echo Compilazione non riuscita. Leggere il messaggio di errore.
)
pause
exit /b %RC%
