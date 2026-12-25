# Alfa Stelvio / Giulia DPF & FAP Monitor · 2.2.53 (93)

**Versione di prova per Android.** La verifica in auto è ancora da completare.

[Scarica APK 2.2.53 di prova / Download test APK](download/Stelvio_Giulia_DPF_FAP_Monitor_2.2.53.apk?raw=true) · [Sorgenti / Source](https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor/tree/146c6c34dbbfb6ccc7bad707f29f8bb19a050270)

SHA-256 `dd8afaa6a61a77d0f4bad66c87889cd30e66ba9d0a892925cafb89772624ddd8`

### Android Auto 2.2.53 · Colori / Colours

**Stelvio Blu Misano · Giulia Verde Montreal**

![Anteprima Android Auto con Stelvio Blu Misano e Giulia Verde Montreal](docs/images/Android-Auto-Colori-2.2.53.png)

*Anteprima con dati di esempio / Preview with sample readings*

**Italiano** — Sul telefono apri **Impostazioni → Aspetto monitor → Colore dell’app**. La scelta viene salvata per ciascun modello. Su Android Auto cambiano l’immagine dell’auto, il logo, i bordi evidenziati, le barre di avanzamento e la scheda selezionata. Lo sfondo resta nero.

**English** — On your phone, open **Settings → Monitor appearance → App colour**. Each model keeps its own selection. Android Auto updates the car image, logo, highlighted borders, progress bars and selected tab. The background stays black.

**10 opzioni / 10 options** · Standard · Rosso Alfa · Rosso Etna · Blu Misano · Blu Montecarlo · Verde Montreal · Verde Visconti · Grigio Vesuvio · Nero Vulcano · Bianco Alfa

## Cosa provare

- In **Impostazioni → Audio e vibrazione → Notifica di attesa OBD**, disattiva solo questa categoria nelle impostazioni Android. Lascia attivi il monitoraggio OBD e gli avvisi FAP.
- Controlla la notifica alla prima risposta della centralina e dopo 30 secondi dalla chiusura della sessione.
- Verifica la scheda Motore sul telefono e su Android Auto a veicolo fermo. Alcune letture dipendono dal veicolo, dal lettore e dai sensori abilitati.
- L’invito al [gruppo Telegram](https://t.me/+nvUV3g_yNpBiZTE0) appare una volta sul telefono. Il collegamento resta in Assistenza e informazioni.

## Compilazione Windows

Leggi [LEGGIMI.txt](LEGGIMI.txt) prima di eseguire COMPILA_APK.bat. La procedura ufficiale richiede la chiave di firma originale, che rimane privata. Il supporto Android Auto è sperimentale e usa una libreria esterna scaricata durante la compilazione.

## English

**Signed test APK and source code.** In-car validation is pending. The official build requires the original private signing key. Android Auto support is experimental and downloads a third-party library at build time.

To hide the standby notification, open the OBD standby notification settings under Sound and vibration and disable only that Android notification category. Leave OBD monitoring and DPF alerts enabled. Check the notification when the ECU responds and 30 seconds after the session ends.
