# NutriScatto

App open source per Android e iOS che stima calorie, valori nutrizionali e qualità di un pasto partendo da una foto o da una breve descrizione scritta, con diario alimentare e tracciamento dell'acqua.

[![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20iOS-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![SwiftUI](https://img.shields.io/badge/SwiftUI-iOS%2016%2B-007AFF?logo=swift&logoColor=white)](https://developer.apple.com/swiftui/)
[![Sito web](https://img.shields.io/badge/Sito%20web-pacostastich.github.io-2E7D32)](https://pacostastich.github.io)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

<div align="center">
  <img src="docs/media/nutriscatto-intro.webp" alt="NutriScatto — Video introduttivo" width="100%" />
  <p><em>▶ <a href="https://raw.githubusercontent.com/PacostaStich/NutriScatto/main/docs/media/nutriscatto-intro.mp4">Guarda / scarica il video completo in 1080p 60fps con audio (MP4)</a> · <a href="https://pacostastich.github.io">Visita il sito web</a></em></p>
</div>

## Cosa fa

- **Analisi da foto o galleria**: scatta una foto al piatto o sceglila dalla galleria (senza richiedere permessi di accesso a tutto l'archivio).
- **Registrazione scritta**: descrivi cosa hai mangiato o bevuto in linguaggio naturale, con quantità rapida (*Piccola*, *Media*, *Grande*) oppure esatta (`g`, `ml` o porzioni). Se avvii l'inserimento dal Diario, il pasto finisce sul giorno selezionato; dalla Home su Oggi.
- **Valori nutrizionali stimati**: calorie (kcal), proteine, carboidrati, grassi, zuccheri, grassi saturi, fibre, sodio, colesterolo e principali vitamine/minerali, analizzati con Gemini.
- **Valutazione del pasto**: punteggio da 0 a 100, grado A–E stile Nutri-Score, punti di forza, aspetti a cui fare attenzione, ingredienti stimati, possibili allergeni e alternative più sane.
- **Modifica porzione, grammi e calorie**: puoi cambiare moltiplicatore (`0.5x`, `1x`, `1.5x`, `2x`) oppure regolare direttamente grammi/ml e calorie, sia prima di salvare sia toccando un pasto già nel diario. I macro si ricalcolano in automatico, con pulsante per ripristinare la stima iniziale.
- **Diario alimentare offline**: i pasti restano salvati sul telefono, divisi per giorno. C'è un calendario settimanale (Lun–Dom) con stato di completamento degli obiettivi, media calorie e cambio settimana.
- **Obiettivi giornalieri**: calcolo automatico del fabbisogno (formula Mifflin-St Jeor in base a sesso, età, peso, altezza, attività e obiettivo) oppure inserimento manuale di calorie e macro. Nei risultati vedi subito quanto il pasto incide sul totale della giornata.
- **Acqua e promemoria**: contatore giornaliero dei bicchieri d'acqua (~250 ml) con obiettivo personalizzabile e totale in litri. Puoi attivare promemoria periodici ogni 2, 3 (predefinito), 4 o 6 ore, sospesi di notte (23:00–07:00) e quando raggiungi l'obiettivo. C'è anche un promemoria mattutino per registrare i pasti (~07:00 nei feriali, ~09:00 nel weekend).
- **Interfaccia**: tre tab (**Home**, **Diario**, **Obiettivi**), tema chiaro e scuro, supporto a smartphone e tablet, cronologia delle analisi recenti. I pasti senza foto mostrano un'icona legata alla categoria (cibo, bevanda, dolce, snack, frutta e verdura).

## Installazione

Scarica i pacchetti dall'ultima [Release GitHub](https://github.com/PacostaStich/NutriScatto/releases) oppure visita il [sito web di NutriScatto](https://pacostastich.github.io).

### Android (7.0+)
1. Scarica `NutriScatto-vX.Y.Z.apk`.
2. Apri il file e installalo.

*(Nota: se hai ancora una versione `v0.1.3` o precedente, devi disinstallarla prima di installare una nuova build perché dalla `v0.1.4` la chiave di firma è cambiata.)*

### iOS (16+)
> **Nota:** la versione iOS (`.ipa`) viene rilasciata solo nelle uscite principali (`v0.x`, es. `v0.2.0`, `v0.3.0`, `v0.4.0`), non nelle patch intermedie (`v0.x.y`).

1. Scarica `NutriScatto-vX.Y.Z.ipa` (non firmato) dall'ultima release `v0.x`.
2. Installalo su iPhone o iPad tramite **AltStore**, **SideStore**, **Sideloadly** o **TrollStore**.

Con un Apple ID gratuito DeviceCheck non è attivo sulle build sideload: se Firebase App Check è forzato sul progetto, apri **Obiettivi → Configurazione IA** nell'app e inserisci un *App Check Debug Token* oppure una tua *Gemini API Key* (salvata nel Keychain iOS).

## Come è fatta

- **Android**: Kotlin, Coroutines/StateFlow, Jetpack Compose, Material 3, Room per il database locale, WorkManager per i promemoria.
- **iOS**: app nativa in SwiftUI (`ios/`) con le stesse funzioni principali di Android.
- **Analisi IA**: Gemini tramite Firebase AI Logic (risposta JSON strutturata) e Firebase App Check. Su iOS è previsto anche un fallback diretto tramite Gemini API Key personale.
- **Privacy dei dati**: diario, obiettivi e idratazione restano sul dispositivo. Solo la foto o la descrizione testuale del pasto vengono inviate a Gemini per l'analisi.

## Compilare da sorgente

### Android
1. Apri il progetto con **Android Studio** (con AGP 9.x e JDK 11+).
2. Crea un progetto Firebase con **Firebase AI Logic** e **Firebase App Check** attivi, poi metti il tuo `google-services.json` in `app/google-services.json`.
   - Per le build di release, sostituisci anche `recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml` con la tua chiave.
3. Compila l'APK di debug:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Lo trovi in `app/build/outputs/apk/debug/app-debug.apk`.

### iOS
Il progetto si trova in `ios/` e viene compilato automaticamente in un `.ipa` non firmato dal workflow GitHub Actions [`.github/workflows/build-ios-ipa.yml`](.github/workflows/build-ios-ipa.yml).

Per compilare con Firebase AI Logic, aggiungi il tuo `GoogleService-Info.plist` in `ios/NutriScatto/Resources/` (oppure come secret GitHub `IOS_GOOGLE_SERVICE_INFO_PLIST_BASE64`).

## Disclaimer

I valori nutrizionali sono stime generate dall'IA a partire da una foto o da un testo e servono solo a scopo indicativo. Non sostituiscono il parere di un medico o di un nutrizionista.

## Licenza

Distribuito con licenza **MIT**. Vedi [LICENSE](LICENSE).
