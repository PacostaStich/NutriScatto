# Changelog

Tutte le modifiche rilevanti a **NutriScatto** sono documentate in questo file.

## [v1.5.0] - 2026-12-22

### Nuove Funzionalità
- **Registrazione pasti scritta con analisi AI (Android e iOS)**:
  - **Bottom Sheet ibrido "Descrivi cosa hai mangiato"**: nuova terza modalità accanto a fotocamera e galleria per descrivere un alimento, una bevanda o un pasto composto in linguaggio naturale, con sezione opzionale per la quantità tramite chip rapidi (**Piccola / Media / Grande**) oppure valore numerico esatto con unità (**`g` / `ml` / `porzioni`**).
  - **Analisi AI testuale completa**: `FoodNutritionAnalyzer` (sia Firebase AI Logic sia REST fallback su iOS) stima calorie, macronutrienti, micronutrienti, Nutri-Grade, ingredienti, allergeni e consigli, rispettando rigorosamente eventuali grammi/ml indicati dall'utente e aggregando pasti composti in un'unica scheda Risultati con modifica rapida di porzione e calorie prima del salvataggio.
  - **Punti d'accesso contestuali**: pulsante full-width nella Hero Card della Home, pulsante rapido **Scrivi pasto** nella sezione *Pasti del giorno* del Diario e terza azione nelle schermate Risultato post-salvataggio ed Errore (con pulsante **Modifica descrizione** che riapre il foglio già precompilato in caso di errore o input non alimentare).
  - **Salvataggio contestuale per data**: avviando dalla Home salva su *Oggi*; avviando dal Diario salva sul giorno attualmente selezionato nel calendario settimanale (es. *Ieri* o date precedenti), mostrando chiaramente la data nella schermata Risultati e calcolando il `GoalImpactBanner` sui totali di quel giorno.

### Miglioramenti UX e Interfaccia
- **Stile botanico e icone di categoria per pasti senza foto**: nei Risultati i pasti scritti mostrano un header botanico coerente con la Hero Card, badge *"Da descrizione"* e riepilogo del testo inserito; in analisi in corso una card animata con la descrizione; nelle Analisi recenti e nel Diario una miniatura pulita abbinata alla categoria (*Cibo/Piatto unico*, *Bevanda*, *Dolce*, *Snack*, *Frutta e Verdura*).

## [v1.4.0] - 2026-12-21

### Nuove Funzionalità
- **Modifica di grammi e calorie dei pasti (Android e iOS)**:
  - **Schermata risultato analisi**: accanto ai preset rapidi (`0.5x`, `1x`, `1.5x`, `2x`), la nuova card *Porzione e valori* consente di regolare direttamente **Quantità (`g`/`ml`)** e **Calorie (`kcal`)** tramite input numerico o pulsanti `- / +` (`±10 g/ml`, `±25 kcal`) con pulsante **Ripristina** per tornare alla stima iniziale.
  - **Modifica dei pasti nel Diario**: toccando una voce del diario (o la nuova icona matita) si apre un **Bottom Sheet** con modifica di quantità e calorie, anteprima live di **Proteine, Carboidrati e Grassi** e pulsante **Salva modifiche**.
  - **Ricalcolo coerente senza drift**: modificare i grammi riscala proporzionalmente calorie e macro (preservando un'eventuale densità calorica personalizzata); modificare le calorie lascia fermi i grammi e riscala proporzionalmente i macro.
  - **Migrazione database Room (`v2 → v3`)**: aggiunte le colonne nullable `servingWeightOrVolume` e `servingUnit` a `food_log_entries` (e campi opzionali retrocompatibili su iOS) con parser automatico per le voci precedenti.

### Miglioramenti UX e Interfaccia
- **Pillola flottante più trasparente stile Liquid Glass (Android)**: alleggerita la tinta del vetro (`~26–28%` con blur `18.dp`), resa semi-trasparente la capsula della tab attiva (`~48–52%`), definito un bordo speculare luminoso e migliorato il contrasto di icone ed etichette in tema chiaro e scuro. (La `TabView` nativa iOS resta invariata.)

## [v1.3.1] - 2026-12-21

### Miglioramenti UX e Interfaccia
- **Barra tab flottante a pillola con effetto frosted glass (Android)**: sostituita la `NavigationBar` standard con una pillola compatta e centrata in basso (`NutriFrostedPillBottomBar`) dotata di blur dinamico in tempo reale tramite **Haze** (`1.5.4`) su Android 12+ e fallback traslucido su Android 7–11.
- **Indicatore scorrevole e feedback tattile**: aggiunta capsula attiva interna (`primaryContainer`) con animazione a molla, icona ed etichetta sempre visibili su tutti e 3 i tab (**Home**, **Diario**, **Obiettivi**), scala morbida sull'icona selezionata e leggero feedback aptico al cambio tab.
- **Bordi e scorrimento rifiniti**: ridotta la sfumatura inferiore (`verticalScrollEdgeFade`) nelle tre schermate principali così le card scorrono visibilmente dietro il vetro satinato della pillola, con piena coerenza tra tema chiaro e scuro.

## [v1.3.0] - 2026-12-21

### Nuove Funzionalità
- **App nativa iOS in SwiftUI (`.ipa`)**: introdotto il port nativo iOS (`ios/`) con parità funzionale rispetto ad Android (scansione fotocamera/galleria, analisi nutrizionale Gemini tramite **Firebase AI Logic**, diario persistente, obiettivi Mifflin-St Jeor, idratazione, promemoria locali e calendario settimanale). Pacchetto `.ipa` non firmato compilato via GitHub Actions (`macos-26`) per sideloading con **AltStore**, **SideStore**, **Sideloadly** o **TrollStore**.
- **Configurazione IA opzionale su iOS**: nuova sezione espandibile *Configurazione IA (iOS)* nella tab *Obiettivi* per inserire un eventuale **App Check Debug Token** (utile se App Check è forzato su installazioni sideload) oppure una **Gemini API Key** personale salvata nel Keychain iOS.
- **Calendario settimanale interattivo**: nuova card settimanale (*Lun–Dom*) nel Diario con stato giornaliero di completamento obiettivi, anelli di avanzamento, indicatore idratazione raggiunta, media calorie settimanale e navigazione rapida tra le settimane.

### Miglioramenti UX e Interfaccia
- **Nuova navigazione a 3 tab**: riorganizzata l'app in **Home**, **Diario** e **Obiettivi** con bottom bar dedicata su Android e `TabView` nativa su iOS.
- **UI rinnovata**: flussi di scansione, riepilogo giornaliero e personalizzazione obiettivi più puliti e immediati.

## [v1.2.2.2] - 2026-12-20

### Miglioramenti UX e Interfaccia
- **Ridimensionamento icona dell'app**: ridotta la scala del foreground dell'icona adattiva (e rigenerate le icone legacy) per rientrare correttamente nella safe zone di Android ed evitare ritagli o proporzioni eccessive su launcher come Samsung One UI.

## [v1.2.2.1] - 2026-12-20

### Miglioramenti UX e Affidabilità
- **Notifiche meno frequenti**: rimossi i preset troppo ravvicinati (*30 min* e *1 ora*) per i promemoria dell'acqua. Nuove opzioni disponibili: *2 ore*, *3 ore* (nuovo valore predefinito), *4 ore* e *6 ore*.
- **Protezione anti-raffica per WorkManager**: aggiunta una finestra di flessibilità (`15 min`) e un controllo di cooldown sull'ultimo invio effettivo per evitare notifiche ravvicinate (~1 ora).
- **Migrazione automatica delle pianificazioni**: all'avvio dell'app gli utenti con versioni precedenti ricevono automaticamente l'aggiornamento della pianificazione dei promemoria (eventuali impostazioni da 30/60 min passano a 3 ore).

## [v1.2.2] - 2026-12-20

### Miglioramenti UX e Interfaccia
- **Nuova icona dell'app**: aggiornata l'icona di NutriScatto con una versione adattiva ad alta risoluzione e nuove icone legacy e rotonde per tutte le densità.

### Correzioni di bug
- **Affidabilità Firebase App Check**: protetta l'inizializzazione singola di App Check e localizzato in italiano il messaggio di errore in caso di verifica non riuscita.

## [v1.2.1] - 2026-12-19

### Nuove Funzionalità
- **Promemoria mattutino per cibi e bevande**: notifica giornaliera gestita tramite WorkManager (circa alle *07:00* nei giorni feriali e circa alle *09:00* nel weekend) per ricordarti di registrare cibi e bevande.
- **Richiesta notifiche al primo avvio**: nuova finestra di benvenuto alla prima apertura che spiega quali notifiche invia l'app (promemoria mattutino e promemoria acqua opzionale) e richiede il permesso `POST_NOTIFICATIONS`.

### Miglioramenti UX e Interfaccia
- **Flusso permessi più pulito**: rimossa la richiesta del permesso notifiche dalla schermata *Obiettivi giornalieri*; se le notifiche sono disattivate, lo switch mostra un avviso per abilitarle dalle impostazioni del dispositivo.

### Nota importante sull'aggiornamento
- Questa versione è firmata con una **nuova chiave crittografica**: **non è possibile aggiornare direttamente** da `v1.2.0` o versioni precedenti. È necessario disinstallare la vecchia versione prima di installare `v1.2.1`.

## [v1.2.0] - 2026-12-19

### Nuove Funzionalità
- **Monitoraggio dell'idratazione giornaliera**: contatore rapido dei bicchieri d'acqua (~250 ml ciascuno) con obiettivo personalizzabile, riepilogo in litri e persistenza locale su database Room (`daily_hydration`, migrazione automatica v1 → v2).
- **Promemoria per bere acqua (opzionali)**: notifiche periodiche gestite tramite WorkManager con frequenza configurabile (*30 min*, *1 ora*, *2 ore*, *3 ore*, *4 ore*), sospensione automatica nelle ore notturne (*23:00–07:00*) o a obiettivo giornaliero raggiunto e richiesta del permesso `POST_NOTIFICATIONS`.

### Miglioramenti UX e Interfaccia
- **Hero card e tema rinnovati**: introdotto un gradiente editoriale al posto dell'immagine statica della hero card e nuova palette semantica per l'idratazione in tema chiaro e scuro.
- **Scorrimento più curato**: aggiunto l'effetto di sfumatura progressiva ai bordi (`ScrollEdgeFade`) nelle schermate scorrevoli.

## [v1.1.0] - 2026-12-18

### Nuove Funzionalità
- **Diario alimentare persistente (Room)**: salva i pasti analizzati in un database locale persistente con miniature salvate su dispositivo, riepilogo giornaliero di calorie e macronutrienti, navigazione tra i giorni (*Oggi*, *Ieri* e date precedenti) e rimozione rapida delle voci.
- **Obiettivi giornalieri personalizzabili**: nuova schermata *Obiettivi giornalieri* con **calcolo guidato** del fabbisogno (formula Mifflin-St Jeor in base a sesso, età, peso, altezza, livello di attività e finalità) e **modifica manuale** di calorie, proteine, carboidrati e grassi con ripartizione percentuale in tempo reale.
- **Impatto sull'obiettivo nei risultati**: banner contestuale nella schermata di analisi che mostra l'effetto dell'alimento sul target giornaliero (calorie rimanenti/eccedenti e avvisi sui macro), con pulsanti per aggiungere al diario, aggiornare la porzione o rimuovere il pasto.

### Miglioramenti UX e Interfaccia
- **Sezioni espandibili e Crediti**: sezione *"Come funziona"* comprimibile nella schermata iniziale e nuova sezione **Crediti** con licenza MIT e collegamento al profilo GitHub.

## [v1.0.1] - 2026-12-18

### Miglioramenti UX e Interfaccia
- **Schermata iniziale semplificata**: rimossi il campo note opzionale e i tag rapidi (*Fatto in casa*, *Senza zucchero*, *Integrale*, *Porzione piccola*) per un flusso di scansione più immediato e diretto.
- **Hero card rinnovata**: sostituita l'immagine hero con una versione più pulita e rimosso il badge "Scansione Istantanea" per migliorare leggibilità e gerarchia visiva.
- **Analisi AI più snella**: semplificato il prompt inviato a Gemini rimuovendo la gestione delle note testuali opzionali.

## [v1.0.0] - 2026-12-17

### Prima Release Pubblica

#### Funzionalità principali
- **Scansione da fotocamera o galleria**: acquisizione foto tramite fotocamera nativa o Android Photo Picker (senza permessi di archiviazione).
- **Calcolo calorie e macronutrienti**: stima automatica tramite Gemini (Firebase AI Logic) di kcal, proteine, carboidrati, grassi, zuccheri, grassi saturi, fibre, sodio, colesterolo e micronutrienti chiave.
- **Valutazione della salubrità**: punteggio 0–100 con indicatore circolare animato, classificazione A–E stile Nutri-Score, punti di forza, aspetti da considerare, ingredienti rilevati, possibili allergeni e alternative più salutari.
- **Moltiplicatore di porzione live**: ridimensionamento rapido (`0.5x`, `1x`, `1.5x`, `2x`) con ricalcolo istantaneo dei valori nutrizionali.
- **Contesto rapido opzionale**: tag veloci (*Fatto in casa*, *Senza zucchero*, *Integrale*, *Porzione piccola*) e campo note libero per affinare la stima.
- **Cronologia di sessione**: elenco delle analisi recenti consultabile rapidamente.
- **Design editoriale adattivo**: tema Material 3 chiaro e scuro ottimizzato per smartphone e tablet.
