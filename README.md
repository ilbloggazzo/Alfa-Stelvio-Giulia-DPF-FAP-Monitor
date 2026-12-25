# Alfa Stelvio / Giulia DPF & FAP Monitor · 2.2.53 (93)

**Versione di prova per Android.** Questo ramo contiene i sorgenti. La verifica in auto è ancora da completare. Per l’APK già pubblicato, consulta la [pagina principale](https://github.com/ilbloggazzo/Alfa-Stelvio-Giulia-DPF-FAP-Monitor).

## Cosa provare

- In **Impostazioni → Audio e vibrazione → Notifica di attesa OBD**, disattiva solo questa categoria nelle impostazioni Android. Lascia attivi il monitoraggio OBD e gli avvisi FAP.
- Controlla la notifica alla prima risposta della centralina e dopo 30 secondi dalla chiusura della sessione.
- Verifica la scheda Motore sul telefono e su Android Auto a veicolo fermo. Alcune letture dipendono dal veicolo, dal lettore e dai sensori abilitati.
- L’invito al [gruppo Telegram](https://t.me/+nvUV3g_yNpBiZTE0) appare una volta sul telefono. Il collegamento resta in Assistenza e informazioni.

## Compilazione Windows

Leggi [LEGGIMI.txt](LEGGIMI.txt) prima di eseguire COMPILA_APK.bat. La procedura ufficiale richiede la chiave di firma originale, che rimane privata. Il supporto Android Auto è sperimentale e usa una libreria esterna scaricata durante la compilazione.

## English

**Test build, source only.** In-car validation is pending. The official build requires the original private signing key. Android Auto support is experimental and downloads a third-party library at build time.

To hide the standby notification, open the OBD standby notification settings under Sound and vibration and disable only that Android notification category. Leave OBD monitoring and DPF alerts enabled. Check the notification when the ECU responds and 30 seconds after the session ends.
