import SwiftUI

struct GoalsTabView: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let currentGoal: DailyGoal
    let onSaveGoal: (DailyGoal) -> Void

    @State private var sex: BiologicalSex
    @State private var ageText: String
    @State private var weightText: String
    @State private var heightText: String
    @State private var activityLevel: ActivityLevel
    @State private var weightGoal: WeightGoal

    @State private var caloriesText: String
    @State private var proteinText: String
    @State private var carbsText: String
    @State private var fatText: String

    @State private var waterGlassesTarget: Int
    @State private var hydrationReminderEnabled: Bool
    @State private var hydrationReminderIntervalMinutes: Int
    @State private var notificationPermissionDenied = false

    @State private var guidedError = false
    @State private var manualError = false
    @State private var showSavedConfirmation = false
    @State private var pendingMinorGoalSave: DailyGoal? = nil
    @State private var showMinorWeightLossAlert = false

    // iOS AI Configuration (App Check Debug Token + optional Keychain API Key)
    @State private var aiConfigExpanded = false
    @State private var debugTokenText = AppPreferences.appCheckDebugToken
    @State private var geminiKeyText = KeychainHelper.readGeminiApiKey() ?? ""
    @State private var aiConfigSaved = false

    @State private var howItWorksExpanded = false
    @State private var creditsExpanded = false

    init(currentGoal: DailyGoal, onSaveGoal: @escaping (DailyGoal) -> Void) {
        self.currentGoal = currentGoal
        self.onSaveGoal = onSaveGoal
        _sex = State(initialValue: currentGoal.sex)
        _ageText = State(initialValue: String(currentGoal.ageYears))
        let w = currentGoal.weightKg
        _weightText = State(initialValue: w.truncatingRemainder(dividingBy: 1.0) == 0 ? String(Int(w)) : String(w))
        _heightText = State(initialValue: String(currentGoal.heightCm))
        _activityLevel = State(initialValue: currentGoal.activityLevel)
        _weightGoal = State(initialValue: currentGoal.weightGoal)
        _caloriesText = State(initialValue: String(currentGoal.caloriesTarget))
        _proteinText = State(initialValue: String(currentGoal.proteinTargetGrams))
        _carbsText = State(initialValue: String(currentGoal.carbsTargetGrams))
        _fatText = State(initialValue: String(currentGoal.fatTargetGrams))
        _waterGlassesTarget = State(initialValue: min(NutriConstants.maxWaterGlassesTarget, max(NutriConstants.minWaterGlassesTarget, currentGoal.waterGlassesTarget)))
        _hydrationReminderEnabled = State(initialValue: currentGoal.hydrationReminderEnabled)
        _hydrationReminderIntervalMinutes = State(initialValue: currentGoal.hydrationReminderIntervalMinutes)
    }

    private var showMinorWeightLossWarning: Bool {
        let parsedAge = Int(ageText.trimmingCharacters(in: .whitespaces))
        return GoalCalculator.requiresMinorWeightLossWarning(
            ageYears: parsedAge,
            weightGoal: weightGoal
        )
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                Text("Obiettivi")
                    .font(NutriTheme.display(28, weight: .semibold))
                    .foregroundColor(NutriTheme.onBackground)

                if showSavedConfirmation {
                    HStack(spacing: 10) {
                        Image(systemName: "checkmark.circle.fill")
                            .foregroundColor(NutriTheme.gradeA)
                        Text("Obiettivi giornalieri salvati")
                            .font(NutriTheme.body(14, weight: .semibold))
                            .foregroundColor(NutriTheme.onPositiveSurface)
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(NutriTheme.positiveSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                }

                guidedCalculatorCard
                manualOverrideCard
                hydrationSettingsCard

                Button(action: saveGoals) {
                    HStack(spacing: 8) {
                        Image(systemName: "checkmark")
                            .font(.system(size: 16, weight: .bold))
                        Text("Salva obiettivi")
                            .font(NutriTheme.body(16, weight: .semibold))
                    }
                    .foregroundColor(NutriTheme.onPrimary)
                    .padding(.vertical, 10)
                    .frame(maxWidth: .infinity, minHeight: 54)
                    .background(NutriTheme.primary)
                    .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                }

                Text("Informazioni")
                    .font(NutriTheme.display(20, weight: .semibold))
                    .foregroundColor(NutriTheme.onBackground)
                    .padding(.top, 6)

                aiConfigurationCard
                howItWorksCard
                creditsCard
            }
            .padding(.horizontal, 20)
            .padding(.top, 16)
            .padding(.bottom, 32)
            .frame(maxWidth: 760)
            .frame(maxWidth: .infinity)
        }
        .background(NutriTheme.background.ignoresSafeArea())
        .scrollDismissesKeyboard(.interactively)
        .onChange(of: currentGoal) { updated in
            waterGlassesTarget = updated.waterGlassesTarget
            hydrationReminderEnabled = updated.hydrationReminderEnabled
            hydrationReminderIntervalMinutes = updated.hydrationReminderIntervalMinutes
        }
        .alert("Perdita di peso sotto i 18 anni", isPresented: $showMinorWeightLossAlert) {
            Button("Passa a Mantenere") {
                switchToMaintainFromWarning()
            }
            Button("Salva comunque") {
                if let goalToSave = pendingMinorGoalSave {
                    commitGoalSave(goalToSave)
                }
                pendingMinorGoalSave = nil
            }
            Button("Annulla", role: .cancel) {
                pendingMinorGoalSave = nil
            }
        } message: {
            Text("Prima dei 18 anni il corpo è ancora in crescita e ridurre le calorie senza supervisione può essere rischioso per la salute.\n\nTi consigliamo di confrontarti prima con un genitore, un medico o un nutrizionista. Vuoi passare a \"Mantenere\" oppure salvare comunque?")
        }
    }

    private var guidedCalculatorCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            VStack(alignment: .leading, spacing: 4) {
                Text("Calcolo guidato")
                    .font(NutriTheme.display(20, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                Text("Stima il tuo fabbisogno giornaliero (formula Mifflin-St Jeor), poi ritocca i numeri se vuoi.")
                    .font(NutriTheme.body(13))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }

            VStack(alignment: .leading, spacing: 6) {
                Text("Sesso biologico")
                    .font(NutriTheme.body(12, weight: .medium))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
                HStack(spacing: 10) {
                    ForEach(BiologicalSex.allCases, id: \.self) { option in
                        selectableChip(
                            title: option.label,
                            isSelected: sex == option,
                            selectedBg: NutriTheme.primaryContainer,
                            selectedFg: NutriTheme.onPrimaryContainer
                        ) { sex = option }
                    }
                }
            }

            HStack(spacing: 10) {
                numericField(title: "Età (anni)", text: $ageText, decimal: false)
                numericField(title: "Peso (kg)", text: $weightText, decimal: true)
                numericField(title: "Altezza (cm)", text: $heightText, decimal: false)
            }

            VStack(alignment: .leading, spacing: 6) {
                Text("Livello di attività")
                    .font(NutriTheme.body(12, weight: .medium))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
                FlowLayout(spacing: 8, lineSpacing: 8) {
                    ForEach(ActivityLevel.allCases, id: \.self) { level in
                        selectableChip(
                            title: level.label,
                            isSelected: activityLevel == level,
                            selectedBg: NutriTheme.primaryContainer,
                            selectedFg: NutriTheme.onPrimaryContainer
                        ) { activityLevel = level }
                    }
                }
            }

            VStack(alignment: .leading, spacing: 6) {
                Text("Finalità")
                    .font(NutriTheme.body(12, weight: .medium))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
                FlowLayout(spacing: 8, lineSpacing: 8) {
                    ForEach(WeightGoal.allCases, id: \.self) { goal in
                        selectableChip(
                            title: goal.label,
                            isSelected: weightGoal == goal,
                            selectedBg: NutriTheme.secondaryContainer,
                            selectedFg: NutriTheme.onSecondaryContainer
                        ) { weightGoal = goal }
                    }
                }
            }

            if showMinorWeightLossWarning {
                minorWeightLossWarningBanner
            }

            if guidedError {
                Text("Controlla età (14–100), peso (30–250 kg) e altezza (120–230 cm).")
                    .font(NutriTheme.body(12))
                    .foregroundColor(NutriTheme.error)
            }

            Button(action: calculateRecommended) {
                HStack(spacing: 8) {
                    Image(systemName: "wand.and.stars")
                        .font(.system(size: 15, weight: .semibold))
                    Text("Calcola obiettivi consigliati")
                        .font(NutriTheme.body(14, weight: .semibold))
                }
                .foregroundColor(NutriTheme.onPrimaryContainer)
                .padding(.vertical, 10)
                .frame(maxWidth: .infinity, minHeight: 50)
                .background(NutriTheme.primaryContainer)
                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
            }
        }
        .padding(18)
        .nutriCard(cornerRadius: 24)
    }

    private var minorWeightLossWarningBanner: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: "exclamationmark.triangle.fill")
                .font(.system(size: 18))
                .foregroundColor(NutriTheme.gradeD)
                .padding(.top, 2)
            VStack(alignment: .leading, spacing: 4) {
                Text("Avviso per minorenni")
                    .font(NutriTheme.body(14, weight: .semibold))
                    .foregroundColor(NutriTheme.onCautionSurface)
                Text("Prima dei 18 anni il corpo è ancora in crescita: impostare un deficit calorico da soli può essere rischioso per la salute. Parlane prima con un genitore, il pediatra o un nutrizionista.")
                    .font(NutriTheme.body(12))
                    .foregroundColor(NutriTheme.onCautionSurface)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(NutriTheme.cautionSurface)
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }

    private var manualOverrideCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            VStack(alignment: .leading, spacing: 4) {
                Text("Valori giornalieri (modifica manuale)")
                    .font(NutriTheme.display(20, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                Text("Puoi modificare liberamente calorie e grammi di ciascun macronutriente.")
                    .font(NutriTheme.body(13))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }

            HStack(spacing: 10) {
                numericField(title: "Calorie (kcal)", text: $caloriesText, decimal: false)
                numericField(title: "Proteine (g)", text: $proteinText, decimal: false)
            }

            HStack(spacing: 10) {
                numericField(title: "Carboidrati (g)", text: $carbsText, decimal: false)
                numericField(title: "Grassi (g)", text: $fatText, decimal: false)
            }

            if manualError {
                Text("Inserisci valori numerici validi (es. calorie tra 800 e 8000 kcal).")
                    .font(NutriTheme.body(12))
                    .foregroundColor(NutriTheme.error)
            }
        }
        .padding(18)
        .nutriCard(cornerRadius: 24)
    }

    private var hydrationSettingsCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(spacing: 12) {
                ZStack {
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(NutriTheme.waterSurface)
                    Image(systemName: "drop.fill")
                        .font(.system(size: 18))
                        .foregroundColor(NutriTheme.water)
                }
                .frame(width: 40, height: 40)

                VStack(alignment: .leading, spacing: 2) {
                    Text("Idratazione e promemoria")
                        .font(NutriTheme.display(19, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurface)
                    Text("Imposta i bicchieri giornalieri e il promemoria opzionale.")
                        .font(NutriTheme.body(12))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
            }

            VStack(spacing: 12) {
                HStack {
                    Text("Obiettivo giornaliero")
                        .font(NutriTheme.body(12, weight: .medium))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                    Spacer()
                    Text("1 bicchiere ≈ 250 ml")
                        .font(NutriTheme.body(11))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }

                HStack {
                    Button {
                        if waterGlassesTarget > NutriConstants.minWaterGlassesTarget {
                            waterGlassesTarget -= 1
                        }
                    } label: {
                        Image(systemName: "minus")
                            .font(.system(size: 18, weight: .semibold))
                            .foregroundColor(NutriTheme.onSurface)
                            .frame(width: 48, height: 48)
                            .background(NutriTheme.surfaceContainerHigh)
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    }
                    .disabled(waterGlassesTarget <= NutriConstants.minWaterGlassesTarget)
                    .accessibilityLabel("Diminuisci obiettivo bicchieri")

                    Spacer()

                    VStack(spacing: 2) {
                        Text(waterGlassesTarget == 1 ? "1 bicchiere" : "\(waterGlassesTarget) bicchieri")
                            .font(NutriTheme.mono(18, weight: .bold))
                            .foregroundColor(NutriTheme.water)
                        Text("\(NutriFormat.waterLitersItalian(glasses: waterGlassesTarget)) L al giorno")
                            .font(NutriTheme.mono(12, weight: .medium))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                    }

                    Spacer()

                    Button {
                        if waterGlassesTarget < NutriConstants.maxWaterGlassesTarget {
                            waterGlassesTarget += 1
                        }
                    } label: {
                        Image(systemName: "plus")
                            .font(.system(size: 18, weight: .semibold))
                            .foregroundColor(NutriTheme.onWaterSurface)
                            .frame(width: 48, height: 48)
                            .background(NutriTheme.waterSurface)
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    }
                    .disabled(waterGlassesTarget >= NutriConstants.maxWaterGlassesTarget)
                    .accessibilityLabel("Aumenta obiettivo bicchieri")
                }
            }
            .padding(14)
            .background(NutriTheme.surfaceContainerLow)
            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))

            Divider().overlay(NutriTheme.outlineVariant.opacity(0.45))

            Toggle(isOn: Binding(
                get: { hydrationReminderEnabled },
                set: { shouldEnable in
                    if !shouldEnable {
                        hydrationReminderEnabled = false
                        notificationPermissionDenied = false
                    } else {
                        Task {
                            let ok = await ReminderManager.isAuthorized()
                            if ok {
                                hydrationReminderEnabled = true
                                notificationPermissionDenied = false
                            } else {
                                hydrationReminderEnabled = false
                                notificationPermissionDenied = true
                            }
                        }
                    }
                }
            )) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("Promemoria per bere acqua")
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurface)
                    Text("Opzionale: ricevi una notifica periodica durante il giorno.")
                        .font(NutriTheme.body(12))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
            }

            if notificationPermissionDenied {
                Text("Le notifiche sono disattivate per NutriScatto. Abilitale dalle Impostazioni iOS per attivare questo promemoria.")
                    .font(NutriTheme.body(12))
                    .foregroundColor(NutriTheme.error)
            }

            if hydrationReminderEnabled {
                VStack(alignment: .leading, spacing: 8) {
                    Text("Frequenza promemoria")
                        .font(NutriTheme.body(12, weight: .medium))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                    FlowLayout(spacing: 8, lineSpacing: 8) {
                        ForEach(HydrationReminderInterval.allCases, id: \.self) { interval in
                            selectableChip(
                                title: interval.label,
                                isSelected: hydrationReminderIntervalMinutes == interval.rawValue,
                                selectedBg: NutriTheme.waterSurface,
                                selectedFg: NutriTheme.onWaterSurface
                            ) { hydrationReminderIntervalMinutes = interval.rawValue }
                        }
                    }
                    Text("Nessuna notifica nelle ore notturne (23:00–07:00) o quando hai già raggiunto l'obiettivo di oggi.")
                        .font(NutriTheme.body(11))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
            }
        }
        .padding(18)
        .nutriCard(cornerRadius: 24)
    }

    private var aiConfigurationCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Button {
                withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.2)) { aiConfigExpanded.toggle() }
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "key.fill")
                        .font(.system(size: 16))
                        .foregroundColor(NutriTheme.primary)
                        .frame(width: 34, height: 34)
                        .background(NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Configurazione IA (iOS)")
                            .font(NutriTheme.body(15, weight: .semibold))
                            .foregroundColor(NutriTheme.onSurface)
                        Text(AppCheckHelper.isFirebaseConfigured ? "Firebase AI Logic attivo" : "Firebase plist non trovato")
                            .font(NutriTheme.body(12))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                    }
                    Spacer()
                    Image(systemName: aiConfigExpanded ? "chevron.up" : "chevron.down")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
            }
            .buttonStyle(.plain)

            if aiConfigExpanded {
                VStack(alignment: .leading, spacing: 12) {
                    Text("Per le build iOS installate tramite sideloading (AltStore / SideStore / Sideloadly), Apple non abilita App Attest. Se Firebase App Check è forzato sul progetto, inserisci un App Check Debug Token (generato da Firebase Console) e riavvia l'app. In alternativa, puoi inserire una tua Gemini API Key salvata nel Keychain iOS.")
                        .font(NutriTheme.body(12))
                        .foregroundColor(NutriTheme.onSurfaceVariant)

                    VStack(alignment: .leading, spacing: 4) {
                        Text("App Check Debug Token (opzionale)")
                            .font(NutriTheme.body(12, weight: .medium))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                        SecureField("UUID debug token", text: $debugTokenText)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                            .font(NutriTheme.mono(13))
                            .padding(12)
                            .background(NutriTheme.surfaceContainerLow)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        Text("Gemini API Key personale (fallback Keychain)")
                            .font(NutriTheme.body(12, weight: .medium))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                        SecureField("AIza...", text: $geminiKeyText)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                            .font(NutriTheme.mono(13))
                            .padding(12)
                            .background(NutriTheme.surfaceContainerLow)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }

                    Button {
                        AppPreferences.appCheckDebugToken = debugTokenText
                        KeychainHelper.saveGeminiApiKey(geminiKeyText)
                        aiConfigSaved = true
                        Task {
                            try? await Task.sleep(nanoseconds: 2_500_000_000)
                            aiConfigSaved = false
                        }
                    } label: {
                        Text(aiConfigSaved ? "Salvato! Riavvia per applicare il Debug Token" : "Salva configurazione IA")
                            .font(NutriTheme.body(13, weight: .semibold))
                            .foregroundColor(NutriTheme.onPrimaryContainer)
                            .padding(.vertical, 8)
                            .frame(maxWidth: .infinity, minHeight: 44)
                            .background(NutriTheme.primaryContainer)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }
                }
                .padding(.top, 4)
            }
        }
        .padding(16)
        .nutriCard(cornerRadius: 20)
    }

    private var howItWorksCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Button {
                withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.2)) { howItWorksExpanded.toggle() }
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "questionmark.circle")
                        .font(.system(size: 18))
                        .foregroundColor(NutriTheme.primary)
                    Text("Come funziona")
                        .font(NutriTheme.body(15, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurface)
                    Spacer()
                    Image(systemName: howItWorksExpanded ? "chevron.up" : "chevron.down")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
            }
            .buttonStyle(.plain)

            if howItWorksExpanded {
                VStack(alignment: .leading, spacing: 10) {
                    infoStep(icon: "fork.knife", title: "Aggiungi un pasto", desc: "Scatta una foto, scegli dalla galleria, descrivi il pasto a parole oppure copialo da un giorno precedente.")
                    infoStep(icon: "flame.fill", title: "Calcolo calorie e nutrienti", desc: "Stima di kcal, proteine, carboidrati, grassi, zuccheri e fibre.")
                    infoStep(icon: "heart.text.square.fill", title: "Giudizio di salubrità", desc: "Punteggio da 1 a 100, grado A–E, pro, contro e alternative sane.")
                }
                .padding(.top, 4)
            }
        }
        .padding(16)
        .nutriCard(cornerRadius: 20)
    }

    private var creditsCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Button {
                withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.2)) { creditsExpanded.toggle() }
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "person.circle")
                        .font(.system(size: 18))
                        .foregroundColor(NutriTheme.primary)
                    Text("Crediti")
                        .font(NutriTheme.body(15, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurface)
                    Spacer()
                    Image(systemName: creditsExpanded ? "chevron.up" : "chevron.down")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
            }
            .buttonStyle(.plain)

            if creditsExpanded {
                VStack(alignment: .leading, spacing: 8) {
                    Text("Creata da PacostaStichh")
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurface)
                    Text("App open source distribuita con licenza MIT.")
                        .font(NutriTheme.body(13))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                    if let url = URL(string: "https://github.com/PacostaStichh") {
                        Link(destination: url) {
                            HStack(spacing: 6) {
                                Text("Apri @PacostaStichh su GitHub")
                                    .font(NutriTheme.body(13, weight: .semibold))
                                Image(systemName: "arrow.up.right.square")
                                    .font(.system(size: 13))
                            }
                            .foregroundColor(NutriTheme.primary)
                        }
                    }
                }
                .padding(.top, 4)
            }
        }
        .padding(16)
        .nutriCard(cornerRadius: 20)
    }

    private func infoStep(icon: String, title: String, desc: String) -> some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: icon)
                .font(.system(size: 15))
                .foregroundColor(NutriTheme.primary)
                .frame(width: 24)
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(NutriTheme.body(13, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                Text(desc)
                    .font(NutriTheme.body(12))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }
        }
    }

    private func selectableChip(
        title: String,
        isSelected: Bool,
        selectedBg: Color,
        selectedFg: Color,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Text(title)
                .font(NutriTheme.body(13, weight: isSelected ? .semibold : .medium))
                .foregroundColor(isSelected ? selectedFg : NutriTheme.onSurfaceVariant)
                .padding(.horizontal, 14)
                .padding(.vertical, 9)
                .background(isSelected ? selectedBg : NutriTheme.surfaceContainerLow)
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .stroke(isSelected ? .clear : NutriTheme.outlineVariant.opacity(0.6), lineWidth: 1)
                )
        }
        .buttonStyle(.plain)
    }

    private func numericField(title: String, text: Binding<String>, decimal: Bool) -> some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(title)
                .font(NutriTheme.body(11, weight: .medium))
                .foregroundColor(NutriTheme.onSurfaceVariant)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
            TextField("", text: text)
                .keyboardType(decimal ? .decimalPad : .numberPad)
                .font(NutriTheme.mono(15, weight: .semibold))
                .foregroundColor(NutriTheme.onSurface)
                .padding(.horizontal, 12)
                .padding(.vertical, 11)
                .background(NutriTheme.surfaceContainerLow)
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func calculateRecommended() {
        let age = Int(ageText.trimmingCharacters(in: .whitespaces))
        let weight = Double(weightText.replacingOccurrences(of: ",", with: ".").trimmingCharacters(in: .whitespaces))
        let height = Int(heightText.trimmingCharacters(in: .whitespaces))

        guard let age, (14...100).contains(age),
              let weight, (30.0...250.0).contains(weight),
              let height, (120...230).contains(height) else {
            guidedError = true
            return
        }
        guidedError = false
        manualError = false

        let calculated = GoalCalculator.calculate(
            sex: sex,
            ageYears: age,
            weightKg: weight,
            heightCm: height,
            activityLevel: activityLevel,
            weightGoal: weightGoal
        )
        caloriesText = String(calculated.caloriesTarget)
        proteinText = String(calculated.proteinTargetGrams)
        carbsText = String(calculated.carbsTargetGrams)
        fatText = String(calculated.fatTargetGrams)
        waterGlassesTarget = calculated.waterGlassesTarget
    }

    private func saveGoals() {
        let kcal = Int(caloriesText.trimmingCharacters(in: .whitespaces))
        let protein = Int(proteinText.trimmingCharacters(in: .whitespaces))
        let carbs = Int(carbsText.trimmingCharacters(in: .whitespaces))
        let fat = Int(fatText.trimmingCharacters(in: .whitespaces))

        guard let kcal, (800...8000).contains(kcal),
              let protein, (10...600).contains(protein),
              let carbs, (0...1200).contains(carbs),
              let fat, (10...400).contains(fat) else {
            manualError = true
            return
        }
        manualError = false

        let parsedAge = Int(ageText.trimmingCharacters(in: .whitespaces))
        let safeAge = min(100, max(14, parsedAge ?? currentGoal.ageYears))
        let weight = Double(weightText.replacingOccurrences(of: ",", with: ".")) ?? currentGoal.weightKg
        let height = Int(heightText) ?? currentGoal.heightCm

        let newGoal = DailyGoal(
            caloriesTarget: kcal,
            proteinTargetGrams: protein,
            carbsTargetGrams: carbs,
            fatTargetGrams: fat,
            waterGlassesTarget: waterGlassesTarget,
            hydrationReminderEnabled: hydrationReminderEnabled,
            hydrationReminderIntervalMinutes: hydrationReminderIntervalMinutes,
            isCustomized: true,
            sex: sex,
            ageYears: safeAge,
            weightKg: weight,
            heightCm: height,
            activityLevel: activityLevel,
            weightGoal: weightGoal
        )

        let ageForSafetyCheck = parsedAge ?? currentGoal.ageYears
        if GoalCalculator.requiresMinorWeightLossWarning(ageYears: ageForSafetyCheck, weightGoal: weightGoal) {
            pendingMinorGoalSave = newGoal
            showMinorWeightLossAlert = true
            return
        }

        commitGoalSave(newGoal)
    }

    private func commitGoalSave(_ goal: DailyGoal) {
        onSaveGoal(goal)
        withAnimation(reduceMotion ? nil : .default) { showSavedConfirmation = true }
        Task {
            try? await Task.sleep(nanoseconds: 2_500_000_000)
            withAnimation(reduceMotion ? nil : .default) { showSavedConfirmation = false }
        }
    }

    private func switchToMaintainFromWarning() {
        weightGoal = .maintain
        let age = Int(ageText.trimmingCharacters(in: .whitespaces))
        let weight = Double(weightText.replacingOccurrences(of: ",", with: ".").trimmingCharacters(in: .whitespaces))
        let height = Int(heightText.trimmingCharacters(in: .whitespaces))
        if let age, (14...100).contains(age),
           let weight, (30.0...250.0).contains(weight),
           let height, (120...230).contains(height) {
            let calculated = GoalCalculator.calculate(
                sex: sex,
                ageYears: age,
                weightKg: weight,
                heightCm: height,
                activityLevel: activityLevel,
                weightGoal: .maintain
            )
            caloriesText = String(calculated.caloriesTarget)
            proteinText = String(calculated.proteinTargetGrams)
            carbsText = String(calculated.carbsTargetGrams)
            fatText = String(calculated.fatTargetGrams)
            waterGlassesTarget = calculated.waterGlassesTarget
        }
        pendingMinorGoalSave = nil
    }
}
