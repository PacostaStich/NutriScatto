# Changelog

Tutte le modifiche rilevanti a **NutriScatto** sono documentate in questo file.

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
