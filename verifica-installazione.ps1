$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$sdk = Join-Path $env:LOCALAPPDATA 'StelvioDPF-Build\android-sdk'
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$signer = Join-Path $sdk 'build-tools\35.0.0\apksigner.bat'
$apk = Join-Path $PSScriptRoot 'Stelvio_Giulia_DPF_FAP_Monitor_2.2.15-beta-OilCAN.apk'
$tmp = Join-Path ([System.IO.Path]::GetTempPath()) ('stelvio-installed-' + [guid]::NewGuid().ToString() + '.apk')
try {
    foreach ($f in @($adb,$signer,$apk)) { if (!(Test-Path -LiteralPath $f)) { throw "File mancante: $f. Compila prima la 2.2.15." } }
    $jdk = Join-Path $env:LOCALAPPDATA 'StelvioDPF-Build\jdk'
    $java = Get-ChildItem $jdk -Filter java.exe -Recurse -ErrorAction SilentlyContinue | Where-Object { $_.Directory.Name -eq 'bin' } | Select-Object -First 1
    if ($java) { $env:JAVA_HOME = $java.Directory.Parent.FullName; $env:Path = "$($java.Directory.FullName);$env:Path" }
    function Get-Cert($file) {
        $output = @(& $signer verify --print-certs $file)
        if ($LASTEXITCODE -ne 0) { throw "Firma non valida: $file" }
        $digest = @($output | Where-Object { $_ -match '^Signer #\d+ certificate SHA-256 digest:' } | ForEach-Object { ($_ -split ':',2)[1].Trim().ToLowerInvariant() } | Sort-Object)
        if ($digest.Count -eq 0) { throw 'Impossibile leggere il certificato SHA-256.' }
        return ($digest -join ',')
    }
    & $adb devices
    $device = (& $adb get-state)
    if ($LASTEXITCODE -ne 0 -or $device -ne 'device') { throw 'Collega un solo telefono via USB, abilita Debug USB e conferma autorizzazione sul display.' }
    $paths = @(& $adb shell pm path it.stelvio.dpf)
    $base = $paths | Where-Object { $_ -match '^package:.*\/base\.apk\s*$' } | Select-Object -First 1
    if (!$base) { throw 'Pacchetto it.stelvio.dpf non trovato sul telefono. Nessun dato modificato.' }
    & $adb pull (($base -replace '^package:','').Trim()) $tmp
    if ($LASTEXITCODE -ne 0) { throw 'Lettura APK installato non riuscita.' }
    $old = Get-Cert $tmp; $new = Get-Cert $apk
    Write-Host "SHA-256 installato: $old"
    Write-Host "SHA-256 nuovo:      $new"
    & $adb shell dumpsys package it.stelvio.dpf | Select-String 'versionCode=|versionName=' | Select-Object -First 4
    Write-Host 'Versione nuova: versionCode 55 (2.2.15-beta)'
    if ($old -ne $new) { Write-Host 'FIRME DIVERSE: non disinstallare. Recupera il debug.keystore originale.' -ForegroundColor Red; exit 2 }
    Write-Host 'FIRME COINCIDENTI.' -ForegroundColor Green
    $answer = Read-Host 'Vuoi provare l aggiornamento tramite ADB (mantiene i dati; nessun downgrade)? [s/N]'
    if ($answer -match '^[sS]$') { & $adb install -r $apk; if ($LASTEXITCODE -ne 0) { throw 'Installazione non riuscita: copia il codice di errore qui sopra.' } }
} catch { Write-Host $_.Exception.Message -ForegroundColor Red; exit 1 }
finally { Remove-Item -LiteralPath $tmp -Force -ErrorAction SilentlyContinue }
