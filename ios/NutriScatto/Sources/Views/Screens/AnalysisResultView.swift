import SwiftUI
import UIKit

struct AnalysisResultView: View {
    let result: FoodAnalysisResult
    let adjustment: MealPortionAdjustment
    let targetDateKey: String
    let loggedEntryId: Int64?
    let loggedSnapshot: LoggedMealSnapshot?
    let dailyGoal: DailyGoal
    let targetDayTotals: DailyTotals
    let onPresetMultiplierSelect: (Double) -> Void
    let onWeightChange: (Int) -> Void
    let onCaloriesChange: (Int) -> Void
    let onResetAdjustment: () -> Void
    let onAddToDiaryClick: () -> Void
    let onRemoveFromDiaryClick: () -> Void
    let onLeaveOutClick: () -> Void
    let onBackClick: () -> Void
    let onTakePhotoClick: () -> Void
    let onPickGalleryClick: () -> Void
    let onWriteMealClick: () -> Void

    private var targetDayLabel: String? {
        if targetDateKey.isEmpty || DateUtils.isToday(targetDateKey) { return nil }
        if DateUtils.isYesterday(targetDateKey) { return "Ieri" }
        return DateUtils.formatShortItalianDate(targetDateKey)
    }

    private var scaledNutrition: NutritionValues {
        adjustment.effectiveNutrition(for: result)
    }

    private var isLogged: Bool { loggedEntryId != nil }
    private var isLoggedAtCurrentValues: Bool {
        isLogged &&
        loggedSnapshot?.weightOrVolume == adjustment.weightOrVolume &&
        loggedSnapshot?.caloriesKcal == adjustment.caloriesKcal
    }

    private var baselineTotals: DailyTotals {
        guard isLogged, let loggedSnapshot else { return targetDayTotals }
        let prev = loggedSnapshot.nutrition
        return DailyTotals(
            caloriesKcal: max(0, targetDayTotals.caloriesKcal - prev.caloriesKcal),
            proteinGrams: max(0, targetDayTotals.proteinGrams - prev.proteinGrams),
            carbsGrams: max(0, targetDayTotals.carbsGrams - prev.carbsGrams),
            fatGrams: max(0, targetDayTotals.fatGrams - prev.fatGrams)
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
                    foodHeaderCard
                    MealAdjustmentCard(
                        result: result,
                        adjustment: adjustment,
                        onPresetMultiplierSelect: onPresetMultiplierSelect,
                        onWeightChange: onWeightChange,
                        onCaloriesChange: onCaloriesChange,
                        onReset: onResetAdjustment
                    )
                    GoalImpactBanner(
                        impact: goalImpact,
                        isLoggedAtCurrentPortion: isLoggedAtCurrentValues,
                        targetDayLabel: targetDayLabel,
                        onRemoveFromDiaryClick: onRemoveFromDiaryClick
                    )
                    caloriesSummaryCard
                    healthEvaluationCard
                    macrosCard
                    detailedNutritionCard
                    prosAndConsSection
                    adviceAndAlternativeCard
                    ingredientsAndAllergensCard
                    Text(
                        result.isTextAnalysis
                            ? "Stima nutrizionale indicativa generata dalla descrizione testuale; non sostituisce il parere di un nutrizionista o di un medico."
                            : "Stima nutrizionale indicativa generata da analisi visiva; non sostituisce il parere di un nutrizionista o di un medico."
                    )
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
        .toolbar {
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button("Fatto") {
                    UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
                }
            }
        }
    }

    private var topBar: some View {
        HStack {
            Button(action: onBackClick) {
                Image(systemName: "chevron.left")
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundColor(NutriTheme.onBackground)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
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

    @ViewBuilder
    private var foodHeaderCard: some View {
        if let photo = result.photo {
            photoFoodHeaderCard(photo: photo)
        } else {
            textFoodHeaderCard
        }
    }

    private func photoFoodHeaderCard(photo: UIImage) -> some View {
        ZStack(alignment: .bottomLeading) {
            Image(uiImage: photo)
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

            if let label = targetDayLabel {
                VStack {
                    HStack {
                        Spacer()
                        Text("Per \(label)")
                            .font(NutriTheme.body(12, weight: .semibold))
                            .foregroundColor(.white)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 5)
                            .background(Color.black.opacity(0.45))
                            .clipShape(Capsule())
                    }
                    Spacer()
                }
                .padding(14)
            }

            VStack(alignment: .leading, spacing: 4) {
                Text(result.foodName)
                    .font(NutriTheme.display(24, weight: .semibold))
                    .foregroundColor(.white)
                    .lineLimit(2)

                let servingLine = adjustment.formatServingLabel(for: result)
                let isCustomizedWithoutPreset = adjustment.isCustomized(for: result) &&
                    adjustment.activePresetMultiplier(for: result) == nil
                Text(isCustomizedWithoutPreset ? "Porzione: \(servingLine)" : "Porzione stimata: \(servingLine)")
                    .font(NutriTheme.body(13))
                    .foregroundColor(.white.opacity(0.9))
            }
            .padding(20)
        }
        .frame(minHeight: 220)
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
    }

    private var textFoodHeaderCard: some View {
        let servingLine = adjustment.formatServingLabel(for: result)
        let isCustomizedWithoutPreset = adjustment.isCustomized(for: result) &&
            adjustment.activePresetMultiplier(for: result) == nil

        return ZStack(alignment: .leading) {
            LinearGradient(
                colors: [NutriTheme.heroCanopyStart, NutriTheme.heroCanopyEnd],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )

            GeometryReader { geo in
                let center = CGPoint(x: geo.size.width * 0.88, y: geo.size.height * 0.24)
                let minDim = min(geo.size.width, geo.size.height)
                Circle()
                    .fill(NutriTheme.heroAccentPrimary.opacity(0.12))
                    .frame(width: minDim * 1.28, height: minDim * 1.28)
                    .position(center)
                Circle()
                    .fill(NutriTheme.heroAccentWarm.opacity(0.14))
                    .frame(width: minDim * 0.68, height: minDim * 0.68)
                    .position(center)
                Circle()
                    .stroke(NutriTheme.heroAccentPrimary.opacity(0.18), lineWidth: 1.2)
                    .frame(width: minDim * 0.96, height: minDim * 0.96)
                    .position(center)
            }

            VStack(alignment: .leading, spacing: 12) {
                HStack(alignment: .center) {
                    HStack(spacing: 8) {
                        HStack(spacing: 6) {
                            Image(systemName: "square.and.pencil")
                                .font(.system(size: 13, weight: .semibold))
                            Text("Da descrizione")
                                .font(NutriTheme.body(12, weight: .semibold))
                        }
                        .foregroundColor(.white)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(Color.white.opacity(0.18))
                        .clipShape(Capsule())

                        if let label = targetDayLabel {
                            Text("Per \(label)")
                                .font(NutriTheme.body(12, weight: .semibold))
                                .foregroundColor(.white)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(Color.white.opacity(0.18))
                                .clipShape(Capsule())
                        }
                    }

                    Spacer()

                    ZStack {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color.white.opacity(0.16))
                        Image(systemName: CategoryIconHelper.systemImageName(for: result.category))
                            .font(.system(size: 17, weight: .semibold))
                            .foregroundColor(.white)
                    }
                    .frame(width: 40, height: 40)
                }

                VStack(alignment: .leading, spacing: 4) {
                    Text(result.foodName)
                        .font(NutriTheme.display(24, weight: .semibold))
                        .foregroundColor(.white)
                        .lineLimit(2)

                    Text(isCustomizedWithoutPreset ? "Porzione: \(servingLine)" : "Porzione stimata: \(servingLine)")
                        .font(NutriTheme.body(13))
                        .foregroundColor(.white.opacity(0.9))
                }

                if let desc = result.inputDescription, !desc.isEmpty {
                    Text("“\(desc)”")
                        .font(NutriTheme.body(12))
                        .foregroundColor(.white.opacity(0.92))
                        .lineLimit(2)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.white.opacity(0.12))
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
            }
            .padding(20)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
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
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)
                    Text("kcal")
                        .font(NutriTheme.mono(15, weight: .medium))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                        .lineLimit(1)
                }
                .fixedSize(horizontal: true, vertical: false)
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
            if !isLoggedAtCurrentValues {
                HStack(spacing: 12) {
                    Button(action: isLogged ? onRemoveFromDiaryClick : onLeaveOutClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "xmark")
                            Text(isLogged ? "Rimuovi" : "Lascia fuori")
                                .lineLimit(1)
                                .minimumScaleFactor(0.8)
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.primary)
                        .padding(.horizontal, 8)
                        .frame(maxWidth: .infinity, minHeight: 52)
                        .overlay(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(NutriTheme.outline, lineWidth: 1)
                        )
                    }
                    .frame(maxWidth: 145)

                    Button(action: onAddToDiaryClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "plus")
                            Text(addButtonTitle)
                                .lineLimit(1)
                                .minimumScaleFactor(0.8)
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimary)
                        .padding(.horizontal, 10)
                        .frame(maxWidth: .infinity, minHeight: 52)
                        .background(NutriTheme.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
            } else {
                HStack(spacing: 8) {
                    Button(action: onTakePhotoClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "camera.fill")
                            Text("Scatta")
                                .lineLimit(1)
                                .minimumScaleFactor(0.8)
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimary)
                        .padding(.horizontal, 6)
                        .frame(maxWidth: .infinity, minHeight: 50)
                        .background(NutriTheme.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }

                    Button(action: onPickGalleryClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "photo.on.rectangle.angled")
                            Text("Galleria")
                                .lineLimit(1)
                                .minimumScaleFactor(0.8)
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimaryContainer)
                        .padding(.horizontal, 6)
                        .frame(maxWidth: .infinity, minHeight: 50)
                        .background(NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }

                    Button(action: onWriteMealClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "square.and.pencil")
                            Text("Scrivi")
                                .lineLimit(1)
                                .minimumScaleFactor(0.8)
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.primary)
                        .padding(.horizontal, 6)
                        .frame(maxWidth: .infinity, minHeight: 50)
                        .overlay(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(NutriTheme.outline, lineWidth: 1)
                        )
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
            }
        }
        .background(NutriTheme.surfaceContainerLowest)
    }

    private var addButtonTitle: String {
        if isLogged {
            return "Aggiorna (+\(scaledNutrition.caloriesKcal) kcal)"
        }
        if let label = targetDayLabel {
            return "Aggiungi a \(label) (+\(scaledNutrition.caloriesKcal) kcal)"
        }
        return "Aggiungi (+\(scaledNutrition.caloriesKcal) kcal)"
    }
}
