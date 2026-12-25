@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0compila-apk.ps1"
if errorlevel 1 (
 echo Errore di compilazione. Leggi il messaggio qui sopra.
 pause
 exit /b 1
)
echo APK pronto in questa cartella: Stelvio_Giulia_DPF_FAP_Monitor_2.2.53.apk
explorer.exe /select,"%~dp0Stelvio_Giulia_DPF_FAP_Monitor_2.2.53.apk"
pause
