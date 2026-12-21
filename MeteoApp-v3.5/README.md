# MeteoApp

App meteo personale per Android, con interfaccia ispirata a meteo.it: ricerca città, schede per giorno
(Oggi, Domani, Ven 18 dic…), fasce Notte / Mattina / Pomeriggio / Sera e tabella oraria.
Gratuita, senza pubblicità, senza account e senza chiavi API.

## Open source e dati pubblici

| Cosa | Fonte | Licenza |
|---|---|---|
| Previsioni meteo | [Open-Meteo.com](https://open-meteo.com/), servizio pubblico gratuito | dati CC BY 4.0, server open source |
| Ricerca città | Geocoding API di Open-Meteo | CC BY 4.0 |
| Interfaccia | Kotlin + Jetpack Compose | Apache 2.0 |
| Rete | Retrofit, OkHttp, Gson | Apache 2.0 |
| Codice di questa app | questo progetto | MIT (file `LICENSE`) |

Open-Meteo si usa gratis per scopi non commerciali; l'attribuzione è mostrata in fondo a ogni schermata.

## Come compilare

Serve Android Studio (Hedgehog o più recente) con JDK 17 o superiore.

1. *File > Open* e scegli la cartella `MeteoApp`.
2. Attendi la sincronizzazione di Gradle.
3. *Build > Build APK(s)*. L'APK di debug è in `app/build/outputs/apk/debug/app-debug.apk`.

Da riga di comando, con Gradle e l'Android SDK installati: `gradle assembleDebug`.

Per installarlo sul telefono basta copiare l'APK e abilitare "Installa app sconosciute" per l'app che lo apre.

## Struttura

```
app/src/main/java/com/meteo/app/
├── MainActivity.kt         avvio, ricorda l'ultima città
├── data/
│   ├── WeatherModels.kt    modelli, codici meteo, formati data
│   └── Api.kt              chiamate a Open-Meteo
└── ui/
    ├── WeatherViewModel.kt stato e ricerca
    ├── WeatherScreen.kt    tutta l'interfaccia
    └── theme/Theme.kt      colori
```


## Novità della versione 3.0
- Schede con scorrimento col dito: 16 GG, Oggi, Ore, Radar, Ambiente
- Dati in verticale, icone meteo disegnate, grafica rinnovata
- Radar e mappe (Windy), pioggia nei prossimi minuti, pollini, mare, località preferite
- Sette widget: Ora, Dettagli, Oggi, Grafico 24 ore, Pioggia, Settimana, Completo

## v3.1
- Interfaccia scura in stile ilMeteo.it: schede blu scuro semitrasparenti su sfondo meteo, testata con temperatura, località e ricerca, striscia notizie (avvisi/pioggia), barra di navigazione in basso (16 GG, Oggi, Ore, Radar, Ambiente).
- 16 GG: righe con probabilità di pioggia, icona, minima/massima, vento km/h e m/s; meteogramma a barre.
- Impostazioni → Sfondo: Animato (colori e nuvole che seguono il meteo) o Neutro (blu fisso).

## v3.3
- Radar: nuovo «Radar live» con mappa propria (OpenStreetMap/CARTO) e radar RainViewer animato.
- Mappe Windy più complete: Radar + fulmini, Pioggia, Vento, Raffiche, Temperatura, Nuvole, Neve al suolo, Onde, Temperatura del mare, Correnti; opzioni Isobare, modello (ECMWF, ICON, GFS) e quota (suolo, 1500, 3000, 5500 m) per vento e temperatura.

## v3.4
- Radar live disegnato direttamente dall'app (nessun WebView): mappa, radar animato, trascinamento, zoom, play/pausa e barra del tempo.

## v3.5
- 16 GG: nome del giorno completo (es. «Mercoledì 23») senza tagli; striscia METEO su due righe.
