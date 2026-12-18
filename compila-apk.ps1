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
    $key = Join-Path $env:USERPROFILE '.android\debug.keystore'
    if ($env:ANDROID_USER_HOME) { $key = Join-Path $env:ANDROID_USER_HOME 'debug.keystore' }
    if ($env:STELVIO_DEBUG_KEYSTORE) { $key = $env:STELVIO_DEBUG_KEYSTORE }
    if (!(Test-Path -LiteralPath $key -PathType Leaf)) {
        throw "Chiave debug non trovata: $key. Recupera la chiave originale; non verra generata una nuova chiave automaticamente. Per usare un altro percorso imposta STELVIO_DEBUG_KEYSTORE."
    }
    $key = (Resolve-Path -LiteralPath $key).Path
    Write-Host "Chiave di firma: $key"
    $paypalFile = Join-Path $PSScriptRoot 'app\src\main\assets\paypal_link.txt'
    [System.IO.File]::WriteAllText($paypalFile,'https://paypal.me/stefanobruno92',(New-Object System.Text.UTF8Encoding($false)))
    Write-Host 'Test decodifica CAN e ripristino protocollo (simulati)...'
    $testDir = Join-Path $PSScriptRoot 'build\oil-smoke'
    New-Item -ItemType Directory -Force $testDir | Out-Null
    $srcDir = Join-Path $PSScriptRoot 'app\src\main\java\it\stelvio\dpf'
    $classes = @('Decoder','CarReading','PollSchedule','ExtraSensors','MonitorProtocol','OilProbe') | ForEach-Object { Join-Path $srcDir ($_+'.java') }
    $test = Join-Path $PSScriptRoot 'tests\OilSmoke.java'
    & (Join-Path $java.Directory.FullName 'javac.exe') '-encoding' 'UTF-8' '-d' $testDir @classes $test
    if ($LASTEXITCODE -ne 0) { throw 'Compilazione test Oil Monitor non riuscita.' }
    & $java.FullName '-cp' $testDir 'it.stelvio.dpf.OilSmoke'
    if ($LASTEXITCODE -ne 0) { throw 'Test Oil Monitor non superato.' }
    Write-Host 'Compilazione APK debug...'
    & $gradle --no-daemon "-PexistingDebugKey=$key" assembleDebug
    if ($LASTEXITCODE -ne 0) { throw 'Gradle ha restituito un errore.' }
    $apk = Join-Path $PSScriptRoot 'Stelvio_Giulia_DPF_FAP_Monitor_2.2.15-beta-AA-Dashboard.apk'
    Copy-Item 'app\build\outputs\apk\debug\app-debug.apk' $apk -Force
    & (Join-Path $sdk 'build-tools\35.0.0\apksigner.bat') verify --verbose --print-certs $apk
    if ($LASTEXITCODE -ne 0) { Remove-Item $apk; throw 'Firma APK non valida.' }
    Write-Host "APK compilato e firmato: $apk" -ForegroundColor Green
    & (Join-Path $PSScriptRoot 'prepara-ftp.ps1') -ApkPath $apk -SdkPath $sdk
    Write-Host 'Pacchetto FTP pronto. Prima prova APK sul telefono e Android Auto; non caricare automaticamente.' -ForegroundColor Yellow
    Write-Host "APK creato: $apk" -ForegroundColor Green
    exit 0
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}
