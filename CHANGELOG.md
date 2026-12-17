# 2.2.15-beta — Fix compilation
- Fix duplicate labels variable in oil interval dialog; same Android Auto artwork as 2.2.14.

# 2.2.14-beta — Android Auto artwork experiment
- VersionCode 54. Rounded dark artwork, Alfa red icons and percentage arcs using existing host-compatible grid. Host controls placement, sizing and split screen. No OBD changes. Not a free-form dashboard.

# 2.2.13-beta — Oil Monitor automatico sperimentale
- VersionCode 53. Pressione e temperatura automatiche tramite cattura CAN passiva serializzata; intervallo minimo configurabile 5/10/15/30/60 s (default 5), con priorità FAP. Attivazione separata, off di default. Blocco in caso di errori o ripristino lento. Nessuna garanzia di campionamento esatto o continuo. Livello e manutenzione ancora manuali. Non pubblicare prima del collaudo.

# 2.2.12-beta — Restyling Oil Monitor
- VersionCode 52. Sei riquadri con icone Rosso Alfa, grafici compatti con punto singolo quando disponibile, formattazione km e pulsante test rosso. Nessun dato inventato. Letture, controlli in sosta e monitoraggio FAP invariati rispetto alla 2.2.11.

# 2.2.11-beta — Oil Monitor esteso
- VersionCode 51, base 2.2.10. Pressione e temperatura CAN, DID livello/degrado/manutenzione, min/max acquisizione, grafici campioni manuali e Android Auto. Test solo in sosta, nessuna soglia né allarme. Parametri non ancora validati su vettura; non pubblicare prima del collaudo.

# 2.2.6-beta — Ripresa monitoraggio dopo diagnosi

- VersionCode 46, base 2.2.5. La cancellazione è stata confermata funzionante dall’utente sulla Stelvio. Il codice DtcDiagnostics, il Mode 04 e i controlli di sicurezza restano invariati.
- Dopo una diagnosi realmente avviata, il worker ripristina la configurazione ELM327 con la medesima inizializzazione usata all’avvio, senza arrestare manualmente il servizio. Il polling viene riavviato con dati freschi. Se la comunicazione fallisce prima della ripresa FAP, il worker tenta una nuova connessione dopo 1,5 s anche in modalità manuale, una sola volta prima di tornare alle normali regole di riconnessione. Nessuna ripetizione automatica della cancellazione.
- A quadro acceso con motore spento, i PID FAP possono restare indisponibili: nessun dato simulato. Il registro distingue il ripristino della configurazione dalla successiva conferma delle letture reali. Conservati storico e risultati diagnostici.
- Nessuna modifica ad audio, BLE/SPP, AdBlue, lingua, Analytics o backend. Compilare e firmare sul PC originario. Collaudo Android e sulla vettura non effettuato in questo ambiente.

# 2.2.5-beta — Diagnostica, audio e lingua

- VersionCode 45, base 2.2.4. Mode 04 funzionale (18DB33F1) con ricezione automatica e timeout esteso, come da log Car Scanner. Risposte 78 provvisorie, 44 positive per ECU; report e nuova scansione. Restano obbligatorie risposte esplicite a zero per velocità e RPM: se non disponibili, non invia 04. Il comando riguarda le ECU OBD-II emissioni rispondenti; non aggira SGW e non ripara guasti.
- Audio: stream multimediale esplicito per TTS, gestione mute/volume con ripristino, coda invariata; rispettato Non disturbare. Da verificare in modalità vibrazione su Samsung.
- Impostazioni > Lingua: Italiano (default) / English. Traduzione iniziale di navigazione, controlli principali, notifiche e avvisi vocali; report diagnostici, alcuni messaggi dinamici e testi secondari ancora in italiano. Lingua salvata; il TTS cambia al prossimo avviso, se disponibile sul telefono.
- BLE/SPP, AdBlue, FAP e Analytics invariati. Nessun aggiornamento del backend. Compilare e firmare sul PC originario. Collaudare prima di pubblicare.

# 2.2.4-beta — Fix verifica condizioni cancellazione DTC

- VersionCode 44. Base 2.2.3. Il registro del 12/12/2026 mostra NO DATA sia per 010D sia per 010C. Il log Car Scanner precedente mostra risposte 410D e 410C della ECU motore all’indirizzo funzionale 18DB33F1. Non è confermata una lettura a motore spento in quel log.
- Se le verifiche fisiche non rispondono, ripete soltanto le letture con indirizzo funzionale. Richiede risposte esplicite a zero dalla ECU 10 per entrambi i PID; non ignora valori nonzero o risposte contrastanti. Ripristina indirizzo fisico prima del singolo Mode 04. Nessuna cancellazione in caso di dati mancanti, sessione scaduta o rigenerazione attiva; nessun bypass SGW.
- Anche la verifica di disponibilità diagnostica a motore spento può usare la lettura funzionale RPM, se quella fisica non è disponibile. Report con risposte fisiche e funzionali e risposta 04, se inviato.
- Nessun cambiamento a BLE, SPP, AdBlue, audio o Analytics; stessa firma e package. Nessun aggiornamento FTP del pannello. Smoke e DtcSmoke superati (inclusi fallback NO DATA, risposte contrastanti, ECU motore assente e giri nonzero). Nessun collaudo in auto né compilazione APK. Provare in sosta a quadro acceso, motore spento, dopo aver verificato/riparato il guasto.

# 2.2.3-beta — Compatibilità Bluetooth classico

- SPP: tentativo RFCOMM standard, fallback con API Android non autenticata solo per lettore già associato; timeout per tentativo e chiusura socket fallito. Interrompere Car Scanner prima della prova.
- Registro connessioni: esito RFCOMM, inizializzazione ELM e lettura ECU. Permette di distinguere gli errori.
- BLE e Wi-Fi invariati nelle modalità di collegamento; nessuna modifica a PID, DTC, audio o analytics. VersionCode 43, firma e package invariati.
- Compilazione APK e compatibilità fisica da verificare su Windows e Vgate BT3.0.

# 2.2.2-beta — Fix disponibilità cancellazione DTC

- VersionCode 42. Base 2.2.1, package e firma invariati. Il pulsante Cancella motore non dipende più dal flag persistente dtc_can_clear o da entrambe le categorie DTC già lette. È disponibile quando la ECU diagnostica risponde, FAP non attivo e nessuna operazione in corso. La UI spiega il motivo del blocco e distingue scansione recente da dati storici.
- Dopo conferma manuale, nuova scansione OBD e Freeze Frame se disponibile; report salvato prima di Mode 04. Almeno un DTC cancellabile della ECU motore deve essere confermato da una risposta valida 03 o 07. Nessun comando 04 se non risultano DTC motore cancellabili, se cambia sessione/profilo, si chiude la schermata o scade la richiesta. Controlli immediati di giri motore e velocità a zero invariati. Nessun bypass SGW, nessuna ripetizione automatica del comando.
- Risposta del Mode 04 conservata nel report anche se l'operazione non riesce; nuova scansione di verifica quando possibile. Un risultato parziale non dimostra l'assenza di guasti. Se persiste il problema, condividere il report completo, con le risposte 010D/010C/04 se presenti.
- Analytics e FTP PHP 7.4 invariati: nessun aggiornamento del pannello necessario. Conservare la password amministrativa privata già fornita nella 2.2/2.2.1; non è inclusa nuovamente in questo archivio. Non cambiare config.php o database.
- Test Java sintetici, non prova effettiva di cancellazione su auto. Compilare con la firma originale, installare sopra 2.2.1, provare in sosta con quadro acceso e motore spento, dopo aver verificato/riparato il guasto. Non pubblicare prima del collaudo.

# 2.2.1-beta — Statistiche predefinite attive

- VersionCode 41. Informativa al primo avvio: Continua mantiene il default attivo per installazioni senza scelta registrata; Disattiva statistiche lo spegne. Nessun invio prima dell’informativa. Le scelte di disattivazione ancora registrate sono rispettate, anche dopo una cancellazione riuscita. In 2.2 una cancellazione completata eliminava tutte le preferenze: una vecchia scelta così cancellata non è ricostruibile.
- Statistiche di prima parte, solo aggregati nel pannello, medesimo endpoint e schema. Non è un consenso implicito. Prima della distribuzione verificare e documentare applicabilità dell’esenzione analytics, base giuridica GDPR e informativa completa, gestione log IP e conservazione. Se non ricorrono le condizioni, utilizzare la 2.2 con consenso esplicito.
- Aggiornare privacy.php e admin.php dal pacchetto FTP PHP 7.4 dedicato; conservare config.php e database esistenti.
- Nessuna modifica a monitoraggio FAP, audio, AdBlue o diagnostica. Compilazione APK e collaudo hosting ancora necessari.

# 2.2-beta — Statistiche di utilizzo facoltative (Rosso Alfa Pro)

- VersionCode 40, package it.stelvio.dpf e firma originale invariati. Base 2.1.1 con il fix cancellazione DTC mantenuto.
- Impostazioni > Statistiche e privacy: consenso esplicito, disattivato di default, revoca con cancellazione sul server, stato invio e pulsante riprova. Nessuna nuova richiesta statistica se non attivata (salvo richiesta di cancellazione su revoca). Nessun popup di adesione automatico.
- Conteggio pseudonimo per installazione (codice casuale, non ID hardware); versione app, livello API Android, apertura app e monitoraggio FAP giornalieri. Il codice resta durante gli aggiornamenti, ma può cambiare dopo reinstallazione/revoca. L'app non trasmette valori OBD, targa, GPS o dati diagnostici.
- Invio asincrono HTTPS (fino a due invii riusciti/giorno, in caso di errore ritentativo dopo 15 minuti di uso). Conteggio del giorno UTC di ricezione; nessun recupero retroattivo offline. I dati del veicolo non escono dal telefono. Non modifica polling, audio o diagnostica.
- Il pannello richiede il pacchetto FTP separato, PHP 8.1+ con PDO MySQL, database e cron di pulizia. Prima di attivare la raccolta verificare l'informativa e configurare il server. La password privata iniziale del pannello è in PASSWORD_ANALYTICS_PRIVATA.txt: conservarla in luogo privato, NON caricarla sul web né distribuire i sorgenti con quel file.
- Test Java preesistenti Smoke e DtcSmoke superati. PHP: sintassi e validazione del payload verificate. Non sono stati eseguiti compilazione Android, collaudo HTTPS end-to-end con l'app reale o test su MySQL/hosting. La raccolta non misura tutte le installazioni e non rileva con certezza le disinstallazioni.

# 2.1.1 — Correzione accesso alla cancellazione DTC (beta)

- La diagnostica dispone di una sessione e una freschezza proprie; il dato FAP scaduto o assente a quadro acceso non blocca da solo l’accesso. Se il PID FAP non risponde e Guasti è aperta, verifica la risposta RPM OBD e mantiene il trasporto in modalità diagnostica solo se indica motore fermo. Il monitoraggio FAP resta non disponibile in questo caso, senza inventare dati.
- Rimangono obbligatori conferma manuale, scansione motore recente nella stessa sessione/profilo, nessuna rigenerazione rilevata, motore spento e velocità zero confermati dalla ECU immediatamente prima di Mode 04. Nessun comando ripetuto automaticamente, nessun bypass SGW. I motivi di blocco e risposte grezze sono distinti; report pre-cancellazione conservato.
- VersionCode 39, versionName 2.1.1-beta, package e configurazione firma invariati. Test Java dei moduli puri eseguiti; APK e collaudo sul veicolo da effettuare.

# 2.1 — Diagnostica OBD avanzata (beta)

- Scheda Guasti: scansione standard 03/07/0A con conteggi separati (occorrenze per ECU/stato), decodifica DTC P/C/B/U e descrizioni italiane locali per alcuni DTC comuni. Gli altri codici restano visibili senza descrizioni inventate. Risposte CAN 29 bit con header e ricomposizione ISO-TP per mittente, usando lo stesso indirizzo funzionale verificato per AdBlue. Un errore di trasporto, una risposta incompleta o NO DATA non sono interpretati come assenza di guasti. I risultati si limitano alle ECU emissioni che rispondono; non si tratta di una scansione completa delle centraline Alfa Romeo.
- Freeze Frame motore, fotogramma 00, se ci sono DTC motore confermati/in attesa: DTC associato, giri, velocità e refrigerante, se disponibili. Report con data, modello, codici, risposte grezze DTC e snapshot. Ultimi 20 report/eventi salvati localmente; condivisione manuale tramite Android. Risultati correnti legati al profilo e identificati come storici quando visualizzati.
- Cancellazione Mode 04 esclusivamente indirizzata alla ECU motore 10, non a tutte le centraline. Richiede scansione motore 03/07 valida con DTC cancellabili negli ultimi 5 minuti, stessa sessione/profilo, conferma manuale, quadro acceso, motore spento, velocità zero verificati da OBD, FAP inattivo e schermata Guasti in primo piano. Se il quadro acceso non consente letture FAP e RPM/velocità valide, la cancellazione resta bloccata. Non si può cancellare un singolo DTC. Il report viene archiviato prima del comando. Nessuna ripetizione automatica, nessuno sblocco SGW; la risposta positiva 44 è distinta da assenza risposta/rifiuto. Scansione successiva se la comunicazione lo consente; i DTC permanenti possono restare. La cancellazione può azzerare readiness ed eliminare Freeze Frame e non ripara il guasto.
- Operazioni manuali in sosta, nello stesso worker del monitoraggio, mai in parallelo ai PID FAP; possibili ritardi temporanei nella lettura durante le richieste diagnostiche. Se la pagina viene chiusa o si perde la connessione, non eseguire ulteriori richieste della sessione diagnostica. Ripristino header FAP e ATH0 in finally; se non riesce, normale riconnessione. Nessuna scansione automatica o modifica agli avvisi.
- Lettura/cancellazione specifica di ABS, airbag, Body Computer, cambio e altre ECU UDS, database proprietario Alfa e altri fotogrammi non implementati: richiedono dati specifici e collaudo. Nessun bypass o accesso SGW aggiunto. Per l'accesso autorizzato: https://www.technicalinformation.alfaromeo.com/tech-info-web/web/easyAccess.do
- VersionCode 38, versionName 2.1-beta. Package, firma, script Windows/FTP, AdBlue, batteria dinamica, audio e doppia vibrazione conservati. Test Java Smoke e DtcSmoke con risposte sintetiche; compilazione Android e collaudo reale non eseguiti. Compilare e installare privatamente, non pubblicare sul FTP prima del collaudo.

## Collaudo 2.1
1. Installare sopra 2.0.10, con chiave originale. Controllare monitoraggio, avvisi e AdBlue. In sosta e fuori rigenerazione, aprire Guasti e premere Leggi guasti. Confrontare lo stesso risultato con Car Scanner, disconnettendo prima l'altra app.
2. Verificare che NO DATA/accesso negato non siano visualizzati come zero, che i DTC mostrino ECU e categoria corretta e che report/storico persistano al riavvio. Verificare il ritorno alle normali letture FAP.
3. Verificare il blocco della cancellazione a motore acceso senza inviare Mode 04. Provare la cancellazione reale soltanto in presenza di guasti già diagnosticati/riparati, dopo aver salvato il report, con quadro acceso e motore spento, in sosta. Se compare accesso negato non aggirare SGW. Controllare scansione successiva e spie reali. Se esito incerto, non ripetere automaticamente la cancellazione.

# 2.0.10 — Doppia vibrazione uscita auto

- Alla normale perdita della connessione OBD dopo una sessione valida: due impulsi da 650 ms con pausa da 220 ms, senza voce, tono o modifica volume. Notifica visiva mantenuta. Rispetta le impostazioni vibrazione e disconnessione; canale nativo dedicato se vibrazione diretta disabilitata. Non rileva fisicamente l’uscita dall’auto.
- Possibile interruzione di rigenerazione, inizio, fine e connessione: avvisi invariati. Conservati batteria dinamica, AdBlue persistente e coda audio.
- VersionCode 37, versionName 2.0.10-beta. Test Java puri e collaudo Android sono distinti; compilare e provare su dispositivo.

# 2.0.9 — Batteria dinamica

- Dashboard e Motore: icona batteria riempita in proporzione alla percentuale IBS già disponibile; percentuale numerica e tensione conservate. Colori indicativi: verde 80–100%, verde chiaro 50–79%, arancione 25–49%, rosso sotto 25%; grigio e vuoto se dato assente, scaduto o disabilitato. Nessuna nuova lettura OBD.
- Android Auto: icona bitmap proporzionale nella riga esistente, senza aumentare il numero di righe; resa dipendente dall’host.
- Tutti i fix 2.0.8 AdBlue e audio conservati. Package, firma e script FTP invariati salvo aggiornamento versione/nomi file.
- VersionCode 36, versionName 2.0.9-beta. Test Java puri Smoke superati (riempimento, soglie, campioni non disponibili e regressioni AdBlue/FAP); XML verificati. Compilazione APK e verifica grafica su Samsung/Android Auto da eseguire sul PC e in vettura.

# 2.0.8 — AdBlue persistente e coda audio

- AdBlue: usa per primo l’header funzionale già riuscito nel log utente (ATSHDB33F1); prima lettura appena lo stato FAP è confermato inattivo e le letture FAP sono valide. Alternativa diretta al successivo intervallo se necessario. Decoder e ripristino header invariati. Nessuna nuova lettura durante rigenerazione attiva; intervalli personalizzati conservati.
- Ultimo campione valido salvato nelle preferenze insieme al timestamp e all’identità del profilo attivo (modello, adattatore, trasporto e data selezione). Disponibile anche a motore spento, dopo riavvio e durante rigenerazione, come ultimo dato con data/ora sul telefono e indicazione ultimo dato su Android Auto. Un cambio di profilo richiede una nuova lettura; i campioni senza identità delle versioni precedenti non vengono riutilizzati. Lettura disattivata: dato nascosto. Nessun valore simulato.
- Avvisi vocali/toni serializzati, senza interrompere un avviso precedente. Un solo tentativo aggiuntivo dopo 1,5 s per perdita focus, mancata autorizzazione, errore voce o timeout. Coda limitata a 12 e scadenza 30 s; vibrazioni restano immediate, rispetto modalità Non disturbare e ripristino volume. Android Auto può comunque limitare l'audio. Nessuna modifica al rilevatore Regen o alle soglie FAP.
- VersionCode 35, versionName 2.0.8-beta. Stesso pacchetto e procedura firma/FTP.
- Test Java puri superati: decoder C4 dal log, campione persistente dopo disconnessione, dato durante ciclo, invalidazione dopo cambio modello, dato disattivato. Coda audio Android, compilazione APK e collaudo vettura non verificati in questo ambiente. Provare privatamente prima di pubblicare.

# 2.0.7 — Notifiche pulite

- Rimossa la large icon dalle notifiche del servizio; small icon invariata.
- Titoli brevi e messaggi OBD leggibili; stato tecnico originale conservato nelle preferenze, log e avvisi vocali invariati.
- Correzione visualizzazione AdBlue 2.0.6 inclusa. VersionCode 34, versionName 2.0.7-beta.
- Test Java sintetici; APK da compilare e verificare sul telefono.

# 2.0.6 — Fix visualizzazione AdBlue

- Log reale 9 dicembre: ECU 01 risponde C4, pari a 76,862745%; query e decoder invariati.
- Campione e diagnostica pubblicati insieme. Una lettura senza dati non cancella il campione valido nella sessione. Dato vecchio o tentativo fallito: indicazione esplicita di ultimo dato; disconnessione/disattivazione: nessun valore corrente.
- Telefono e Android Auto utilizzano la stessa regola indipendente dalla validità istantanea dei dati FAP. Diagnostica riporta valore memorizzato, timestamp e stato visualizzazione.
- VersionCode 33, versionName 2.0.6-beta; package e firma invariati. Test Java sintetici; APK da compilare e collaudare in auto.

# 2.0.5 — Icona notifiche e nome FAP

- Icona piccola monocromatica ricavata dalla sagoma del logo approvato; logo principale invariato. Icona grande a colori nella notifica del servizio, secondo il layout Android.
- Nome Alfa Stelvio / Giulia DPF e FAP Monitor. VersionCode 32, versionName 2.0.5-beta. Nessuna modifica alle letture OBD o avvisi.
- Collaudo grafico Android e AdBlue ancora necessari; compilare con la chiave originale prima di pubblicare.

# 2.0.4 — Nuova icona Rosso Alfa Pro

- Logo approvato con croce e biscione, risorse PNG per cinque densità Android (108–432 px), angoli esterni trasparenti. Nome risorsa invariato: launcher, intestazione, splash e Android Auto utilizzano il nuovo logo.
- VersionCode 31, versionName 2.0.4-beta. Package, firma, preferenze, servizio OBD e correzione sperimentale AdBlue della 2.0.3 invariati.
- Compilare e installare privatamente sul PC originale; collaudare AdBlue e resa del logo prima di pubblicare via FTP.

# 2.0.3 — Correzione diagnostica AdBlue

- Prima richiesta fisica ATSHDA01F1 / 0185 senza suffisso; se fallisce, alterna indirizzo funzionale ATSHDB33F1 alla successiva lettura programmata. Nessuna richiesta aggiuntiva nello stesso slot. Solo ECU 18DAF101, identificata nel log; non sostituire con altre ECU.
- Ripristino header e formato FAP in finally. Registro diagnostico: ultimo tentativo, comandi e risposte, salvati localmente; nessun invio automatico.
- VersionCode 30, package e firma invariati. Test sintetici con frame reali del log; compatibilità in auto e compilazione Android ancora da collaudare.

# 2.0.2 — Nuovo nome

- Nome visibile: Alfa Stelvio / Giulia DPF e Fap Monitor, sia nel manifest applicazione sia nel servizio Android Auto. Il launcher può abbreviare il nome o mantenere un ordinamento personalizzato. Aggiornate anche le etichette di intestazione, widget, notifica e assistenza.
- VersionCode 29, versionName 2.0.2-beta. Package it.stelvio.dpf, icona, impostazioni, monitoraggio, avvisi e procedura di firma invariati.
- Compilare e pubblicare con la chiave originale, prima APK e poi version.json. Test sintetici Java; compilazione Android e ordinamento effettivo nel launcher da verificare.

# 2.0.1 — Impostazioni Rosso Alfa Pro

- VersionCode 28, versionName 2.0.1-beta. Menu impostazioni raggruppato a sezioni, icone, sottotitoli dinamici e sottomenu con ritorno. Tutte le funzioni precedenti conservate; accesso diretto alla personalizzazione delle frequenze e alle segnalazioni. Tema chiaro/scuro mantenuto.
- Frequenze: profili evidenziati e valori a destra dei cursori. Nessuna modifica alle frequenze, preferenze, servizio OBD, decoder, avvisi, updater o Android Auto. Il nuovo switch connessione automatica nelle impostazioni replica il comando esistente.
- Compilare e pubblicare con la stessa chiave, prima APK e poi version.json. Test sintetici Java, verifica Android e grafica su dispositivo ancora necessarie.

# 2.0 — Rosso Alfa Pro

- VersionCode 27, versionName 2.0-beta. Stessa firma, package, aggiornamenti HTTPS e script di pubblicazione verificati dall'utente sulla 1.9.1.
- Impostazioni: Frequenza aggiornamento, profili Rapido/Bilanciato/Risparmio, sette cursori, annullamento, salvataggio e ripristino. Preferenze conservate e incluse nel backup delle impostazioni. Bilanciato predefinito: 2,5 s intasamento e pausa progresso, 5 s temperatura e pressione, 15 s distanza, 60 s batteria (ciascun PID), 120 s AdBlue.
- Gli intervalli sono minimi, non scadenze garantite. Il progresso viene letto per primo a ogni ciclo con pausa configurabile 1–5 s; l'intasamento viene riletto se mancante e ai cambi di stato. Temperatura, pressione e distanza vengono aggiornate anche in transizione. Le interrogazioni sono seriali. Le letture opzionali mantengono lo slot condiviso con i sensori FAP; AdBlue solo a ciclo inattivo. Nessuna modifica alle classi decoder, Regen, DpfReady, AlertOutput, AppUpdater. Freschezza adattata agli intervalli per telefono, widget e Android Auto.
- Rimossa la modalità OLED e la relativa preferenza legacy; modalità chiara/scura normali mantenute. Segnalazioni e suggerimenti in un solo modulo, scelta della categoria, descrizione, inclusione facoltativa versione e profilo, bozza email a Stefano@brunoriservice.it. La diagnostica con anteprima e consenso rimane separata.
- Test Java sintetici; compilazione Android e verifica su vettura ancora necessarie. Il consumo energetico non è stato misurato. Compilare e pubblicare prima APK e poi version.json; aggiornare dalla 1.9.1, non disinstallare.

# 1.9.1 — collaudo aggiornamenti HTTPS

- VersionCode 26, versionName 1.9.1-beta. Solo numeri versione, etichette, nomi output e note release aggiornati; correzioni Kotlin e FTP della 1.9 mantenute.
- Compilare con la stessa chiave sul PC originale; caricare prima il nuovo APK e poi version.json. Lasciare la 1.9 installata sul telefono e verificare aggiornamenti in sosta. Pubblicazione rende la release disponibile a tutte le installazioni compatibili.
- Nessuna modifica funzionale. APK Android e installazione HTTPS da collaudare sul dispositivo.

# 1.9 — aggiornamenti HTTPS

- URL fisso: `https://www.brunoriservice.it/dpf-monitor/version.json`.
- Controllo automatico ogni 24 ore all'apertura (disattivabile), manuale nelle impostazioni. Nessun controllo con ECU collegata, Android Auto o app in background. Solo download esplicitamente richiesto; verifica SHA-256, dimensione, package, versionCode e certificato. Installazione con conferma Android. Nessuna credenziale FTP nell'app.
- COMPILA_APK.bat crea FTP_UPLOAD con APK firmato e manifest effettivo. Vedi PUBBLICAZIONE_FTP.txt. Non è stato pubblicato nulla sul server. Test Android/installazione da completare.
- MonitorService, decoder, avvisi, Android Auto e PollSchedule identici alla 1.8.1.

# 1.8.1 — frequenze OBD differenziate (beta)

Avanzamento e intasamento FAP: ogni giro, pausa invariata di 2,5 s oltre alla durata effettiva dei comandi. Temperatura/pressione: intervallo minimo 5 s; distanza ECU: 15 s; aggiornamento immediato in transizione. Volt e SOC: ciascuno almeno 60 s tra tentativi, un solo sensore supplementare per slot; RPM/refrigerante opzionali 15 s. AdBlue invariato: almeno 120 s, soltanto a ciclo inattivo. Validità batteria 120 s per evitare lampeggiamenti fra aggiornamenti. Diagnostica DTC su richiesta. Nessun aggiornamento FTP/HTTPS implementato. Consumo energetico non misurato: il campionamento più frequente di alcuni PID FAP può compensare il risparmio delle letture secondarie. Non disinstallare la precedente versione; firma e preferenze conservate.

# 1.8 – Rosso Alfa Pro (beta)

- AdBlue: acquisizione CAN 29 bit basata sul log Car Scanner della Stelvio: ATH1, ATSHDB33F1 (priorità 18 già impostata), 01854, ripristino ATSHDA10F1 e ATH0 in finally. Solo lettura; in caso di ripristino non riuscito viene usata la riconnessione già presente. Tentativo non più frequente di ogni 120 s, soltanto dopo conferma FAP e a ciclo inattivo; disattivabile. La sequenza aggiunge alcuni comandi ELM rispetto alla 1.7.1 e può temporaneamente ritardare il campionamento. Se non è disponibile una risposta valida non mostra una percentuale inventata.
- Decoder ISO-TP: separa le risposte per CAN ID, controlla lunghezza, ordine e flag di supporto. Preferisce la ECU 18DAF101 (77,65% nel log fornito); se assente accetta una sola risposta valida non ambigua. Test con frame reali e intercalati, incompleti e non validi. Formula SAE J1979 01 85, byte F × 100/255. Visualizzazione a due decimali sul telefono e Android Auto.
- Android Auto: quattro righe come nella versione precedente; nuova riga Batteria auto e AdBlue con due linee di testo. Sensori e ciclo osservato condividono una riga per contenere il numero di righe; il layout dipende dall'host. Utilizza dati recenti già pubblicati dal servizio, senza altre interrogazioni OBD. Dati scaduti, disattivati o connessione assente: trattini.
- Lettura SOC, decoder FAP, transizioni, avvisi prioritari, donazioni, storico, preferenze, logica di avvio e firma mantenuti. Nessuna cancellazione automatica delle impostazioni. Per preservarle, aggiornare sopra la versione precedente con la stessa firma; effettuare prima il backup disponibile nelle impostazioni. Non è stato aggiunto un nuovo sistema di backup automatico.
- VersionCode 23, versionName 1.8-beta, package it.stelvio.dpf. Compilazione Windows: COMPILA_APK.bat, APK Stelvio_Giulia_DPF_FAP_Monitor_1.8.apk. Test Java Smoke superati; APK e proiezione Android Auto da compilare e provare su dispositivo/auto. Nessuna verifica fisica effettuata qui.

---

# 1.7.1 – Rosso Alfa Pro (beta)

- Riquadri ECU e batteria identici per dimensione, bordo e padding. Rimosso indicatore ECU nell’intestazione; dettagli diagnostici precedenti conservati.
- AdBlue nella dashboard: lettura sperimentale standard SAE J1979 01 85 (bit 2 del byte A, livello F × 100/255), se supportata dalla ECU. Nessuna percentuale fittizia. Riferimento: https://phprell.github.io/obd-diag/en/technik/pids.html . Un tentativo ogni 120 s al massimo, solo in stato di ciclo inattivo dopo letture FAP valide; sostituisce una lettura opzionale, non aggiunge una richiesta per refresh. Disattivabile in Motore. Scadenza dato 240 s, azzeramento freschezza alla disconnessione. Nessuna verifica su vettura.
- Popup con pulsanti espliciti Dona ora con PayPal, Ho già donato e rinvio. Rimosso il popup automatico di conferma al ritorno da PayPal; conferma solo su richiesta. Rinvio 7 giorni o 3 mesi per chi ha dichiarato una donazione, come prima. Il collegamento PayPal è anche diretto dalle impostazioni. Nessun popup in background, ECU collegata o proiezione rilevata.
- VersionCode 22, versionName 1.7.1-beta, package e firma precedenti. Compilazione e prova su telefono/auto da effettuare.

---

# 1.7 – Batteria auto (beta)

- Scheda FAP con icona vettoriale vettura, SOC e tensione; toccare per aprire Motore.
- Lettura IBS sperimentale DID 2219BD, primo byte in percentuale, header DA10F1 già usato. Riferimenti: https://forum.clubalfa.it/threads/dispositivo-fisso-per-lettura-dati-aggiuntivi-obd2.133685/page-9 e https://pelican.clutch.engineering/cars/alfa-romeo/giulia/parameters (tester needed). Nessuna convalida su vettura reale.
- Tensione ATRV dal lettore, non percentuale stimata. Dati non validi/scaduti nascosti. Soglie indicative 30/60%, non diagnosi. Entrambe le letture disattivabili in Motore; default attivo. Un solo comando extra per refresh metriche, dopo conferma FAP. Può rallentare la lettura; in caso di problemi disattivare IBS o entrambe.
- Package invariato, versionCode 21, firma esistente e PayPal invariati. Android Auto invariato.
- Compilare sul PC originale con COMPILA_APK.bat. Non compilato né collaudato Android qui.

---

# Aggiornamento 1.6.1 Beta — PayPal configurato
- Link ufficiale fornito dallo sviluppatore: https://paypal.me/stefanobruno92, integrato nell'asset e nello script Windows. Non viene richiesto durante la compilazione. Verificare che il link apra il conto corretto prima di distribuire l'APK.
- Rimossi il pulsante «Non mostrare più» dal popup e il relativo selettore nelle impostazioni. Eventuali disattivazioni già salvate dalla 1.6 sono rispettate. Restano «Dona con PayPal» e «Più tardi»; frequenza 7 giorni oppure 3 mesi di calendario dopo conferma locale della donazione. Nessuna verifica automatica del pagamento.
- Nessun popup in background, durante la proiezione Android Auto rilevata o durante una connessione ECU attiva. Nessun blocco delle funzionalità.
- VersionCode 20, versionName 1.6.1-beta, package e configurazione firma invariati. APK Android non compilato qui; utilizzare COMPILA_APK.bat sul PC originale. VERIFICA_INSTALLAZIONE.bat aggiornato per il nuovo nome APK.

---
## Note storiche della 1.6 (le modifiche sopra prevalgono)
# Stelvio / Giulia DPF e FAP Monitor 1.6 Beta — Rosso Alfa Pro
App creata da Stefano Bruno · gratuita, contributo facoltativo.

## Novità 1.6
- Dashboard più compatta ispirata al riferimento: anello circolare, cronometro grande e barra di progresso nella vista ciclo, palette antracite/rosso con arancione durante la rigenerazione. Cinque schede con icone (FAP, Motore, Storico, Errori, Impostazioni). Statistiche nella scheda Storico; filtri tutti/fini osservate/possibili interruzioni. Sensori motore sperimentali, risposta DTC Mode 03 grezza in sola lettura (richiesta manuale con ECU connessa, da effettuare a veicolo fermo). Opzione schermo sempre acceso. Contatto sviluppatore preservato.
- Donazioni volontarie: configurare il proprio link ufficiale HTTPS PayPal.Me oppure PayPal Donate con hosted_button_id. Il programma di compilazione lo chiede se il file app/src/main/assets/paypal_link.txt è vuoto; Invio lascia la funzione disattivata. Il link non viene inventato e non viene dedotto dall'indirizzo di assistenza. Per modificarlo, editare quel file e ricompilare. Verificare che il link apra il conto corretto prima di distribuire l'APK. Nessuna chiave PayPal o credenziale nel progetto. Con link non valido/non configurato, niente popup.
- Il primo promemoria è possibile dopo 7 giorni dal primo avvio della 1.6, poi non prima di altri 7 giorni dall'ultima visualizzazione. Dopo che l'utente conferma di aver donato, la cadenza diventa di 3 mesi di calendario. L'apertura di PayPal non prova il pagamento: al ritorno viene chiesta conferma, disponibile anche in Impostazioni. Tutte le funzioni restano gratuite e non vengono bloccate. Non mostrare più disattiva i promemoria; resta il pulsante manuale. Le preferenze sono locali e non vengono sincronizzate con PayPal. Nessun popup in background o sul display Android Auto; soppresso mentre l'app rileva la proiezione o una connessione ECU attiva. Non è possibile certificare che il veicolo sia fermo se non è connesso: configurare e usare i menu solo in sosta.
- Firma Windows: non genera automaticamente una nuova chiave se quella prevista manca; usa la chiave debug esistente del profilo Windows (o il percorso STELVIO_DEBUG_KEYSTORE). VERIFICA_INSTALLAZIONE.bat legge il certificato SHA-256 dell'APK installato via ADB e lo confronta con il nuovo APK; richiede conferma prima di tentare install -r, senza disinstallare né downgrade. Occorre abilitare Debug USB, collegare un solo dispositivo e autorizzarlo. Non inviare/condividere il keystore. Se non coincide occorre recuperare la chiave originale; il solo PC originale non prova la corrispondenza. Il workflow cloud usa un'altra firma: non usarlo per aggiornare una copia locale.
- VersionCode 19, package it.stelvio.dpf invariato. MonitorService, decoder, avvisi prioritari, trasporti OBD, widget Home e dashboard Android Auto sono invariati rispetto alla 1.5. Widget flottante, contatore totale ECU/cicli non osservati, decodifica DTC e colore selezionabile restano da realizzare; nessun PID inventato. 

## Verifiche 1.6
Test Java puri Smoke inclusi e passati, anche cadenza 7 giorni/3 mesi, disattivazione e validazione URL. Nessun SDK Android disponibile qui: APK, UI, script PowerShell e pagamento PayPal non collaudati. Compilare e provare su Windows/S24. Nessuna vendita, pubblicità o licenza. Se in futuro si pubblica su Play Store verificare le policy applicabili al contributo volontario.

---
# Stelvio / Giulia DPF e FAP Monitor 1.5 Beta — Rosso Alfa Pro
App creata da Stefano Bruno · uso privato, senza licenze commerciali.

## Novità 1.5
- Centro avvisi in Impostazioni: lettura FAP confermata, avvio/ciclo già in corso, fine rilevata, possibile interruzione, previsione vicina, mancata lettura e perdita comunicazione. Conserva le preferenze preesistenti; inizio e fine attivi di default, interruzione eredita l'impostazione di perdita comunicazione al primo avvio. Il registro conserva le ultime 80 righe di richieste/esiti software, non dimostra l'udibilità o la vibrazione fisica. I test manuali restano nelle Impostazioni.
- Vista ciclo essenziale facoltativa (attiva inizialmente): quando si apre Monitor durante una lettura FAP attiva, nasconde schede connessione, previsione e sensori extra; mantiene navigazione e dati principali. Non apre l'app automaticamente, non è una modalità immersive a tutto schermo. Lancetta facoltativa, accento arancione. Nessun cambiamento ai PID del FAP, algoritmo Regen, trasporto OBD o gestione del volume prioritario.
- Riepilogo sessioni ECU: dalla conferma dei due PID alla chiusura del trasporto, durata tra campioni, primo/ultimo intasamento fresco, picco temperatura campionata, numero di campioni di progresso validi con intasamento disponibile, fini osservate. Ultime 40 sessioni, con modello scelto all'inizio. Non è un contachilometri, né prova di motore acceso, né uno storico separato dei cicli per auto; arresto improvviso può perdere la sessione corrente. Il backup precedente non include ancora sessioni e registro avvisi.
- Preavviso sperimentale disattivato di default: quando la stima empirica esistente (almeno 5 cicli non parziali dopo selezione profilo) indica limite superiore entro 30 km, una volta per sessione/ciclo; non è la previsione ECU e può sbagliare. Mantiene i tre avvisi principali, salvo disattivazione esplicita. Non disturbare e routing audio restano vincoli Android.
- Android Auto sperimentale: stesso PaneTemplate a quattro righe, aggiunge conteggio campioni validi/tentati e ultimo intasamento residuo osservato su record non parziale dopo l'ultima selezione profilo. L'host decide layout e disponibilità. Nessuna seconda connessione OBD.
- Promemoria locale: data del prossimo controllo inserita manualmente, visibile nelle impostazioni (non notifica pianificata). Non calcola scadenze di manutenzione. Contatto Stefano Bruno e funzioni 1.4 conservate.
- Corretto workflow GitHub: ora compila tutti i moduli Java puri richiesti dal test Smoke. Nessuna modifica al package it.stelvio.dpf o alla firma debug. VersionCode 18, versionName 1.5-beta.

## Installazione e firma
Estrarre interamente lo ZIP in una nuova cartella sul PC Windows originale e avviare COMPILA_APK.bat. APK previsto: Stelvio_Giulia_DPF_FAP_Monitor_1.5.apk. Fare prima backup locale dello storico e delle preferenze. Installare sopra l'app precedente solo se la firma coincide, senza disinstallare. Conservare privatamente una copia del file %USERPROFILE%\.android\debug.keystore del PC originale; non allegarlo a email o repository. La firma debug non è una firma commerciale definitiva.

## Verifiche e limiti
Test Java puri Smoke superati (decoder, transizioni, conferma FAP, freschezza, cicli, stime, log, sessioni e dashboard). XML ben formati. Nessun SDK Android disponibile per compilazione APK o collaudo UI, avvisi, BLE e Android Auto; verificare in sosta. Nuovi PID (olio/degrado), rilevamento ECU, distanza viaggio, storico cicli separato per auto, pressione in condizioni comparabili, alert frequenza anomala, multilingua, animazioni estese, tema carbonio, riordino dashboard, modalità orizzontale dedicata, notifiche manutenzione pianificate restano da realizzare. Nessuna vendita, protezione licenza o modifica alla centralina aggiunta.

---
# Stelvio / Giulia DPF e FAP Monitor 1.4 Beta — Assistenza
App creata da Stefano Bruno. Uso privato, nessun controllo licenza commerciale.

## Novità 1.4
- Firma dello sviluppatore cliccabile nell'intestazione e nelle impostazioni: apre una bozza email a Stefano@brunoriservice.it con oggetto e versione già compilati. Nessun invio automatico. Se manca un gestore email, è possibile copiare la bozza.
- Nuova sezione Assistenza e informazioni: contatto, segnalazione problema, suggerimento, diagnostica con anteprima e conferma esplicita, guida rapida, registro novità e copyright. MAC e IPv4 riconoscibili vengono oscurati nella diagnostica; gli altri dettagli tecnici e gli orari sono visibili in anteprima. Le normali email di assistenza non includono il registro.
- Stesso package e firma debug del PC originale; versione 1.4-beta, versionCode 17. Nessun cambiamento al monitoraggio, agli avvisi prioritari o ad Android Auto della 1.3. Nessun nuovo permesso. Non ancora inclusi: nuovi PID, riepilogo viaggi, multilingua, decodifica DTC, separazione storico per auto, altre migliorie grafiche proposte.
- Compilare con COMPILA_APK.bat sullo stesso PC/utente Windows. APK atteso: Stelvio_Giulia_DPF_FAP_Monitor_1.4.apk. Installare sopra la versione precedente se firma identica. Salvare backup prima dell'aggiornamento. Verificare in sosta il link, i tre tipi di bozza, annullamento della condivisione, email e avvisi FAP.
- Verifiche: test Java puri del decoder, snapshot, cicli e composizione email; XML e archivio. SDK Android non disponibile: compilazione APK e collaudo UI/email su Android da effettuare.

---
# Stelvio / Giulia DPF e FAP Monitor 1.3 Beta — Android Auto Refresh
App creata da Stefano Bruno. Uso privato, nessuna licenza commerciale aggiunta.

## Novità 1.3
- Android Auto sperimentale: PaneTemplate con quattro righe fisse, icone Rosso Alfa, scudetto, evidenza di stato mediante colori CarColor supportati (giallo durante possibile rigenerazione, verde a lettura confermata), età campione ECU, intasamento, progresso, temperatura, pressione, distanza e durata osservata del ciclo. Aggiornamento ogni 5 secondi, senza seconda connessione OBD. Nessun tachimetro personalizzato sul display: l'host decide layout, colore, dimensioni e visibilità. La categoria diagnostica OBD non è ufficialmente approvata; rimane la categoria sperimentale precedente, non è garantita la comparsa dell'icona.
- Snapshot comune con controllo scadenza separato (35 s) di progresso, intasamento e altri sensori. Valori mancanti mostrati come trattini. Stato in verifica distinto da ciclo non rilevato. Notifica persistente dinamica, senza nuovi suoni, con dati FAP, temperatura e durata quando rilevata; aggiornamento dopo campioni e watchdog, solo al cambio testo. Non modifica gli avvisi prioritari di conferma lettura FAP, inizio e fine rilevata, né i comandi diagnostici o il trasporto BLE.
- Modalità OLED facoltativa (sfondo nero), conservato tema chiaro e scuro. Statistiche: media intasamento finale e riduzione osservata in punti percentuali, soltanto sui record non parziali con fine osservata e valori validi, non un indice di salute del filtro.
- Backup storico JSON separato dalle preferenze: conserva i record strutturati (ultimi 200) e testo storico precedente (ultimi 50); ripristino sostitutivo con conferma, solo a monitoraggio arrestato e disarmato, reset della base predittiva. Nessun caricamento in rete. Il backup non contiene tutti i profili garage o il log delle connessioni.
- Non ancora inclusi: riepilogo viaggio, distinzione certa motore spento, avviso preventivo, storico pressione, widget di tre dimensioni, animazioni estese, tema automatico, modalità orizzontale dedicata, multilingua e personalizzazione completa. Mantiene le funzioni della 1.2.

## Collaudo
Estrarre ZIP, COMPILA_APK.bat sullo stesso PC/utente Windows. APK atteso: Stelvio_Giulia_DPF_FAP_Monitor_1.3.apk. Non disinstallare la precedente versione; firma identica necessaria. Prima salvare lo storico. Provare in sosta: collegare il Vgate, verificare conferma FAP reale, notifica permanente, spegnere auto e verificare la scomparsa dei valori; collegare Android Auto e verificare il menu. Testare backup e ripristino con copia. Non forzare una rigenerazione. Le restrizioni Google, Android e Samsung restano valide.

Verifica eseguita: javac/Smoke sui moduli Java puri compresi CarDashboard e ProStats; XML ben formati. Nessun SDK Android disponibile per compilazione APK o collaudo Android Auto reale. Restano da testare UI, notifiche, file JSON e compatibilità in auto. Le stime non sono una diagnosi; la fine rilevata non certifica il completamento.

---
# Stelvio / Giulia DPF e FAP Monitor 1.2 Pro — Stefano Bruno

NOVITÀ 1.2 (beta sperimentale, sorgenti Windows)
- Stesso applicationId e script firma debug. Conserva preferenze e storico. Priorità audio/vibrazione predefinite true, livello 70% se non già impostato; conferma FAP valida e transizioni Regen conservate. Non disturbare e routing audio restano vincoli Android.
- Watchdog interno sul thread principale: controlla ogni 5 s i comandi OBD e chiude il trasporto se un comando supera 20 s; il worker esistente gestisce la riconnessione. Non è un watchdog di sistema e non riavvia un processo terminato. Timeout nativi già presenti. Avviso facoltativo di mancata lettura dopo rilevamento BLE o tentativo di trasporto, rate limit 120 s; può suonare senza motore acceso, disattivato di default. Qualità = campioni progresso validi / tentati, non misura RF. Eco facoltativo: attesa 60 s al posto di 30 s tra tentativi.
- Tachimetro con più tacche, valore più grande, scheda stima e qualità, sensori aggiuntivi nascondibili. Stima empirica dalla distanza ECU osservata prima del ciclo: almeno 5 record non parziali con fine osservata, ultimi 10 validi, dopo selezione profilo/adattatore; non una previsione affidabile della centralina. Possibili interruzioni consecutive nel riepilogo globale. Storico globale non separato per auto; per prudenza il cambio profilo invalida la base di stima precedente. La scelta modello non cambia i PID. Due slot garage per salvare modello, trasporto e indirizzo; caricare solo a servizio fermo, riavviare e riassociare Android se necessario.
- Widget Home con intasamento e temperatura, orario del campione; aggiornato dal servizio e dal sistema. In caso di arresto improvviso può mantenere l'ultimo campione fino al prossimo aggiornamento, non è indicatore garantito di connessione. Demo isolata, solo anteprima con dati inventati, senza scritture nello storico né simulazione del servizio. Guida configurazione con passaggi manuali; conferma compatibilità basata sui due PID FAP reali.
- Report PDF locale tramite selettore file Android, fino a 200 record strutturati, con date, esiti osservati, durata, temperatura massima. Lo storico può includere più automobili. PDF non collaudato su Android. Lettura sperimentale risposta grezza OBD Mode 03, una richiesta manuale alla volta, solo ciclo inattivo osservato con FAP confermato; nessun azzeramento e nessun comando di scrittura. Il protocollo/header ECU esistente potrebbe non rispondere. Nessuna interpretazione automatica dei codici. Richiesta scade dopo 30 s.
- Avviso tensione OBD facoltativo con sensori extra attivi, due campioni sotto soglia configurabile 11/11,5/12 V; dato del lettore, non misura affidabile dello stato batteria. Toni distinti facoltativi per connessione e fine rilevata, non modifica impostazioni globali. Android Auto sperimentale precedente invariato.
- Non ancora inclusi: traduzioni complete, demo interattiva dell'intero servizio, storico separato per garage, decodifica DTC, personalizzazione completa di ogni tessera/suono, nuova UI Android Auto. Le funzioni opzionali nuove non sono abilitate di default quando possono interferire con le letture o gli avvisi.

VERIFICA: javac e Smoke.java sui moduli Java puri (Decoder, Regen, DpfReady, CarReading, CycleStats, AdapterConfig, ExtraSensors, ProStats) superati. XML ben formati. Nessun SDK Android disponibile; nessuna compilazione APK né collaudo Android/auto in questo ambiente. Prima prova in sosta; controllare i tre avvisi principali e il ripristino volume prima di attivare nuove opzioni. Non disinstallare la precedente versione per mantenere dati e firma; salvare CSV e preferenze. Non forzare una rigenerazione.

STELVIO / GIULIA DPF E FAP MONITOR 1.1 BETA — ROSSO ALFA EDITION
App creata da Stefano Bruno

INSTALLAZIONE: estrarre tutto lo ZIP, lanciare COMPILA_APK.bat sullo stesso PC/utente Windows. File previsto: Stelvio_Giulia_DPF_FAP_Monitor_1.1.apk. Stesso applicationId; installare sopra la versione precedente con la stessa firma. Non disinstallare prima di salvare lo storico. Il Vgate già configurato resta BLE, senza riconfigurazione.

NOVITÀ 1.1
- Nome nuovo, tema Rosso Alfa, icone e scudetto conservati. Profilo identificativo Stelvio o Giulia 2.2 Diesel: stessi PID sperimentali, non profili ECU distinti e non compatibilità verificata con Giulia. Lo storico è comune: esportare prima di cambiare automobile per non mescolare le osservazioni.
- Seleziona adattatore OBD: BLE con profili UART già noti (Vgate e altri compatibili); Bluetooth classico con SPP per dispositivi prima associati in Android; Wi-Fi TCP con IP privato e porta da manuale. Per Wi-Fi connettere prima il telefono alla rete dell'adattatore; non viene effettuata associazione Wi-Fi automatica. Il socket è vincolato alla rete Wi-Fi. Nessun marchio/modello nuovo è stato collaudato. Non è compatibilità con tutti gli ELM327, USB, DoIP o dongle con protocolli proprietari. Android Auto wireless può interferire con Wi-Fi OBD. La presenza avanzata Android resta limitata a BLE; gli altri tipi ritentano finché il servizio è vivo. Non supera l'arresto forzato.
- Il monitoraggio usa lo stesso decoder Alfa, gli stessi comandi di base e la stessa conferma FAP a due PID. Gli avvisi prioritari restano quelli della 1.0.1. Le preferenze esistenti sono conservate. Limiti Non disturbare e routing audio invariati. Nuovi timeout per trasporti seriali, riconnessione su errori. Nessun watchdog indipendente aggiunto.
- Durante ciclo rilevato: indicatore arancione di avanzamento, durata osservata, primo intasamento disponibile, picco temperatura campionato e grafico dei 60 campioni più recenti. Lo storico e CSV aggiungono intasamento del primo e ultimo campione osservato; dati mancanti restano vuoti e record vecchi leggibili. Statistiche mese/anno limitate agli ultimi 200 record. Fine osservata non certifica completamento. Grafico non usa misure interpolate.
- Opzione intasamento alto 90% (disattivata per default; soglia informativa, non soglia di guasto del costruttore). Opzione sensori aggiuntivi disattivata per default: tensione lettore ATRV, giri motore 010C e refrigerante 0105; richieste a rotazione sulla configurazione CAN corrente, senza cambiare indirizzo ECU. Se non supportati i dati non sono disponibili; eventuali timeout possono rallentare o interrompere la sessione, disabilitare se necessario. Tensione misurata dal lettore, non prova dello stato batteria. Nessun comando di rigenerazione forzata.
- Non ancora inclusi: profili diagnostici distinti per anno/potenza, personalizzazione testi vocali e unità di misura, riepilogo completo in notifica (i nuovi valori sono nello storico/CSV). Android Auto resta sperimentale, il layout host non è controllabile.

COLLAUDO: compilare e installare; provare Vgate senza cambiare impostazioni. Verificare avviso a lettura FAP confermata e avvisi durante rigenerazione reale; usare le funzioni sperimentali solo in sosta per la configurazione. Per altro adattatore arrestare monitoraggio, selezionare trasporto, scegliere il proprio dispositivo (Wi-Fi: IP/porta verificati). Non selezionare dispositivi estranei. Controllare che la lettura FAP sia confermata, non solo il collegamento. Se si riscontrano errori tornare al BLE già collaudato. Disabilitare sensori aggiuntivi se peggiorano il monitoraggio.

VERIFICHE: test sintetici Java Decoder/Regen/DpfReady/CarReading/CycleStats/AdapterConfig/ExtraSensors passati; XML ben formati. Non eseguita compilazione Android in questo ambiente privo di SDK, né test UI, BLE/SPP/Wi-Fi, Android Auto o Giulia. Software informativo, non sostituisce le spie o istruzioni Alfa Romeo.

--- DOCUMENTAZIONE PRECEDENTE ---
STELVIO DPF MONITOR 1.0.1 — ROSSO ALFA EDITION (BETA)
App creata da Stefano Bruno

INSTALLAZIONE WINDOWS
Estrarre tutto lo ZIP, avviare COMPILA_APK.bat sullo stesso PC/utente Windows della versione precedente. APK: Stelvio_DPF_Monitor_1.0.1_BLE.apk. Installare sopra la versione precedente se firmata con la stessa chiave. Non disinstallare per conservare i dati. Android impedisce normalmente il downgrade diretto: salvare i dati prima di eventuale reinstallazione.

NOVITÀ 1.0.1
- Barra inferiore con quattro icone vettoriali, indicatore rosso della sezione attiva, feedback al tocco, animazione discreta nel rispetto delle impostazioni Android e supporto tema chiaro/scuro. Etichette mantenute. Ritocchi ai bordi delle schede e allineamento del logo. Corretto aggiornamento diagnostica nella scheda Impostazioni (indice 3). Nessuna modifica a BLE, avvisi, storico o Android Auto.
- Collaudo: controllare tutte le schede, modalità chiara/scura e aggiornamento della diagnostica, anche con dimensione testo aumentata. Interfaccia non ancora collaudata su Android.

NOVITÀ 1.0
- Priorità audio e vibrazione attive per impostazione predefinita, volume minimo 70%. Le preferenze esplicitamente già salvate restano invariate (controllare gli interruttori dopo l'aggiornamento). La connessione automatica resta abilitata dopo selezione Vgate e autorizzazioni; lo STOP volontario non viene annullato. Non disturbare, audio focus e vincoli Samsung/Android Auto restano rispettati.
- Tono a lettura FAP confermata conservato; annuncio vocale italiano facoltativo e attivo di default quando non compete con un evento di rigenerazione rilevato nello stesso campione. Avvisi per possibile interruzione/perdita comunicazione, disattivabili; possono suonare anche spegnendo l'auto. Nessun PID aggiunto, trasporto BLE e tentativi automatici invariati.
- Monitor, Statistiche, Storico e Impostazioni: nuovi menu, schede con bordi, tachimetro con tacche, animazioni leggere, stato esplicito lettura FAP. Scudetto 0.9.2, rosso Alfa e firma conservati. Dati non recenti oscurati: scadenze separate per avanzamento, intasamento e gruppo sensori (35 secondi), anche in Android Auto.
- Statistiche dei nuovi record dalla 1.0: fino a 200 osservazioni, fini osservate non certificate e possibili interruzioni/perdita dati. Un ciclo iniziato prima della connessione è marcato parziale. Durata media calcolata sui cicli con inizio/fine osservati; temperatura massima tra i campioni disponibili, non la temperatura assoluta. Distanza ECU al rilevamento, quando disponibile, e grafico: non equivale necessariamente alla distanza tra due rigenerazioni completate. Una perdita di dati può frammentare un ciclo in più osservazioni. Nessuna inferenza garantita di rigenerazione completata dal solo PID. Le vecchie righe restano leggibili nello storico testuale (ultime 50); non vengono inventati valori mancanti. Lo storico strutturato è separato.
- Esportazione CSV tramite selettore file Android, ultimi 200 nuovi record. Backup JSON e ripristino delle sole preferenze di tema/avvisi, non indirizzo Vgate, permessi, associazione, attivazione servizio o storico. Diagnostica connessione e test invariati e nelle impostazioni. Cancellazione dello storico elimina anche i nuovi record strutturati.
- Dashboard Android Auto ancora sperimentale; visibilità dipende dall'host, categoria OBD non ufficialmente supportata.

COLLAUDO 1.0
1. Compilare e installare sopra la precedente versione, aprire l'app e verificare impostazioni prioritarie e permessi. In sosta provare suono/voce/vibrazione con volume abbassato, verificando ripristino volume.
2. Verificare che il tono scatti solo dopo la lettura valida dei due PID FAP, anche con schermo spento. Controllare nuova sessione, log e annuncio vocale. Spegnere l'auto e verificare l'avviso di perdita (disattivabile se non gradito).
3. Esportare CSV e backup JSON; verificare i file creati. Controllare statistiche dopo un ciclo reale osservato. Non provocare rigenerazioni per fare prove.
4. Provare dashboard Android Auto in sosta; se non compare, il monitoraggio telefonico resta indipendente.

VERIFICHE: test Java sintetici Decoder/Regen/DpfReady/CarReading/CycleStats superati; tutte le risorse XML sono ben formate. Nessun SDK Android disponibile per compilazione completa, nessun APK generato qui, nessun collaudo UI/BLE/Android Auto reale. Funzioni nuove da verificare sul Galaxy S24; non considerare il software sostitutivo delle spie o istruzioni Alfa Romeo.

STORICO DELLE VERSIONI PRECEDENTI
NOVITA 0.9.2 — SCUDETTO CALANDRA
- Scudetto ridisegnato: profilo triangolare rovesciato con spalle larghe, sommità sagomata, punta arrotondata, cornice rosso Alfa e argento, griglia scura a nido d’ape. Inserto circolare neutro, senza stemma ufficiale. Icona monocromatica coordinata per notifiche. Nessuna modifica alla logica di monitoraggio, agli avvisi o al servizio Android Auto.
- Versione incrementata per consentire aggiornamento sopra 0.9.1 con la stessa firma. Test Java sintetici e controllo XML eseguiti; APK non compilato qui.

NOVITA 0.9.1 — ROSSO ALFA EDITION
- Scudetto con V rossa, fondo antracite; accento rosso per indicatore FAP, navigazione e controlli. Verde per connessione valida, arancione per rigenerazione. Tema chiaro conservato. Icona di avvio Android 12+ con logo aggiornato. Icona notifica monocromatica per vincoli Android. Android Auto usa il logo aggiornato, ma i colori dei template dipendono dal sistema host. Nessuna modifica alla logica di lettura, BLE, monitoraggio, Android Auto o avvisi.
- Test Java sintetici e controllo XML eseguiti; APK non compilato in questo ambiente.

NOVITA 0.9
- Logo vettoriale originale con scudetto a V ispirato alla calandra Alfa Romeo, bianco e rosso su fondo scuro (aggiornato nella 0.9.1). Usato per launcher, schermata principale, icona di avvio di sistema dove supportata e icona Android Auto; versione monocromatica per notifiche. Non è il marchio ufficiale.
- Dashboard Android Auto sperimentale, con Car App Library 1.4.0, template Pane, categoria IOT solo per prova tecnica. Non è una categoria OBD approvata. Il sistema host decide layout, tema e visibilità. Non si aggiunge una seconda connessione BLE: la dashboard legge gli stessi dati del monitoraggio 0.8. Stato, intasamento, progresso, temperatura, pressione e distanza; dati non recenti o disconnessione producono trattini. Soglia dati recenti: 35 secondi; lettura display ogni 5 secondi, refresh solo se i valori cambiano. Stato FAP attivo richiede entrambe le percentuali valide. Nessun comando ECU nuovo. Nessun nuovo avviso o cambio di volume.
- Avvio automatico, PID, BLE, monitoraggio, storico e gestione degli avvisi (incluso tono di conferma della lettura FAP) mantenuti dalla 0.8. Stesso identificativo app e preferenze. Compilazione e firma tramite il consueto script Windows.

COLLAUDO ANDROID AUTO
1. Compilare e installare sul Galaxy S24 sopra la 0.8. In sosta verificare prima lettura e tono sul telefono, poi collegare Android Auto. Controllare il menu delle app. Se l'icona non appare, ciò non dimostra un errore del BLE.
2. Google non ammette ufficialmente la categoria diagnostica OBD; la proiezione non è garantita da APK installato manualmente. L'opzione Origini sconosciute non si applica ai template della Car App Library. Per prove tecniche utilizzare il Desktop Head Unit (DHU); per auto reali Google documenta la distribuzione da fonti attendibili, compresi Internal App Sharing o Internal Test Track, senza garanzia di accettazione della categoria. Variazioni di firma possono impedire l'aggiornamento: non disinstallare la 0.8/0.9 senza avere salvato i dati.
3. Se l'host consente la dashboard, confrontare con il telefono in sosta; spegnere auto e verificare che i valori diventino indisponibili. Il servizio sul telefono resta indipendente.
Documentazione: https://developer.android.com/training/cars/testing

VERIFICHE 0.9: test Java sintetici Decoder/Regen/DpfReady/CarReading superati. Compilazione Android, launcher/splash effettivi, Android Auto e collaudo su auto reale non eseguiti in questo ambiente privo di SDK. Nessuna garanzia di comparsa dell'icona su Android Auto. Non usare come sostituto delle spie o istruzioni Alfa Romeo.

NOVITA 0.8
- Avviso sonoro a lettura FAP confermata, attivo per impostazione predefinita. Il suono si attiva una sola volta per sessione ECU, soltanto dopo una risposta valida del PID avanzamento (22380B) e del PID intasamento (2218E4), non alla sola presenza o connessione BLE. Anche valori zero validi sono accettati. Nuova connessione ECU = nuovo avviso. Nessuna conferma se un dato manca. I PID devono ancora essere validati sulla centralina reale.
- Il tono non dipende dalle opzioni audio/vibrazione degli avvisi di rigenerazione. Richiede audio focus, alza temporaneamente il volume media al minimo configurato (50% predefinito) e tenta di ripristinarlo. Rispetta Non disturbare; volume fisso, routing Android Auto, audio focus negato o arresto improvviso possono limitare l'avviso o il ripristino. Nessuna modifica alla suoneria.
- Impostazioni: toggle dedicato, test audio simulato senza auto, registro ultima lettura FAP confermata anche con app non visibile ed esito della richiesta audio. Il test non registra una connessione reale. Il registro audio documenta la richiesta, non prova fisica di udibilità.
- Collaudo: in sosta abbassare il volume media a zero, impostare silenzioso, disattivare Non disturbare, eseguire il test dedicato. Spegnere auto, attendere disconnessione, rimuovere app dalle recenti senza arresto forzato, bloccare telefono e riaccendere auto. Ascoltare il tono e controllare il registro solo dopo. Ripetere con Android Auto. Compilazione Android e collaudo reale non eseguiti qui.

NOVITA 0.7
- Impostazioni > Avvio automatico: stato effettivo del servizio nel processo, ultimo segnale di attività, permessi BLE, notifiche, stato esclusione ottimizzazione batteria, associazione Android, registrazione richiesta, data ultima presenza e prima risposta ECU, ultima connessione con interfaccia non visibile e ultima interruzione. L'orario dell'ultima risposta iniziale ECU si riferisce alla prima lettura valida del PID di progresso, non alla sola connessione BLE. I 40 eventi recenti sono condivisibili. L'opzione notifica connessione ECU in background è disattivata inizialmente.
- Rilevamento avanzato facoltativo da Android 12: con auto accesa, Vgate selezionato e permessi BLE attivi, premere Associa Vgate ad Android e confermare la finestra Android. Se non rilevato mentre il Vgate è connesso, interrompere monitoraggio, provare associazione e riabilitare Connessione automatica. L'associazione non sostituisce la selezione del Vgate. Il servizio CompanionDeviceService tenta di avviare il monitoraggio quando Android rileva l'adattatore associato e auto/armed sono attivi; se già attivo, anticipa il tentativo. La registrazione è una richiesta riuscita, non una garanzia di rilevamento. Può essere disattivata senza eliminare l'associazione Android. Se il Vgate non annuncia la presenza o Android limita il servizio, resta il sistema precedente di tentativi periodici, finché il servizio è vivo. Non supera l'arresto forzato e non garantisce il riavvio in tutte le condizioni.
- Aprire Batteria > impostazioni app, selezionare Senza restrizioni se disponibile. Il controllo PowerManager indica l'esenzione Android, non tutte le politiche Samsung. Gli eventi sono locali. Non vengono aggiunti comandi diagnostici ECU. Audio e vibrazione, tema, firma e storico 0.6 invariati.

COLLAUDO 0.7
1. Aprire app dopo installazione, verificare permessi e connessione automatica abilitata. Verificare che il PID risponda realmente; configurare associazione avanzata se possibile.
2. Attivare notifica connessione ECU in background. Spegnere auto, attendere disconnessione; uscire dall'app e rimuoverla dalle recenti (non arresto forzato), bloccare telefono. Riaccendere auto senza aprire app e verificare la notifica; solo successivamente aprire diagnostica e controllare orario della risposta ECU con interfaccia non visibile. Ripetere dopo riavvio telefono e sblocco.
3. Se non funziona, condividere diagnostica. Non confondere associazione BLE con lettura ECU. La verifica del servizio aperto non prova il riavvio da processo terminato.

LIMITI: compilazione Android e test reali non effettuati in questo ambiente; test sintetici Decoder/Regen superati. Il rilevamento companion è sperimentale, dipende da versione Android e pubblicità BLE. I PID sono ancora da validare sulla centralina reale. Nessuna rigenerazione forzata.

NOVITA 0.6
- Tre schermate distinte con navigazione inferiore: Monitor, Storico, Impostazioni. Tutti i test sono nella sezione Impostazioni, inclusi diagnostica, test vocale, tono, vibrazione nativa, diretta, prioritaria e feedback tattile. Il test completo usa le preferenze effettive degli avvisi. Pulsante per interrompere l'audio di prova.
- Avvisi prioritari: opzione disattivata inizialmente. Attivare Volume minimo durante gli avvisi e selezionare un livello dal 20 all'80% (predefinito 50%). Solo durante un avviso vocale o sonoro, il programma richiede l'audio focus e, se necessario, alza il volume multimediale. Al termine, errore, interruzione normale o timeout prova a ripristinare il livello precedente se non e' stato cambiato nel frattempo. Non cambia la suoneria. Il volume multimediale e' condiviso: altri audio possono risentire dell'aumento temporaneo. Se l'app viene terminata bruscamente o cambia l'uscita audio, il ripristino non e' garantito. Android Auto o un dispositivo con volume fisso possono ignorare la regolazione. Non viene alterato Non disturbare e non viene richiesto l'accesso alla relativa policy.
- Opzione Vibrazione prioritaria anche in silenzioso (inizialmente disattivata): usa la vibrazione diretta con attributi USAGE_ALARM, distinta dalla vibrazione per le notifiche; puo' funzionare anche con suoneria silenziosa, a seconda delle impostazioni Android/Samsung. Non supera Non disturbare o vibrazione disattivata dal sistema. Il test dedicato puo' essere eseguito anche senza attivare l'opzione. Controllare intensita' vibrazione e impostazioni Samsung. Il software non puo' confermare fisicamente che il motore abbia vibrato.
- Diagnostica con modalita' suoneria, voce, volume media e stato del canale vibrazione. Gestione condivisa del focus audio tra test e servizio per limitare sovrapposizioni. Storico cancellabile previa conferma; condivisione mantenuta. La schermata selezionata resta attiva durante il cambio tema.
- Logo, firma Stefano Bruno, monitoraggio BLE, riconnessione automatica, supporto rilevamento Android Auto e decoder della 0.5 conservati. Non e' una dashboard proiettata su Android Auto.

COLLAUDO
Aprire Impostazioni, verificare i test in sosta, prima con volume normale, poi con volume media a zero e suoneria silenziosa (Non disturbare disattivato). Attivare separatamente le due opzioni prioritarie e verificare sia l'avviso sia il ripristino del volume. Poi provare con Android Auto in sosta. Verificare Vgate e centralina, anche a schermo spento. PID e interpretazione rigenerazione non validati su auto reale. Nessun comando di rigenerazione forzata. Compilazione Android e test S24 non eseguiti qui; test sintetici Decoder/Regen superati. Su Galaxy S24 aggiungere l'app alle App mai in sospensione automatica. Un arresto forzato richiede riapertura manuale. Verificare che il Vgate non mantenga attiva l'auto a lungo dopo lo spegnimento.
