# Changelog

Tutte le modifiche concrete a **NutriScatto**, versione per versione.

## [v0.4.0] - 2026-12-23
- Migliorata la leggibilità di badge Nutri-Score, pulsante `+` dell'acqua, spunta del calendario e valori `kcal` in tema chiaro e scuro (Android e iOS).
- Aggiunto il supporto alla dimensione testo di sistema (Dynamic Type) su iOS e adattati i pulsanti e le schede principali per evitare testi tagliati.
- Ingrandite le aree di tocco su frecce del calendario, pulsanti elimina e **Copia in oggi** (Android e iOS) e chiusura del banner in Home su iOS.
- Le schede delle **Analisi recenti** su iOS ora si comportano come pulsanti nativi; aggiunte etichette per screen reader su controlli solo-icona e giorni del calendario (con stato e acqua raggiunta).
- Le animazioni rispettano ora l'impostazione di riduzione movimento di sistema su Android e iOS.
- I messaggi di conferma **pasto copiato** e **obiettivi salvati** su Android restano visibili in basso sopra la barra di navigazione anche se hai scorso la pagina.
- Uniformate le icone delle tab **Diario** e **Obiettivi** su iOS tra stato attivo e inattivo.
- Build iOS `.ipa` inclusa (comprende anche i miglioramenti grafici e funzionali introdotti da `v0.3.1` a `v0.3.6`).

## [v0.3.6] - 2026-12-23
- Rimosso il pallino colorato finale e lo stacco vuoto dalle barre di progresso (macro, idratazione ed **Energia stimata**) su Android.
- Corretta la scritta `kcal` in **Energia stimata** (Android e iOS): ora resta sempre orizzontale accanto al numero anche con 3 o più cifre.
- Rimossa la mini-scheda **Idratazione** da **Obiettivo di oggi** (Android e iOS), lasciando solo la scheda dedicata subito sotto nel **Diario**.
- Aggiunto lo scorrimento delle tab sulla barra in basso di Android: tenendo il dito sulla tab attiva puoi scorrere con effetto elastico e vibrazione a ogni tab attraversata; la schermata cambia al rilascio.
- Release pubblicata solo per Android (la build iOS esce solo nelle release `v0.x`).

## [v0.3.5] - 2026-12-23
- Aggiunto il tasto **Copia in oggi** sui pasti dei giorni passati nel **Diario**: copia subito il pasto nel giorno corrente, resta sul giorno aperto e mostra una conferma.
- Nella modifica manuale dei valori giornalieri in **Obiettivi**, i 4 campi ora sono disposti in griglia 2×2 (`Calorie` + `Proteine`, `Carboidrati` + `Grassi`) così i titoli si leggono per intero.
- Aggiornato il primo punto di **Come funziona** (in **Informazioni**) per includere galleria, descrizione a parole e copia dai giorni precedenti.
- Rinnovata la tab **Home**: tolta l'icona accanto al titolo **NutriScatto**, sostituito il vecchio banner con una card **Scatta foto** su sfondo chiaro sfumato, due riquadri **Galleria** e **Scrivi pasto** e lo stato vuoto di **Analisi recenti**.
- Modifiche applicate ai sorgenti Android e iOS; release pubblicata solo per Android (la build iOS esce solo nelle release `v0.x`).

## [v0.3.4] - 2026-12-23
- Nelle **Analisi recenti** della Home e nei **Pasti del giorno** del Diario ora compaiono solo nome del pasto e calorie (tolti verdetto testuale, porzione e riga dei macronutrienti P/C/G, che restano visibili aprendo il pasto).
- Tolta l'icona della matita dalle righe dei **Pasti del giorno**: per aprire la modifica basta toccare la riga.
- Calendario settimanale nel **Diario** alleggerito con più spazio interno: rimossi il riepilogo (`0/7 obiettivi` e media kcal) e la legenda in basso.
- Modifiche applicate ai sorgenti Android e iOS; release pubblicata solo per Android (la build iOS esce solo nelle release `v0.x`).

## [v0.3.3] - 2026-12-23
- Quando l'analisi di una foto o di un pasto scritto incontra un errore imprevisto, l'app prova automaticamente il modello di riserva prima di mostrare l'errore.
- I messaggi di errore sono ora in italiano e indicano se il problema riguarda la connessione, un timeout, la sicurezza dell'app o il servizio, includendo il dettaglio dell'errore se non rientra tra i casi noti (invece del generico "Something unexpected happened").
- Release pubblicata solo per Android (la build iOS esce solo nelle release `v0.x`).

## [v0.3.2] - 2026-12-23
- Rimossa la sezione **Obiettivo di oggi** dalla schermata Home: ora la Home mostra solo le opzioni per analizzare o scrivere un pasto (e le eventuali analisi recenti).
- Tutto il riepilogo giornaliero (calendario settimanale, obiettivo di oggi, acqua e pasti) resta raccolto nella scheda **Diario**.
- Release pubblicata solo per Android (la build iOS esce solo nelle release `v0.x`).

## [v0.3.1] - 2026-12-22
- Aggiunto un avvertimento nella schermata Obiettivi quando un utente sotto i 18 anni sceglie **Perdere peso**.
- Al salvataggio viene mostrata una conferma dedicata con possibilità di passare direttamente a **Mantenere** (aggiornando i valori consigliati) oppure proseguire comunque.
- Release pubblicata solo per Android (la build iOS esce solo nelle release `v0.x`).

## [v0.3.0] - 2026-12-22
- Aggiunta la registrazione dei pasti scrivendo cosa hai mangiato (Android e iOS), con calcolo di calorie, macro e valori nutrizionali.
- Puoi indicare la quantità in modo rapido (*Piccola*, *Media*, *Grande*) oppure precisa in `g`, `ml` o porzioni.
- Accessibile dalla Home, dal Diario e dopo un'analisi o un errore (con modifica del testo già inserito).
- Se lo avvii dal Diario, il pasto viene salvato sul giorno selezionato; dalla Home su Oggi.
- Icone dedicate per i pasti senza foto (cibo, bevanda, dolce, snack, frutta e verdura).

## [v0.2.2] - 2026-12-21
- Ora puoi modificare grammi/ml e calorie dei pasti (Android e iOS), sia nei risultati dell'analisi sia toccando un pasto già salvato nel Diario.
- I macronutrienti si ricalcolano automaticamente quando cambi grammi o calorie, con pulsante **Ripristina** per tornare ai valori iniziali.
- Barra di navigazione in basso su Android resa più trasparente e leggibile.

## [v0.2.1] - 2026-12-21
- Nuova barra di navigazione a pillola flottante su Android con effetto vetro sfocato, animazione al cambio tab e leggera vibrazione.

## [v0.2.0] - 2026-12-21
- Prima versione nativa per iOS (file `.ipa` da installare via AltStore, SideStore, Sideloadly o TrollStore) con le stesse funzioni principali di Android.
- Nuova sezione **Configurazione IA** su iOS (in Obiettivi) per inserire un App Check Debug Token o una Gemini API Key personale, se necessario.
- Nuovo calendario settimanale nel Diario con riepilogo giornaliero, media calorie settimanale e cambio settimana.
- Nuova navigazione a 3 tab: **Home**, **Diario** e **Obiettivi**.

## [v0.1.7] - 2026-12-20
- Ridimensionata l'icona dell'app su Android per evitare ritagli sui launcher (come Samsung One UI).

## [v0.1.6] - 2026-12-20
- Ridotta la frequenza dei promemoria per bere acqua: rimosse le opzioni da 30 min e 1 ora. Nuovi intervalli: 2, 3 (predefinito), 4 e 6 ore.
- Evitati invii troppo ravvicinati delle notifiche. Chi aveva 30 min o 1 ora passa automaticamente a 3 ore.

## [v0.1.5] - 2026-12-20
- Nuova icona dell'app su Android.
- Corretto un problema di verifica all'avvio e tradotto in italiano il relativo messaggio di errore.

## [v0.1.4] - 2026-12-19
- **Importante**: nuova chiave di firma su Android. Per passare da `v0.1.3` o precedenti è necessario disinstallare prima la vecchia versione (i dati locali vengono azzerati). Dalla `v0.1.5` in poi gli aggiornamenti tornano normali.
- Aggiunto il promemoria mattutino per registrare cibi e bevande (~07:00 nei feriali, ~09:00 nel weekend).
- Richiesta del permesso notifiche spostata al primo avvio dell'app, con avviso in Obiettivi se sono disattivate.

## [v0.1.3] - 2026-12-19
- Aggiunto il tracciamento dell'acqua bevuta (bicchieri da ~250 ml, obiettivo personalizzabile e totale in litri).
- Aggiunti i promemoria opzionali per bere acqua (ogni 30 min, 1, 2, 3 o 4 ore), sospesi di notte (23:00–07:00) e quando raggiungi l'obiettivo.
- Aggiornata la grafica della card principale in Home e dei colori dell'idratazione.

## [v0.1.2] - 2026-12-18
- Aggiunto il diario alimentare salvato sul telefono, con totale giornaliero di calorie e macro, cambio giorno e rimozione pasti.
- Aggiunta la schermata **Obiettivi giornalieri** con calcolo automatico del fabbisogno (o modifica manuale di calorie e macro).
- Nei risultati dell'analisi ora vedi subito quanto il pasto incide sull'obiettivo giornaliero.
- Sezione "Come funziona" richiudibile nella Home e aggiunta sezione Crediti.

## [v0.1.1] - 2026-12-18
- Rimossi il campo note opzionale e i tag rapidi dalla Home per rendere la scansione più veloce.
- Aggiornata l'immagine della card principale in Home e rimosso il badge "Scansione Istantanea".

## [v0.1.0] - 2026-12-17
- Scansione di piatti e alimenti da fotocamera o galleria.
- Stima di calorie, macro, zuccheri, fibre, sodio, colesterolo e principali micronutrienti tramite Gemini.
- Punteggio 0–100, classificazione A–E, ingredienti rilevati, possibili allergeni, pro/contro e alternative più sane.
- Regolazione rapida della porzione (`0.5x`, `1x`, `1.5x`, `2x`) con ricalcolo immediato.
- Tag rapidi e campo note opzionale per aggiungere dettagli alla foto.
- Cronologia delle analisi recenti della sessione.
- Tema chiaro e scuro per smartphone e tablet.
