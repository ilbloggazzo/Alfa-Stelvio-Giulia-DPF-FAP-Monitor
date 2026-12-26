$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
Set-Location $PSScriptRoot
$tools = Join-Path $env:LOCALAPPDATA 'StelvioDPF-Build'
New-Item -ItemType Directory -Force $tools | Out-Null
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
function Get-Zip($url, $destination, $name) {
    $zip = Join-Path $tools "$name.zip"
    Write-Host "Download $name..."
    Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $zip
    New-Item -ItemType Directory -Force $destination | Out-Null
    Expand-Archive -Path $zip -DestinationPath $destination -Force
    Remove-Item $zip
}
try {
    $jdk = Join-Path $tools 'jdk'
    $java = Get-ChildItem $jdk -Filter java.exe -Recurse -ErrorAction SilentlyContinue | Where-Object { $_.Directory.Name -eq 'bin' } | Select-Object -First 1
    if (!$java) {
        Get-Zip 'https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse' $jdk 'jdk17'
        $java = Get-ChildItem $jdk -Filter java.exe -Recurse | Where-Object { $_.Directory.Name -eq 'bin' } | Select-Object -First 1
    }
    if (!$java) { throw 'Java 17 non trovato.' }
    $env:JAVA_HOME = $java.Directory.Parent.FullName
    $env:Path = "$($java.Directory.FullName);$env:Path"
    $sdk = Join-Path $tools 'android-sdk'
    $sdkmanager = Join-Path $sdk 'cmdline-tools\latest\bin\sdkmanager.bat'
    if (!(Test-Path $sdkmanager)) {
        $tempSdk = Join-Path $tools 'sdk-extract'
        Get-Zip 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip' $tempSdk 'android-command-line-tools'
        $latest = Join-Path $sdk 'cmdline-tools\latest'
        New-Item -ItemType Directory -Force $latest | Out-Null
        Copy-Item (Join-Path $tempSdk 'cmdline-tools\*') $latest -Recurse -Force
    }
    $env:ANDROID_HOME = $sdk
    $env:ANDROID_SDK_ROOT = $sdk
    Write-Host 'Android SDK: leggere e accettare le licenze richieste per proseguire.'
    & $sdkmanager "--sdk_root=$sdk" --licenses
    if ($LASTEXITCODE -ne 0) { throw 'Accettazione licenze non riuscita.' }
    & $sdkmanager "--sdk_root=$sdk" 'platforms;android-35' 'build-tools;35.0.0' 'build-tools;34.0.0' 'platform-tools'
    if ($LASTEXITCODE -ne 0) { throw 'Installazione Android SDK non riuscita.' }
    $gradle = Join-Path $tools 'gradle-8.7\bin\gradle.bat'
    if (!(Test-Path $gradle)) { Get-Zip 'https://services.gradle.org/distributions/gradle-8.7-bin.zip' $tools 'gradle-8.7' }
    $expected='097522605315698af1488e0ceb41970b5d0764066071f12abe300bfdc4013a48'
    $keys=@()
    if($env:STELVIO_DEBUG_KEYSTORE){ $keys+=$env:STELVIO_DEBUG_KEYSTORE }
    if($env:ANDROID_USER_HOME){ $keys+=(Join-Path $env:ANDROID_USER_HOME 'debug.keystore') }
    $keys+=(Join-Path $env:USERPROFILE '.android\debug.keystore')
    $key=$null
    $cert=Join-Path $tools ('public-'+[guid]::NewGuid().ToString()+'.der')
    foreach($candidate in ($keys | Select-Object -Unique)){
        if(!(Test-Path -LiteralPath $candidate -PathType Leaf)){continue}
        & (Join-Path $env:JAVA_HOME 'bin\keytool.exe') -exportcert -keystore $candidate -alias androiddebugkey -storepass android -file $cert
        if($LASTEXITCODE -eq 0 -and (Test-Path -LiteralPath $cert)){
            $digest=(Get-FileHash -LiteralPath $cert -Algorithm SHA256).Hash
            Remove-Item -LiteralPath $cert
            if($digest -eq $expected){$key=(Resolve-Path -LiteralPath $candidate).Path;break}
        }
    }
    if(!$key){throw 'Firma ufficiale non trovata. Indica il percorso del debug.keystore originale in STELVIO_DEBUG_KEYSTORE. Non disinstallare la versione attuale.'}
    Write-Host 'Certificato corrispondente alla 2.2.12 ufficiale.' -ForegroundColor Green
    $aar=Join-Path $PSScriptRoot 'app\libs\aauto.aar'
    $sdkHash='b7509a5a54672a9bd4e822c8aec8f722c26e71a4a6710c502b53b26c41c81c04'
    New-Item -ItemType Directory -Force (Split-Path -Parent $aar) | Out-Null
    if(!(Test-Path $aar)){
        $cached=Join-Path $tools 'aauto-06a0b7b.aar'
        if(!(Test-Path $cached) -or (Get-FileHash $cached -Algorithm SHA256).Hash -ne $sdkHash) {
            Invoke-WebRequest -UseBasicParsing -Uri 'https://raw.githubusercontent.com/wthrajat/android-auto-torque/06a0b7bb9d6fa4fd133cf4987eb4f1a9f317c6fe/lib/aauto.aar' -OutFile $cached
        }
        if((Get-FileHash $cached -Algorithm SHA256).Hash -ne $sdkHash){throw 'SDK di proiezione non valido.'}
        Copy-Item $cached $aar
    }
    if((Get-FileHash $aar -Algorithm SHA256).Hash -ne $sdkHash){throw 'SDK di proiezione inatteso.'}
    Write-Host 'Compilazione ufficiale 2.2.57 (97)...'
    & $gradle --no-daemon "-PexistingDebugKey=$key" :app:assembleRelease
    if($LASTEXITCODE -ne 0){throw 'Compilazione Gradle non riuscita.'}
    $dir=Join-Path $PSScriptRoot 'app\build\outputs\apk\release'
    $meta=Get-Content -LiteralPath (Join-Path $dir 'output-metadata.json') -Raw | ConvertFrom-Json
    $e=$meta.elements[0]
    if($meta.applicationId -ne 'it.stelvio.dpf' -or $e.versionCode -ne 97 -or $e.versionName -ne '2.2.57' -or $e.outputFile -ne 'app-release.apk'){throw 'Identita o versione APK errata.'}
    $apk=Join-Path $dir 'app-release.apk'
    $signed=& (Join-Path $sdk 'build-tools\35.0.0\apksigner.bat') verify --verbose --print-certs $apk
    if($LASTEXITCODE -ne 0 -or ($signed -join "`n") -notmatch "certificate SHA-256 digest:\s*$expected"){throw 'Firma finale non corrispondente al certificato ufficiale.'}
    $out=Join-Path $PSScriptRoot 'Stelvio_Giulia_DPF_FAP_Monitor_2.2.57.apk'
    Copy-Item -LiteralPath $apk -Destination $out -Force
    if((Get-FileHash $out).Hash -ne (Get-FileHash $apk).Hash){throw 'Errore nella copia APK.'}
    Write-Host "APK firmato e verificato: $out" -ForegroundColor Green
    try {
        $publish=Join-Path $PSScriptRoot 'FTP_UPLOAD'
        New-Item -ItemType Directory -Force $publish | Out-Null
        $file='Stelvio_Giulia_DPF_FAP_Monitor_2.2.57-97.apk'
        $dest=Join-Path $publish $file
        Copy-Item -LiteralPath $out -Destination $dest -Force
        $hash=(Get-FileHash $dest).Hash.ToLowerInvariant()
        if($hash -ne (Get-FileHash $apk).Hash){throw 'Copia FTP non valida.'}
        $notes=[IO.File]::ReadAllText((Join-Path $PSScriptRoot 'NOVITA_VERSIONE.txt')).Trim()
        $info=[ordered]@{versionCode=97;versionName='2.2.57';apk=$file;sha256=$hash;size=(Get-Item $dest).Length;notes=$notes}
        [IO.File]::WriteAllText((Join-Path $publish 'version.json'),($info|ConvertTo-Json),(New-Object System.Text.UTF8Encoding($false)))
        Write-Host 'FTP_UPLOAD pronto localmente. Nessun caricamento effettuato.'
    } catch {Write-Warning "APK pronto, preparazione FTP non riuscita. $($_.Exception.Message)"}
    exit 0
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}
