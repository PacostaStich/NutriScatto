import SwiftUI

struct AnalysisResultView: View {
    private static let portionMultipliers: [Double] = [0.5, 1.0, 1.5, 2.0]

    let result: FoodAnalysisResult
    let portionMultiplier: Double
    let loggedEntryId: Int64?
    let loggedMultiplier: Double?
    let dailyGoal: DailyGoal
    let todayTotals: DailyTotals
    let onPortionMultiplierChange: (Double) -> Void
    let onAddToDiaryClick: () -> Void
    let onRemoveFromDiaryClick: () -> Void
    let onLeaveOutClick: () -> Void
    let onBackClick: () -> Void
    let onTakePhotoClick: () -> Void
    let onPickGalleryClick: () -> Void

    private var scaledNutrition: NutritionValues {
        result.nutrition.scaled(by: portionMultiplier)
    }

    private var scaledWeight: Int {
        max(1, Int((Double(result.servingWeightOrVolume) * portionMultiplier).rounded()))
    }

    private var isLogged: Bool { loggedEntryId != nil }
    private var isLoggedAtCurrentPortion: Bool { isLogged && loggedMultiplier == portionMultiplier }

    private var baselineTotals: DailyTotals {
        guard isLogged, let loggedMultiplier else { return todayTotals }
        let prev = result.nutrition.scaled(by: loggedMultiplier)
        return DailyTotals(
            caloriesKcal: max(0, todayTotals.caloriesKcal - prev.caloriesKcal),
            proteinGrams: max(0, todayTotals.proteinGrams - prev.proteinGrams),
            carbsGrams: max(0, todayTotals.carbsGrams - prev.carbsGrams),
            fatGrams: max(0, todayTotals.fatGrams - prev.fatGrams)
        )
    }

    private var goalImpact: GoalImpactAssessment {
        GoalImpactEvaluator.evaluate(
            todayTotals: baselineTotals,
            addedNutrition: scaledNutrition,
            goal: dailyGoal
        )
    }

    var body: some View {
        VStack(spacing: 0) {
            topBar

            ScrollView {
                VStack(spacing: 16) {
                    photoFoodHeaderCard
                    portionMultiplierCard
                    GoalImpactBanner(
                        impact: goalImpact,
                        isLoggedAtCurrentPortion: isLoggedAtCurrentPortion,
                        onRemoveFromDiaryClick: onRemoveFromDiaryClick
                    )
                    caloriesSummaryCard
                    healthEvaluationCard
                    macrosCard
                    detailedNutritionCard
                    prosAndConsSection
                    adviceAndAlternativeCard
                    ingredientsAndAllergensCard
                    Text("Stima nutrizionale indicativa generata da analisi visiva; non sostituisce il parere di un nutrizionista o di un medico.")
                        .font(NutriTheme.body(12))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.horizontal, 4)
                        .padding(.vertical, 6)
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 10)
                .frame(maxWidth: 680)
                .frame(maxWidth: .infinity)
            }

            bottomActionBar
        }
        .background(NutriTheme.background.ignoresSafeArea())
    }

    private var topBar: some View {
        HStack {
            Button(action: onBackClick) {
                Image(systemName: "chevron.left")
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundColor(NutriTheme.onBackground)
                    .frame(width: 40, height: 40)
            }
            .accessibilityLabel("Indietro")

            Text(result.category)
                .font(NutriTheme.body(16, weight: .semibold))
                .foregroundColor(NutriTheme.onBackground)
                .lineLimit(1)

            Spacer()

            Text("Affidabilità stima: \(result.confidenceLevel)")
                .font(NutriTheme.body(11, weight: .medium))
                .foregroundColor(NutriTheme.onSurfaceVariant)
                .padding(.horizontal, 10)
                .padding(.vertical, 5)
                .background(NutriTheme.surfaceContainerHigh)
                .clipShape(Capsule())
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .background(NutriTheme.background)
    }

    private var photoFoodHeaderCard: some View {
        ZStack(alignment: .bottomLeading) {
            Image(uiImage: result.photo)
                .resizable()
                .scaledToFill()
                .frame(maxWidth: .infinity)
                .frame(height: 220)
                .clipped()

            LinearGradient(
                colors: [.clear, Color.black.opacity(0.72)],
                startPoint: .top,
                endPoint: .bottom
            )

            VStack(alignment: .leading, spacing: 4) {
                Text(result.foodName)
                    .font(NutriTheme.display(24, weight: .semibold))
                    .foregroundColor(.white)
                    .lineLimit(2)

                let servingLine = portionMultiplier == 1.0
                    ? result.servingDescription
                    : "~\(scaledWeight) \(result.servingUnit) (\(NutriFormat.multiplier(portionMultiplier)))"
                Text("Porzione stimata: \(servingLine)")
                    .font(NutriTheme.body(13))
                    .foregroundColor(.white.opacity(0.9))
            }
            .padding(20)
        }
        .frame(height: 220)
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
    }

    private var portionMultiplierCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Moltiplicatore porzione")
                .font(NutriTheme.body(12, weight: .medium))
                .foregroundColor(NutriTheme.onSurfaceVariant)

            HStack(spacing: 8) {
                ForEach(Self.portionMultipliers, id: \.self) { mult in
                    let selected = mult == portionMultiplier
                    Button {
                        onPortionMultiplierChange(mult)
                    } label: {
                        Text(NutriFormat.multiplier(mult))
                            .font(NutriTheme.mono(14, weight: .bold))
                            .foregroundColor(selected ? NutriTheme.onPrimary : NutriTheme.onSurface)
                            .frame(maxWidth: .infinity)
                            .frame(height: 40)
                            .background(selected ? NutriTheme.primary : NutriTheme.surfaceContainerLowest)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .background(NutriTheme.surfaceContainerLow)
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
    }

    private var caloriesSummaryCard: some View {
        VStack(spacing: 12) {
            HStack {
                HStack(spacing: 10) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(NutriTheme.secondaryContainer)
                        Image(systemName: "flame.fill")
                            .font(.system(size: 19))
                            .foregroundColor(NutriTheme.secondary)
                    }
                    .frame(width: 42, height: 42)

                    VStack(alignment: .leading, spacing: 2) {
                        Text("Energia stimata")
                            .font(NutriTheme.body(14, weight: .semibold))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                        Text("\(scaledNutrition.dailyCaloriePercent)% fabbisogno giornaliero")
                            .font(NutriTheme.body(12))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                    }
                }
                Spacer()
                HStack(alignment: .lastTextBaseline, spacing: 4) {
                    Text("\(scaledNutrition.caloriesKcal)")
                        .font(NutriTheme.mono(34, weight: .bold))
                        .foregroundColor(NutriTheme.secondary)
                    Text("kcal")
                        .font(NutriTheme.mono(15, weight: .medium))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
            }

            GeometryReader { geo in
                let ratio = min(1.0, max(0.0, Double(scaledNutrition.dailyCaloriePercent) / 100.0))
                ZStack(alignment: .leading) {
                    Capsule().fill(NutriTheme.surfaceContainerHighest)
                    Capsule()
                        .fill(NutriTheme.secondary)
                        .frame(width: geo.size.width * ratio)
                }
            }
            .frame(height: 8)
        }
        .padding(20)
        .nutriCard(cornerRadius: 24)
    }

    private var healthEvaluationCard: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack(spacing: 16) {
                HealthScoreGauge(score: result.healthScore, grade: result.nutriGrade)

                VStack(alignment: .leading, spacing: 6) {
                    Text("Indice di Salubrità")
                        .font(NutriTheme.body(12, weight: .medium))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                    Text(result.healthVerdict)
                        .font(NutriTheme.display(20, weight: .semibold))
                        .foregroundColor(NutriTheme.gradeColor(result.nutriGrade))
                    if !result.healthSummary.isEmpty {
                        Text(result.healthSummary)
                            .font(NutriTheme.body(13))
                            .foregroundColor(NutriTheme.onSurface)
                    }
                }
            }

            VStack(alignment: .leading, spacing: 8) {
                Text("Valutazione complessiva")
                    .font(NutriTheme.body(12, weight: .medium))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
                NutriGradeStrip(activeGrade: result.nutriGrade)
            }
        }
        .padding(20)
        .nutriCard(cornerRadius: 24)
    }

    private var macrosCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("Macronutrienti")
                .font(NutriTheme.display(20, weight: .semibold))
                .foregroundColor(NutriTheme.onSurface)
            MacroDistributionBar(
                proteinGrams: scaledNutrition.proteinGrams,
                carbsGrams: scaledNutrition.carbsGrams,
                fatGrams: scaledNutrition.fatGrams
            )
        }
        .padding(20)
        .nutriCard(cornerRadius: 24)
    }

    private var detailedNutritionCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Valori nutrizionali dettagliati")
                .font(NutriTheme.display(20, weight: .semibold))
                .foregroundColor(NutriTheme.onSurface)

            factRow("Zuccheri", NutriFormat.grams(scaledNutrition.sugarsGrams))
            Divider().overlay(NutriTheme.outlineVariant.opacity(0.45))
            factRow("Grassi saturi", NutriFormat.grams(scaledNutrition.saturatedFatGrams))
            Divider().overlay(NutriTheme.outlineVariant.opacity(0.45))
            factRow("Fibre", NutriFormat.grams(scaledNutrition.fiberGrams))
            Divider().overlay(NutriTheme.outlineVariant.opacity(0.45))
            factRow("Sodio", "\(scaledNutrition.sodiumMg) mg")
            Divider().overlay(NutriTheme.outlineVariant.opacity(0.45))
            factRow("Colesterolo", "\(scaledNutrition.cholesterolMg) mg")

            if !result.keyMicronutrients.isEmpty {
                Text("Vitamine e minerali chiave")
                    .font(NutriTheme.body(14, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                    .padding(.top, 4)

                FlowLayout(spacing: 8, lineSpacing: 8) {
                    ForEach(result.keyMicronutrients, id: \.self) { micro in
                        Text(micro)
                            .font(NutriTheme.body(12, weight: .medium))
                            .foregroundColor(NutriTheme.onTertiaryContainer)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 6)
                            .background(NutriTheme.tertiaryContainer)
                            .clipShape(Capsule())
                    }
                }
            }
        }
        .padding(20)
        .nutriCard(cornerRadius: 24)
    }

    private func factRow(_ label: String, _ value: String) -> some View {
        HStack {
            Text(label)
                .font(NutriTheme.body(14))
                .foregroundColor(NutriTheme.onSurfaceVariant)
            Spacer()
            Text(value)
                .font(NutriTheme.mono(14, weight: .semibold))
                .foregroundColor(NutriTheme.onSurface)
        }
    }

    private var prosAndConsSection: some View {
        VStack(spacing: 12) {
            if !result.pros.isEmpty {
                VStack(alignment: .leading, spacing: 8) {
                    HStack(spacing: 8) {
                        Image(systemName: "checkmark.circle.fill")
                            .foregroundColor(NutriTheme.gradeA)
                        Text("Punti di forza")
                            .font(NutriTheme.body(16, weight: .semibold))
                            .foregroundColor(NutriTheme.onPositiveSurface)
                    }
                    ForEach(result.pros, id: \.self) { item in
                        Text("• \(item)")
                            .font(NutriTheme.body(14))
                            .foregroundColor(NutriTheme.onPositiveSurface)
                    }
                }
                .padding(18)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(NutriTheme.positiveSurface)
                .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
            }

            if !result.cons.isEmpty {
                VStack(alignment: .leading, spacing: 8) {
                    HStack(spacing: 8) {
                        Image(systemName: "exclamationmark.triangle.fill")
                            .foregroundColor(NutriTheme.gradeD)
                        Text("Aspetti da considerare")
                            .font(NutriTheme.body(16, weight: .semibold))
                            .foregroundColor(NutriTheme.onCautionSurface)
                    }
                    ForEach(result.cons, id: \.self) { item in
                        Text("• \(item)")
                            .font(NutriTheme.body(14))
                            .foregroundColor(NutriTheme.onCautionSurface)
                    }
                }
                .padding(18)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(NutriTheme.cautionSurface)
                .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
            }
        }
    }

    @ViewBuilder
    private var adviceAndAlternativeCard: some View {
        if !result.nutritionAdvice.isEmpty || !result.healthierAlternative.isEmpty {
            VStack(alignment: .leading, spacing: 14) {
                if !result.nutritionAdvice.isEmpty {
                    HStack(alignment: .top, spacing: 12) {
                        Image(systemName: "lightbulb.fill")
                            .foregroundColor(NutriTheme.primary)
                            .padding(.top, 2)
                        VStack(alignment: .leading, spacing: 3) {
                            Text("Consiglio nutrizionale")
                                .font(NutriTheme.body(14, weight: .semibold))
                                .foregroundColor(NutriTheme.onSurface)
                            Text(result.nutritionAdvice)
                                .font(NutriTheme.body(14))
                                .foregroundColor(NutriTheme.onSurfaceVariant)
                        }
                    }
                }

                if !result.nutritionAdvice.isEmpty && !result.healthierAlternative.isEmpty {
                    Divider().overlay(NutriTheme.outlineVariant.opacity(0.5))
                }

                if !result.healthierAlternative.isEmpty {
                    HStack(alignment: .top, spacing: 12) {
                        Image(systemName: "arrow.left.arrow.right")
                            .foregroundColor(NutriTheme.secondary)
                            .padding(.top, 2)
                        VStack(alignment: .leading, spacing: 3) {
                            Text("Alternativa più salutare")
                                .font(NutriTheme.body(14, weight: .semibold))
                                .foregroundColor(NutriTheme.onSurface)
                            Text(result.healthierAlternative)
                                .font(NutriTheme.body(14))
                                .foregroundColor(NutriTheme.onSurfaceVariant)
                        }
                    }
                }
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(NutriTheme.surfaceContainerLow)
            .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        }
    }

    @ViewBuilder
    private var ingredientsAndAllergensCard: some View {
        if !result.ingredients.isEmpty || !result.allergens.isEmpty {
            VStack(alignment: .leading, spacing: 12) {
                if !result.ingredients.isEmpty {
                    HStack(spacing: 8) {
                        Image(systemName: "fork.knife")
                            .foregroundColor(NutriTheme.primary)
                        Text("Ingredienti stimati")
                            .font(NutriTheme.body(16, weight: .semibold))
                            .foregroundColor(NutriTheme.onSurface)
                    }
                    FlowLayout(spacing: 8, lineSpacing: 8) {
                        ForEach(result.ingredients, id: \.self) { item in
                            Text(item)
                                .font(NutriTheme.body(13))
                                .foregroundColor(NutriTheme.onSurface)
                                .padding(.horizontal, 12)
                                .padding(.vertical, 6)
                                .background(NutriTheme.surfaceContainer)
                                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                        }
                    }
                }

                if !result.allergens.isEmpty {
                    Text("Possibili allergeni")
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.error)
                    FlowLayout(spacing: 8, lineSpacing: 8) {
                        ForEach(result.allergens, id: \.self) { allergen in
                            Text(allergen)
                                .font(NutriTheme.body(12, weight: .medium))
                                .foregroundColor(NutriTheme.onErrorContainer)
                                .padding(.horizontal, 12)
                                .padding(.vertical, 6)
                                .background(NutriTheme.errorContainer)
                                .clipShape(Capsule())
                        }
                    }
                }
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
            .nutriCard(cornerRadius: 24)
        }
    }

    private var bottomActionBar: some View {
        VStack(spacing: 0) {
            Divider().overlay(NutriTheme.outlineVariant.opacity(0.4))
            if !isLoggedAtCurrentPortion {
                HStack(spacing: 12) {
                    Button(action: isLogged ? onRemoveFromDiaryClick : onLeaveOutClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "xmark")
                            Text(isLogged ? "Rimuovi" : "Lascia fuori")
                                .lineLimit(1)
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.primary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .overlay(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(NutriTheme.outline, lineWidth: 1)
                        )
                    }
                    .frame(maxWidth: 145)

                    Button(action: onAddToDiaryClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "plus")
                            Text(isLogged ? "Aggiorna (+\(scaledNutrition.caloriesKcal) kcal)" : "Aggiungi (+\(scaledNutrition.caloriesKcal) kcal)")
                                .lineLimit(1)
                                .minimumScaleFactor(0.8)
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .background(NutriTheme.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
            } else {
                HStack(spacing: 12) {
                    Button(action: onTakePhotoClick) {
                        HStack(spacing: 8) {
                            Image(systemName: "camera.fill")
                            Text("Scatta foto")
                        }
                        .font(NutriTheme.body(15, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .background(NutriTheme.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }

                    Button(action: onPickGalleryClick) {
                        HStack(spacing: 8) {
                            Image(systemName: "photo.on.rectangle.angled")
                            Text("Scegli foto")
                        }
                        .font(NutriTheme.body(15, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimaryContainer)
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .background(NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
            }
        }
        .background(NutriTheme.surfaceContainerLowest)
    }
}
