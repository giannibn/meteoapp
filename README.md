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
