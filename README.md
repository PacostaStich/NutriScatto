# NutriScatto

**Analisi nutrizionale e valutazione della salubrità di cibi e bevande tramite fotocamera e IA su Android e iOS.**

[![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20iOS-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![SwiftUI](https://img.shields.io/badge/SwiftUI-iOS%2016%2B-007AFF?logo=swift&logoColor=white)](https://developer.apple.com/xcode/swiftui/)
[![Material 3](https://img.shields.io/badge/UI-Material%203-1E4D3B)](https://m3.material.io)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

<div align="center">
  <img src="docs/media/nutriscatto-intro.webp" alt="NutriScatto — Video introduttivo" width="100%" />
  <p><em>▶ <a href="https://raw.githubusercontent.com/PacostaStichh/NutriScatto/main/docs/media/nutriscatto-intro.mp4">Guarda / scarica il video completo in 1080p 60fps con audio (MP4)</a></em></p>
</div>

## Panoramica

**NutriScatto** è un'applicazione Android open source sviluppata in **Kotlin** e **Jetpack Compose** che permette di scattare una foto o selezionare un'immagine dalla galleria di qualsiasi cibo o bevanda per ottenere istantaneamente:

- **Stima delle calorie (kcal)** e percentuale del fabbisogno giornaliero (su base 2000 kcal)
- **Ripartizione dei macronutrienti**: proteine, carboidrati e grassi con barra proporzionale e contributo calorico percentuale
- **Valori nutrizionali dettagliati**: zuccheri, grassi saturi, fibre, sodio, colesterolo e principali vitamine/minerali
- **Indice di Salubrità (0–100)** con indicatore circolare animato e **grado A–E** stile Nutri-Score
- **Analisi qualitativa**: punti di forza, aspetti a cui prestare attenzione, ingredienti stimati, possibili allergeni, consiglio nutrizionale e alternativa più salutare
- **Moltiplicatore di porzione interattivo** (`0.5x`, `1x`, `1.5x`, `2x`) con ricalcolo immediato di tutti i valori
- **Diario alimentare persistente**: salvataggio locale dei pasti su database Room con riepilogo giornaliero, navigazione tra i giorni e impatto in tempo reale sull'obiettivo nei risultati
- **Obiettivi giornalieri personalizzabili**: calcolo guidato del fabbisogno (formula Mifflin-St Jeor) e modifica manuale di calorie e macronutrienti
- **Idratazione e promemoria**: contatore giornaliero dei bicchieri d'acqua con obiettivo personalizzabile, promemoria mattutino per registrare cibi e bevande (~07:00 feriali, ~09:00 weekend), notifiche periodiche opzionali per l'acqua (WorkManager) con fascia silenziosa notturna e onboarding notifiche al primo avvio
- **Calendario settimanale e navigazione a 3 tab**: barra inferiore *Home*, *Diario* e *Obiettivi* con vista settimanale interattiva (completamento obiettivi, media calorie, indicatore acqua raggiunta)
- **Cronologia della sessione** per rivedere le analisi appena effettuate
- **Layout adattivo** per smartphone, pieghevoli e tablet con supporto a tema chiaro e scuro
- **Port nativo iOS (SwiftUI)**: disponibile come file `.ipa` non firmato per sideloading su iPhone/iPad (iOS 16+)

---

## Architettura e Tecnologie

- **Linguaggio**: Kotlin + Coroutines & StateFlow
- **UI**: Jetpack Compose + Material Design 3 (`Fraunces`, `Plus Jakarta Sans`, `JetBrains Mono`)
- **Architettura**: MVVM (`ScannerViewModel` + `FoodNutritionAnalyzer`)
- **Database locale**: Room + KSP (`NutritionDatabase` + `NutritionLogRepository`) per diario alimentare, obiettivi giornalieri e idratazione
- **Attività in background**: WorkManager (`MorningReminderManager` e `HydrationReminderManager`) per il promemoria mattutino di cibi e bevande e i promemoria periodici dell'acqua
- **Intelligenza Artificiale**: Firebase AI Logic (Gemini multimodale con schema JSON strutturato e streaming) + Firebase App Check
- **Fotocamera & Galleria**: `ActivityResultContracts.TakePicture` con `FileProvider` e Android Photo Picker (`PickVisualMedia`) senza permessi di archiviazione invasivi

---

## Requisiti e Compilazione

1. **Android Studio** (versione recente con AGP 9.x e JDK 11+)
2. **Progetto Firebase** con **Firebase AI Logic** e **Firebase App Check** abilitati:
   - Inserisci il tuo file `google-services.json` in `app/google-services.json`
   - Per le build di release, configura `recaptcha_site_key` nelle risorse Android (`res/values/`)
3. Compila e installa l'APK di debug:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   L'APK generato si trova in `app/build/outputs/apk/debug/app-debug.apk`.

### iOS (`.ipa` per sideloading)

Il port nativo SwiftUI si trova in `ios/` e viene compilato automaticamente in un `.ipa` non firmato dal workflow GitHub Actions [`.github/workflows/build-ios-ipa.yml`](.github/workflows/build-ios-ipa.yml) su `macos-26`.

1. Scarica `NutriScatto-vX.Y.Z.ipa` dall'ultima [Release GitHub](https://github.com/PacostaStichh/NutriScatto/releases).
2. Installa il file `.ipa` su iPhone tramite **AltStore**, **SideStore**, **Sideloadly** o **TrollStore**.
3. Per la compilazione locale/CI con Firebase AI Logic, inserisci il tuo `GoogleService-Info.plist` in `ios/NutriScatto/Resources/` (o nel GitHub Secret `IOS_GOOGLE_SERVICE_INFO_PLIST_BASE64`).
4. **Nota App Check (sideloading):** con un Apple ID gratuito non è attivo App Attest. Se Firebase App Check è forzato sul progetto, apri **Obiettivi → Configurazione IA (iOS)** per inserire un *App Check Debug Token* (oppure una tua *Gemini API Key* salvata nel Keychain iOS).

---

## Disclaimer

Le stime nutrizionali generate da NutriScatto si basano sull'analisi visiva dell'immagine e hanno scopo puramente informativo. Non sostituiscono il parere di un medico o di un nutrizionista professionista.

---

## Licenza

Questo progetto è distribuito con licenza open source **MIT**. Consulta il file [LICENSE](LICENSE) per i dettagli.
