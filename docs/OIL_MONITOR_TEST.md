# 2.2.14-beta (54) — Android Auto / Oil CAN

Build sperimentale, da installare e collaudare prima della pubblicazione. Conserva la dashboard Android Auto della 2.2.8 (griglia e categorie su host API 6+, fallback su host precedenti). La posizione delle schede, le colonne, colori e scroll sono decisi dall'host.

Oil Monitor: la 2.2.7 ha restituito 7F2231 per il DID 22130A anche con bypass SGW. Non si presume che un altro DID diagnostico fornisca bar. Si tenta invece il frame standard CAN 11 bit 0x4B2 (500 kbit/s), in ascolto silenzioso e filtrato, senza trasmettere messaggi CAN di controllo. La formula candidata proviene da implementazioni comunitarie:
https://github.com/dixtone/GiuliaAndStelvioDPFMonitor/blob/main/src/myApplication.cpp
https://github.com/danardi78/Alfaromeo-Giulia-Stelvio-PIDs/blob/main/custompids.csv
https://github.com/gaucho1978/BACCAble/issues/41

Il frame deve contenere 8 byte; pressione candidata = ((((byte0 & 1) << 7) | ((byte1 >> 1) & 127)) / 10) bar. Zero non viene presentato come pressione valida perché un segnale non validato può contenere uno zero apparente. Nessun frame, nessuna misura. La compatibilità con un ELM327/Vgate e la corrispondenza con la pressione effettiva non sono dimostrate.

## Dashboard 2.2.14
- Oil Monitor abilitato: scheda sotto AdBlue, sei dati e link Dettagli verso Motore. Disabilitato: tutta la scheda (incluso margine) scompare. Le due pagine condividono la stessa validità dei campioni; nessun nuovo polling. Verificare tema chiaro/scuro, assenza dati, rigenerazione, disconnessione e leggibilità dei riquadri. I quattro riquadri FAP hanno icone distinte.

## Modalità automatica 2.2.13 (sperimentale)
- In Impostazioni, attivare Oil Monitor e separatamente Pressione e temperatura automatiche. Intervallo minimo dopo ogni cattura: 5 s (default), 10, 15, 30 o 60 s. La frequenza effettiva comprende il tempo di ripristino e le letture FAP prioritarie.
- La cattura passiva usa lo stesso frame 4B2 e lo stesso ripristino collaudati in sosta; la modalità automatica non richiede velocità zero, funziona nel servizio in background, ma deve essere validata. FAP inattivo e dati validi prima di ogni tentativo; sospensione se rigenerazione o diagnosi rilevate. Un ciclo potrebbe iniziare durante l'intervallo in cui l'adattatore è occupato: gli avvisi FAP possono subire ritardi, pertanto non è un monitor di sicurezza.
- Dopo la cattura verifica nuovamente le risposte FAP; blocco automatico su errori, assenza pressione o passaggio superiore a 8 s. Gli 8 s sono un limite decisionale, non una scadenza garantita di ogni singolo comando. Ripresa automatica solo dopo riabilitazione manuale in sosta. Iniziare il collaudo da fermi e verificare la stabilità del ripristino prima di qualunque test in uso; non interagire con il telefono durante la guida.
- Pressione e temperatura aggiornano lo storico campioni. Livello/degrado/km rimangono test manuali in sosta e hanno timestamp separato (10 min, invalidati alla disconnessione o diagnosi). Nessuna simulazione, soglia o allarme di pressione.

## Restyling 2.2.12
La grafica mostra anche il primo campione reale come punto, non come una curva inventata; con due o più campioni traccia lo storico manuale. Nessuna modifica alle acquisizioni ECU/CAN o alle protezioni della 2.2.11.

## Oil Monitor esteso
- Test 2.2.10 con bypass SGW: 221002 confermato, frame 4B2 ricevuto, pressione candidata 2,6–2,8 bar. Dal medesimo frame, temperatura candidata = ((raw16 & 16320) >> 6) - 40, 56 °C nel log.
- DID sperimentali DA10F1: 22194E (mm, raw /10), 223813 (% degrado, raw *100/65535), 222001 e 22380E (odometri, raw /10 km, differenza solo coerente), 223810 (km, raw *10). Nessun valore simulato se la risposta manca; nessuna conversione livello in percentuale o soglia MIN/MAX. Non interpretare il degrado come qualità residua.
- Richiesta manuale: verifica velocità zero e progresso FAP non intermedio prima delle letture extra e prima del CAN. Budget temporale indicativo di 15 s per i DID, esclusi i tempi dei comandi in corso e della cattura CAN; eventuali dati mancanti rimangono non disponibili. Ripristino FAP invariato. Storico grafico degli ultimi 60 campioni manuali del profilo corrente (non in tempo reale). Android Auto mostra pressione/temperatura e livello/degrado se il limite griglia host lo permette.
- Collaudo: confrontare tutti i valori con uno strumento indipendente e il livello con procedura prevista dalla vettura, verificare gli avvisi FAP e la riconnessione. Nella modalità manuale non ci sono letture in marcia; la modalità automatica 2.2.13 è sperimentale separata. Compatibilità senza bypass SGW non verificata.

## Collaudo in sosta
- Attivare Oil Monitor da Impostazioni / Risparmio e funzioni avanzate.
- Auto ferma all'aperto, freno di stazionamento inserito, monitoraggio FAP connesso, rigenerazione inattiva. In Motore premere Prova Oil Monitor e confermare. Non partire durante il test. Il log della 2.2.9 ha restituito 010D : 7F0111 (servizio non supportato). Si usa il DID diesel 221002 sullo stesso header DA10F1, documentato nel CSV comunitario sopra. Solo la risposta positiva 6210020000 conferma velocità zero; qualsiasi risposta negativa, mancante, malformata o diversa da zero annulla il test. Compatibilità da collaudare.
- Una sola acquisizione passiva breve, nominalmente 700 ms dopo l'invio ATMA; il lettore deve confermare silent mode e filtro. Al termine attende il prompt ELM e ripristina la configurazione FAP. Su errore di trasporto chiude e segue il recupero esistente. Il test manuale non avvia cicli automatici.
- Consultare il registro, confrontare con strumento diagnostico indipendente, verificare il ripristino delle letture FAP. La visualizzazione di un campione scade dopo 35 s; il registro conserva l'ultimo tentativo. Nessuna soglia, allarme o conferma di normalità.
- Non usare come dispositivo di sicurezza. Se si accende la spia rossa olio, fermarsi in sicurezza e spegnere il motore.

Compilazione sul PC fidato con chiave originale, smoke test automatico con risposte simulate, APK e pacchetto FTP generati localmente. Prima pubblicare solo dopo verifica sul veicolo; GitHub Releases e server FTP non modificati. Bluetooth Classic ancora da collaudare.
