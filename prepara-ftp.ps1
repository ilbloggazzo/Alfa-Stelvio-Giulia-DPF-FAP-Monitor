param([string]$ApkPath, [string]$SdkPath)
$ErrorActionPreference = 'Stop'
if (!$SdkPath) { $SdkPath = Join-Path $env:LOCALAPPDATA 'StelvioDPF-Build\android-sdk' }
if (!$ApkPath) { $ApkPath = Join-Path $PSScriptRoot 'Stelvio_Giulia_DPF_FAP_Monitor_2.2.15-beta-AA-Dashboard.apk' }
if (!(Test-Path -LiteralPath $ApkPath -PathType Leaf)) { throw "APK non trovato: $ApkPath. Compila prima con COMPILA_APK.bat." }
$ApkPath = (Resolve-Path -LiteralPath $ApkPath).Path
$signer = Join-Path $SdkPath 'build-tools\35.0.0\apksigner.bat'
& $signer verify $ApkPath
if ($LASTEXITCODE -ne 0) { throw 'Firma APK non valida.' }
$hash = (Get-FileHash -LiteralPath $ApkPath -Algorithm SHA256).Hash.ToLowerInvariant()
$code = $null; $name = $null
# AGP output metadata is used only if the matching build output is byte-identical.
$dir = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug'
$meta = Join-Path $dir 'output-metadata.json'
if (Test-Path -LiteralPath $meta -PathType Leaf) {
    try {
        $m = Get-Content -LiteralPath $meta -Raw | ConvertFrom-Json
        if ($m.applicationId -eq 'it.stelvio.dpf') {
            foreach ($e in $m.elements) {
                if ($e.outputFile -notmatch '^[A-Za-z0-9._-]+\.apk$') { continue }
                $built = Join-Path $dir $e.outputFile
                if (!(Test-Path -LiteralPath $built -PathType Leaf)) { continue }
                if ((Get-FileHash -LiteralPath $built -Algorithm SHA256).Hash.ToLowerInvariant() -ne $hash) { continue }
                if ([string]$e.versionCode -notmatch '^[1-9][0-9]*$' -or [string]$e.versionName -notmatch '^[A-Za-z0-9][A-Za-z0-9._-]{0,60}$') { continue }
                $code = [int]$e.versionCode; $name = [string]$e.versionName
                Write-Host 'Metadati Gradle verificati con SHA-256 APK.'
                break
            }
        }
    } catch { Write-Host 'Metadati Gradle non utilizzabili: provo il manifest APK.' }
}
# Recovery for an APK copied into a fresh source directory. Use the actual manifest.
if ($null -eq $code) {
    foreach ($tool in @('aapt2.exe','aapt.exe')) {
        $exe = Join-Path $SdkPath "build-tools\35.0.0\$tool"
        if (!(Test-Path -LiteralPath $exe -PathType Leaf)) { continue }
        $lines = @(& $exe dump badging $ApkPath)
        $result = $LASTEXITCODE
        if ($result -ne 0) { Write-Host "$tool ha restituito codice $result"; continue }
        foreach ($line in $lines) {
            if ($line -notmatch '^\s*package:\s*') { continue }
            $p = [regex]::Match($line,"(?:^|\s)name='([^']+)'")
            $c = [regex]::Match($line,"(?:^|\s)versionCode='([1-9][0-9]*)'")
            $n = [regex]::Match($line,"(?:^|\s)versionName='([A-Za-z0-9][A-Za-z0-9._-]{0,60})'")
            if ($p.Success -and $p.Groups[1].Value -eq 'it.stelvio.dpf' -and $c.Success -and $n.Success) {
                $code = [int]$c.Groups[1].Value; $name = $n.Groups[1].Value; break
            }
        }
        if ($null -ne $code) { Write-Host "Metadati verificati tramite $tool."; break }
        Write-Host "Nessuna riga package valida da $tool."
    }
}
if ($null -eq $code -or !$name -or $name.Contains('..')) { throw 'Impossibile verificare nome pacchetto e versione APK. Nessun nuovo version.json generato.' }
$releaseFile = "Stelvio_Giulia_DPF_FAP_Monitor_$name-$code.apk"
$publish = Join-Path $PSScriptRoot 'FTP_UPLOAD'
$notes = [System.IO.File]::ReadAllText((Join-Path $PSScriptRoot 'NOVITA_VERSIONE.txt')).Trim()
if ($notes.Length -gt 4000) { throw 'Novita troppo lunghe (max 4000 caratteri).' }
New-Item -ItemType Directory -Force $publish | Out-Null
$dest = Join-Path $publish $releaseFile
Copy-Item -LiteralPath $ApkPath -Destination $dest -Force
if ((Get-FileHash -LiteralPath $dest -Algorithm SHA256).Hash.ToLowerInvariant() -ne $hash) { throw 'Copia APK non valida.' }
$manifest = [ordered]@{versionCode=$code;versionName=$name;apk=$releaseFile;sha256=$hash;size=(Get-Item -LiteralPath $dest).Length;notes=$notes}
[System.IO.File]::WriteAllText((Join-Path $publish 'version.json'),($manifest | ConvertTo-Json -Depth 3),(New-Object System.Text.UTF8Encoding($false)))
Write-Host "File pubblicazione FTP: $publish" -ForegroundColor Green
Write-Host "Versione $name ($code)"
Write-Host 'Carica prima il nuovo APK, poi version.json. Non caricare mai la chiave di firma.'
