# 2.2.10-beta (50) — Android Auto / Oil CAN

Build sperimentale, da installare e collaudare prima della pubblicazione. Conserva la dashboard Android Auto della 2.2.8 (griglia e categorie su host API 6+, fallback su host precedenti). La posizione delle schede, le colonne, colori e scroll sono decisi dall'host.

Oil Monitor: la 2.2.7 ha restituito 7F2231 per il DID 22130A anche con bypass SGW. Non si presume che un altro DID diagnostico fornisca bar. Si tenta invece il frame standard CAN 11 bit 0x4B2 (500 kbit/s), in ascolto silenzioso e filtrato, senza trasmettere messaggi CAN di controllo. La formula candidata proviene da implementazioni comunitarie:
https://github.com/dixtone/GiuliaAndStelvioDPFMonitor/blob/main/src/myApplication.cpp
https://github.com/danardi78/Alfaromeo-Giulia-Stelvio-PIDs/blob/main/custompids.csv
https://github.com/gaucho1978/BACCAble/issues/41

Il frame deve contenere 8 byte; pressione candidata = ((((byte0 & 1) << 7) | ((byte1 >> 1) & 127)) / 10) bar. Zero non viene presentato come pressione valida perché un segnale non validato può contenere uno zero apparente. Nessun frame, nessuna misura. La compatibilità con un ELM327/Vgate e la corrispondenza con la pressione effettiva non sono dimostrate.

## Collaudo in sosta
- Attivare Oil Monitor da Impostazioni / Risparmio e funzioni avanzate.
- Auto ferma all'aperto, freno di stazionamento inserito, monitoraggio FAP connesso, rigenerazione inattiva. In Motore premere Prova pressione CAN e confermare. Non partire durante il test. Il log della 2.2.9 ha restituito 010D : 7F0111 (servizio non supportato). Si usa il DID diesel 221002 sullo stesso header DA10F1, documentato nel CSV comunitario sopra. Solo la risposta positiva 6210020000 conferma velocità zero; qualsiasi risposta negativa, mancante, malformata o diversa da zero annulla il test. Compatibilità da collaudare.
- Una sola acquisizione passiva breve, nominalmente 700 ms dopo l'invio ATMA; il lettore deve confermare silent mode e filtro. Al termine attende il prompt ELM e ripristina la configurazione FAP. Su errore di trasporto chiude e segue il recupero esistente. Nessun ciclo automatico di scansioni CAN.
- Consultare il registro, confrontare con strumento diagnostico indipendente, verificare il ripristino delle letture FAP. La visualizzazione di un campione scade dopo 35 s; il registro conserva l'ultimo tentativo. Nessuna soglia, allarme o conferma di normalità.
- Non usare come dispositivo di sicurezza. Se si accende la spia rossa olio, fermarsi in sicurezza e spegnere il motore.

Compilazione sul PC fidato con chiave originale, smoke test automatico con risposte simulate, APK e pacchetto FTP generati localmente. Prima pubblicare solo dopo verifica sul veicolo; GitHub Releases e server FTP non modificati. Bluetooth Classic ancora da collaudare.
