<div align="center">
  <img src="docs/images/logo.png" width="124" alt="DPF e FAP Monitor app icon">
  <h1>Alfa Stelvio / Giulia DPF &amp; FAP Monitor</h1>
  <p><strong>Rosso Alfa Pro</strong> · Android · OBD-II · DPF monitoring</p>
  <p>Monitoraggio intelligente del filtro antiparticolato / Diesel particulate filter monitoring</p>
  <a href="https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/releases/download/v2.2.6/Stelvio_Giulia_DPF_FAP_Monitor_2.2.6.apk"><img alt="Download APK 2.2.6 beta" src="https://img.shields.io/badge/DOWNLOAD_APK-2.2.6_BETA-C72535?style=for-the-badge&amp;logo=android&amp;logoColor=white"></a>
  <a href="https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/releases/download/v2.2.12-beta/Stelvio_Giulia_DPF_FAP_Monitor_2.2.12-beta-OilCAN.apk"><img alt="Download APK 2.2.12 beta" src="https://img.shields.io/badge/DOWNLOAD_APK-2.2.12_BETA-orange?style=for-the-badge&amp;logo=android&amp;logoColor=white"></a>
  <a href="https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/releases/tag/v2.2.9-beta"><img alt="Experimental APK 2.2.9 beta" src="https://img.shields.io/badge/EXPERIMENTAL_APK-2.2.9_BETA-orange?style=for-the-badge&amp;logo=android&amp;logoColor=white"></a>
  <a href="https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/releases"><img alt="All releases" src="https://img.shields.io/badge/ALL_RELEASES-GitHub-24292f?style=for-the-badge&amp;logo=github"></a>
  <p><img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84"> <img alt="Beta" src="https://img.shields.io/badge/Status-Beta-orange"> <img alt="GPL-3.0-only" src="https://img.shields.io/badge/License-GPL--3.0--only-blue"></p>
  <p><a href="#italiano">Italiano</a> · <a href="#english">English</a> · <a href="CHANGELOG.md">Changelog</a> · <a href="https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/issues">Issues</a></p>
</div>

> **2.2.12-beta — Oil Monitor Pro · sorgenti aggiornati / updated source code.** APK 2.2.12 disponibile come pre-release sperimentale; collaudo della nuova grafica ancora necessario. / 2.2.12 APK available as an experimental pre-release; the refreshed UI still requires testing.
>
> La 2.2.11 ha ricevuto risposte valide per tutti i parametri olio su Stelvio 2.2 diesel con bypass SGW; la corrispondenza delle misure con uno strumento indipendente e la compatibilità senza bypass restano da verificare. / The 2.2.11 received valid replies for all oil parameters on a Stelvio 2.2 diesel with SGW bypass; measurement accuracy and compatibility without bypass remain to be verified.

> **Branch sperimentale 2.2.14 / Experimental branch:** pressione e temperatura automatiche, intervallo minimo 5–60 s configurabile, off di default. FAP prioritario; verifica della stabilità necessaria. Gli APK pubblicati rimangono quelli precedenti. / Optional automatic oil pressure and temperature, adjustable 5–60 s minimum interval, off by default. DPF priority; testing required. Published APKs remain unchanged.

> **Dashboard 2.2.14:** sei parametri olio sotto AdBlue solo se Oil Monitor è abilitato; icone dedicate per i quattro riquadri FAP. / Six oil parameters below AdBlue only when Oil Monitor is enabled; dedicated icons for the four DPF tiles.

## Italiano

Applicazione Android indipendente per monitorare il FAP/DPF di Alfa Romeo Stelvio e Giulia 2.2 diesel attraverso un adattatore OBD compatibile. Nata per avvisare il conducente quando viene rilevata una rigenerazione, anche con l'app non in primo piano. Gratuita e senza pubblicità, con possibilità di sostegno volontario allo sviluppo.

### Funzionalità

| Area | Funzioni |
| --- | --- |
| Monitoraggio FAP | Intasamento, avanzamento della rigenerazione, temperatura, pressione differenziale e distanza dall'ultima rigenerazione, quando disponibili. |
| Avvisi | Connessione confermata, inizio/fine osservati e possibile interruzione della rigenerazione; voce, suono e vibrazione configurabili. Doppia vibrazione alla normale disconnessione OBD. |
| Connessione | Monitoraggio in background, riconnessione automatica, supporto BLE, Bluetooth classico SPP e Wi-Fi TCP (compatibilità da verificare). |
| Stato vettura | Batteria con icona a riempimento dinamico e livello AdBlue con memorizzazione dell'ultimo dato valido. |
| Storico | Registro delle rigenerazioni osservate, statistiche, esportazione CSV, backup/ripristino delle preferenze. |
| Diagnostica OBD | Lettura DTC confermati, in attesa e permanenti; descrizioni locali per codici comuni, ECU rispondenti, Freeze Frame se disponibile, storico e condivisione report. |
| Cancellazione DTC | Comando OBD-II Mode 04 con conferma manuale e verifiche di sicurezza, report precedente e scansione successiva. |
| Android Auto | Dashboard sperimentale a categorie FAP, Statistiche, Motore e Altro (host API 6+); layout e numero di riquadri dipendono dall'host. |
| Oil Monitor Pro | Pressione e temperatura CAN, livello ECU in mm, degrado olio, km dal/al cambio, min/max acquisizione e grafici degli ultimi 60 campioni manuali; test in sosta, disattivato di default. |
| Personalizzazione | Tema Rosso Alfa Pro, frequenze di lettura configurabili, widget Home, italiano e inglese (traduzione iniziale, non ancora completa). |
| Aggiornamenti | Controllo HTTPS integrato, verifica integrità e firma, installazione con conferma Android. |

### Compatibilità e requisiti

- Android 8.0 (API 26) o successivo.
- Alfa Romeo Stelvio / Giulia 2.2 diesel: i PID effettivamente disponibili dipendono dalla ECU e dalla configurazione della vettura.
- Vgate iCar Pro BLE 4.0: configurazione collaudata su Stelvio 2.2 diesel 160 CV del 2019. Bluetooth 3.0 SPP e altri lettori ELM327 compatibili restano da validare sul campo; Wi-Fi TCP sperimentale.
- Permessi Bluetooth, notifiche e funzionamento in background secondo le indicazioni dell'app e le restrizioni di Android. Non collegare contemporaneamente due app allo stesso adattatore.

### Installazione

1. Scarica l'APK ufficiale tramite il pulsante in alto o dalla pagina [Releases](https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/releases).
2. Autorizza l'installazione da quella sorgente in Android, se richiesto, e installa l'app. Per aggiornare, usa un APK con la stessa firma digitale, senza disinstallare la versione precedente.
3. A vettura ferma, seleziona il tipo di adattatore e il tuo dispositivo nelle impostazioni, concedi i permessi richiesti e avvia il monitoraggio.
4. Verifica che la centralina restituisca dati FAP reali. Un adattatore connesso non equivale a una lettura ECU confermata.

### Diagnostica e sicurezza

La lettura riguarda le ECU OBD-II relative alle emissioni che rispondono, non una scansione completa di ABS, airbag, cambio e Body Computer. La cancellazione può interessare tutte le ECU emissioni rispondenti: non elimina un singolo codice, non aggira SGW e può azzerare i monitor readiness e i Freeze Frame. I DTC permanenti possono restare. Eseguila solo dopo aver verificato/riparato il guasto, in sosta con quadro acceso, motore spento e velocità zero. L'app non forza la rigenerazione. Non sostituisce le spie, le istruzioni della vettura o una diagnosi professionale; non interagire con il telefono durante la guida.

Oil Monitor è una funzione sperimentale di sola lettura. Il test manuale resta in sosta; sul branch 2.2.14 la lettura automatica di pressione e temperatura è opzionale, sospesa durante rigenerazione o diagnosi. Non fornisce soglie MIN/MAX del livello, allarmi o una frequenza garantita. I dati non disponibili non vengono simulati. Vedi [procedura di collaudo](docs/OIL_MONITOR_TEST.md).

### Privacy

Le statistiche di prima parte usano un identificativo casuale pseudonimo per contare installazioni e attività giornaliera, versione app e livello API Android. Nella versione attuale vengono abilitate dopo l'informativa iniziale salvo disattivazione; si possono disattivare nelle impostazioni. Non vengono inviati i valori OBD, targa, telaio o posizione GPS tramite il modulo statistiche. Consulta l'[informativa](https://www.brunoriservice.it/dpf-monitor/analytics/privacy.php). La validazione giuridica del regime di raccolta e il collaudo dell'informativa restano a carico del gestore.

## English

An independent Android app for monitoring the diesel particulate filter on Alfa Romeo Stelvio and Giulia 2.2 diesel vehicles using a compatible OBD adapter. Designed to notify the driver when regeneration is detected, including while the app runs in the background. Free to use, ad-free, with optional support for development.

### Features

| Area | Features |
| --- | --- |
| DPF monitoring | Soot load, regeneration progress, temperature, differential pressure and distance since last regeneration, where supported. |
| Alerts | Confirmed connection, observed regeneration start/end and possible interruption; configurable speech, sound and vibration. Double vibration on normal OBD disconnect. |
| Connectivity | Background monitoring, automatic reconnection, BLE, classic Bluetooth SPP and Wi-Fi TCP support (device compatibility varies). |
| Vehicle status | Dynamic battery icon and last valid AdBlue level with persistent storage. |
| History | Observed regeneration history, statistics, CSV export and local settings backup/restore. |
| OBD diagnostics | Confirmed, pending and permanent DTCs; local descriptions for common codes, responding ECUs, available freeze-frame data, saved and shareable reports. |
| DTC clearing | OBD-II Mode 04 with manual confirmation, safety checks, a saved pre-clear report and post-clear scan. |
| Android Auto | Experimental DPF, Stats, Engine and More categories (host API 6+); layout and tile limits depend on the host. |
| Oil Monitor Pro | CAN pressure and temperature, ECU oil level in mm, degradation, distance since/until oil service, capture min/max and charts of the latest 60 manual samples; parked test, off by default. |
| Customisation | Rosso Alfa Pro styling, configurable polling intervals, home-screen widget, Italian and English (initial, partial translation). |
| Updates | Integrated HTTPS update checks, integrity/signature verification and Android installation confirmation. |

### Compatibility and requirements

- Android 8.0 (API 26) or newer.
- Alfa Romeo Stelvio / Giulia 2.2 diesel. Supported readings depend on the actual ECU and vehicle configuration.
- Vgate iCar Pro BLE 4.0 tested on a 2019 Stelvio 2.2 diesel 160 hp. Classic Bluetooth 3.0/SPP and other compatible ELM327 devices still require field testing; Wi-Fi TCP is experimental.
- Grant the necessary Android permissions and configure background operation as instructed. Do not connect two apps to the same adapter simultaneously.

### Installation

1. Download the official APK using the button above or the [Releases page](https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/releases).
2. If prompted, allow installation from the selected source. For updates, use an APK signed with the same certificate; do not uninstall the existing app.
3. While parked, select the adapter and transport in Settings, grant permissions and start monitoring.
4. Confirm real DPF data is received. A connected adapter alone does not establish a working ECU session.

### Diagnostics and safety

Diagnostics cover responding emissions-related OBD-II ECUs, not a full scan of ABS, airbags, transmission or body control modules. Mode 04 may clear DTCs from multiple responding emissions ECUs and may reset readiness monitors and erase freeze-frame data; it does not clear individual codes, bypass SGW or repair faults. Permanent DTCs may remain. Clear faults only after diagnosis/repair, while parked, ignition on and engine off. The app does not force regeneration. It is an informational tool, not a substitute for vehicle warnings, instructions or professional diagnosis. Do not operate the phone while driving.

Oil Monitor is an experimental read-only feature. Manual testing remains parked; the 2.2.14 branch offers optional automatic pressure and temperature acquisition, paused during regeneration or diagnostics. No oil-level MIN/MAX thresholds, alerts or guaranteed sample rate. Unavailable readings are not simulated. See the [test procedure](docs/OIL_MONITOR_TEST.md).

### Privacy

First-party usage analytics use a random pseudonymous identifier to count installations and daily activity, app version and Android API level. In this version analytics are enabled after the initial notice unless declined and can be disabled in Settings. The analytics module does not send vehicle sensor readings, licence plates, VIN or GPS location. See the [privacy notice](https://www.brunoriservice.it/dpf-monitor/analytics/privacy.php). Legal basis and notice compliance must be validated by the operator.

## Screenshot / Screenshots

<div align="center">
  <img src="docs/images/diagnostica-2.2.1.webp" alt="Real Android OBD diagnostics screen, version 2.2.1" width="280">
  <p><em>Diagnostica OBD · schermata reale v2.2.1, ritagliata per privacy / real earlier-version screenshot, cropped for privacy</em></p>
</div>

### Anteprima dashboard / Dashboard preview

<!-- dashboard-video-link:start -->
<div align="center">
  <img src="docs/images/anteprima-dashboard.gif" alt="Android Auto dashboard animated design preview - simulated data" width="960">
</div>

[Guarda o scarica il video MP4 / Watch or download the MP4](https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/releases/download/v2.2.9-beta/Anteprima_Android_Auto_2.2.8.mp4)
<!-- dashboard-video-link:end -->

*Anteprima grafica con dati simulati; la resa effettiva dipende dall'host Android Auto. / Design preview with simulated data; actual layout depends on the Android Auto host.*

Screenshot aggiornati della dashboard sul telefono: da aggiungere dopo il collaudo. / Updated phone dashboard screenshots: pending field testing.

## Sviluppo / Development

| Component | Requirement |
| --- | --- |
| Language | Java 17 |
| Android SDK | Compile/target 35; minimum 26 |
| Build | Gradle 8.7 (see project workflow) |
| Package | `it.stelvio.dpf` |
| Current source version | `2.2.14-beta` · versionCode 54 (experimental, APK pending) |

Su Windows, usare `COMPILA_APK.bat` con SDK/JDK configurati. Per aggiornare una copia ufficiale è necessaria la firma originale, che non è inclusa nel repository. Le build GitHub Actions con chiave debug diversa non sono aggiornamenti compatibili.

On Windows, run `COMPILA_APK.bat` with a configured SDK/JDK. Updating an official installation requires the original signing key, which is not included in the repository. GitHub Actions builds signed with a different debug key cannot update official installations.

See [CHANGELOG.md](CHANGELOG.md) for technical history and known limits. Report bugs through [GitHub Issues](https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/issues); remove personal information and vehicle identifiers from logs before sharing.

## Licenza / License

Source code: [GNU General Public License v3.0 only (GPL-3.0-only)](LICENSE). Third-party libraries retain their own licences. Names and trademarks belong to their respective owners; the code licence does not grant trademark rights or imply endorsement.

Progetto indipendente, non affiliato ad Alfa Romeo o Stellantis. / Independent project, not affiliated with Alfa Romeo or Stellantis.

<div align="center">
  <strong>Developed by Stefano Bruno · Bruno Ri Service</strong><br>
  <a href="https://www.brunoriservice.it/">brunoriservice.it</a>
</div>
