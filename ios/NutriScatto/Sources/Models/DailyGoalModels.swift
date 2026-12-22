import Foundation

enum BiologicalSex: String, CaseIterable, Codable, Sendable {
    case female = "FEMALE"
    case male = "MALE"

    var label: String {
        switch self {
        case .female: return "Donna"
        case .male: return "Uomo"
        }
    }
}

enum ActivityLevel: String, CaseIterable, Codable, Sendable {
    case sedentary = "SEDENTARY"
    case light = "LIGHT"
    case moderate = "MODERATE"
    case active = "ACTIVE"

    var factor: Double {
        switch self {
        case .sedentary: return 1.2
        case .light: return 1.375
        case .moderate: return 1.55
        case .active: return 1.725
        }
    }

    var label: String {
        switch self {
        case .sedentary: return "Sedentario"
        case .light: return "Leggero"
        case .moderate: return "Moderato"
        case .active: return "Attivo"
        }
    }
}

enum WeightGoal: String, CaseIterable, Codable, Sendable {
    case lose = "LOSE"
    case maintain = "MAINTAIN"
    case gain = "GAIN"

    var calorieDelta: Int {
        switch self {
        case .lose: return -400
        case .maintain: return 0
        case .gain: return 300
        }
    }

    var proteinPerKg: Double {
        switch self {
        case .lose: return 1.8
        case .maintain: return 1.5
        case .gain: return 1.8
        }
    }

    var fatShare: Double {
        switch self {
        case .lose: return 0.27
        case .maintain: return 0.28
        case .gain: return 0.26
        }
    }

    var label: String {
        switch self {
        case .lose: return "Perdere peso"
        case .maintain: return "Mantenere"
        case .gain: return "Aumentare massa"
        }
    }
}

enum NutriConstants {
    static let waterGlassMl = 250
    static let defaultWaterGlassesTarget = 8
    static let minWaterGlassesTarget = 1
    static let maxWaterGlassesTarget = 20
    static let maxDailyWaterGlasses = 30
    static let adultAgeYears = 18
}

enum HydrationReminderInterval: Int, CaseIterable, Codable, Sendable {
    case twoHours = 120
    case threeHours = 180
    case fourHours = 240
    case sixHours = 360

    var label: String {
        switch self {
        case .twoHours: return "2 ore"
        case .threeHours: return "3 ore"
        case .fourHours: return "4 ore"
        case .sixHours: return "6 ore"
        }
    }

    static func fromMinutes(_ minutes: Int) -> HydrationReminderInterval {
        HydrationReminderInterval(rawValue: minutes) ?? .threeHours
    }
}

struct DailyGoal: Codable, Equatable, Sendable {
    var caloriesTarget: Int = 2000
    var proteinTargetGrams: Int = 125
    var carbsTargetGrams: Int = 225
    var fatTargetGrams: Int = 67
    var waterGlassesTarget: Int = NutriConstants.defaultWaterGlassesTarget
    var hydrationReminderEnabled: Bool = false
    var hydrationReminderIntervalMinutes: Int = HydrationReminderInterval.threeHours.rawValue
    var isCustomized: Bool = false
    var sex: BiologicalSex = .female
    var ageYears: Int = 30
    var weightKg: Double = 68.0
    var heightCm: Int = 170
    var activityLevel: ActivityLevel = .light
    var weightGoal: WeightGoal = .maintain
}

struct CalculatedGoalTargets: Equatable, Sendable {
    let caloriesTarget: Int
    let proteinTargetGrams: Int
    let carbsTargetGrams: Int
    let fatTargetGrams: Int
    let waterGlassesTarget: Int
}

enum GoalCalculator {
    static func requiresMinorWeightLossWarning(ageYears: Int?, weightGoal: WeightGoal) -> Bool {
        guard weightGoal == .lose, let ageYears else { return false }
        return ageYears >= 1 && ageYears < NutriConstants.adultAgeYears
    }

    static func calculate(
        sex: BiologicalSex,
        ageYears: Int,
        weightKg: Double,
        heightCm: Int,
        activityLevel: ActivityLevel,
        weightGoal: WeightGoal
    ) -> CalculatedGoalTargets {
        let baseBmr = 10.0 * weightKg + 6.25 * Double(heightCm) - 5.0 * Double(ageYears)
        let bmr = (sex == .male) ? baseBmr + 5.0 : baseBmr - 161.0
        let tdee = bmr * activityLevel.factor
        let minSafeKcal = (sex == .male) ? 1400 : 1200
        let targetKcal = min(5500, max(minSafeKcal, Int((tdee + Double(weightGoal.calorieDelta)).rounded())))

        let maxProtein = Int((Double(targetKcal) * 0.38 / 4.0).rounded())
        let proteinGrams = min(maxProtein, max(50, Int((weightKg * weightGoal.proteinPerKg).rounded())))

        let maxFat = Int((Double(targetKcal) * 0.40 / 9.0).rounded())
        let fatGrams = min(maxFat, max(30, Int(((Double(targetKcal) * weightGoal.fatShare) / 9.0).rounded())))

        let remainingKcal = max(120, targetKcal - proteinGrams * 4 - fatGrams * 9)
        let carbsGrams = Int((Double(remainingKcal) / 4.0).rounded())

        let activityWaterBonusMl: Double
        switch activityLevel {
        case .sedentary: activityWaterBonusMl = 0.0
        case .light: activityWaterBonusMl = 200.0
        case .moderate: activityWaterBonusMl = 450.0
        case .active: activityWaterBonusMl = 700.0
        }
        let suggestedMl = weightKg * 33.0 + activityWaterBonusMl
        let waterGlasses = min(14, max(6, Int((suggestedMl / Double(NutriConstants.waterGlassMl)).rounded())))

        return CalculatedGoalTargets(
            caloriesTarget: targetKcal,
            proteinTargetGrams: proteinGrams,
            carbsTargetGrams: carbsGrams,
            fatTargetGrams: fatGrams,
            waterGlassesTarget: waterGlasses
        )
    }
}

struct DailyTotals: Equatable, Sendable {
    var caloriesKcal: Int = 0
    var proteinGrams: Double = 0.0
    var carbsGrams: Double = 0.0
    var fatGrams: Double = 0.0
}

struct FoodLogEntry: Identifiable, Codable, Equatable, Sendable {
    let id: Int64
    let dateKey: String
    let timestampMs: Int64
    let foodName: String
    let category: String
    let servingLabel: String
    let portionMultiplier: Double
    let caloriesKcal: Int
    let proteinGrams: Double
    let carbsGrams: Double
    let fatGrams: Double
    let healthScore: Int
    let nutriGrade: NutriGrade
    let thumbnailFileName: String?
    let servingWeightOrVolume: Int?
    let servingUnit: String?

    init(
        id: Int64,
        dateKey: String,
        timestampMs: Int64,
        foodName: String,
        category: String,
        servingLabel: String,
        portionMultiplier: Double,
        caloriesKcal: Int,
        proteinGrams: Double,
        carbsGrams: Double,
        fatGrams: Double,
        healthScore: Int,
        nutriGrade: NutriGrade,
        thumbnailFileName: String?,
        servingWeightOrVolume: Int? = nil,
        servingUnit: String? = nil
    ) {
        self.id = id
        self.dateKey = dateKey
        self.timestampMs = timestampMs
        self.foodName = foodName
        self.category = category
        self.servingLabel = servingLabel
        self.portionMultiplier = portionMultiplier
        self.caloriesKcal = caloriesKcal
        self.proteinGrams = proteinGrams
        self.carbsGrams = carbsGrams
        self.fatGrams = fatGrams
        self.healthScore = healthScore
        self.nutriGrade = nutriGrade
        self.thumbnailFileName = thumbnailFileName
        self.servingWeightOrVolume = servingWeightOrVolume
        self.servingUnit = servingUnit
    }
}

enum ServingWeightParser {
    private static let regex = try? NSRegularExpression(
        pattern: #"(\d+)\s*(g|gr|grammi|ml)\b"#,
        options: [.caseInsensitive]
    )

    static func parse(_ servingLabel: String) -> (Int, String)? {
        guard let regex else { return nil }
        let range = NSRange(servingLabel.startIndex..., in: servingLabel)
        guard let match = regex.firstMatch(in: servingLabel, range: range),
              let amountRange = Range(match.range(at: 1), in: servingLabel),
              let unitRange = Range(match.range(at: 2), in: servingLabel),
              let amount = Int(servingLabel[amountRange]),
              amount >= MealLimits.minWeight else {
            return nil
        }
        let rawUnit = servingLabel[unitRange].lowercased()
        return (amount, rawUnit == "ml" ? "ml" : "g")
    }
}

struct DiaryEntryEditDraft: Equatable, Sendable {
    let baseWeight: Int?
    let unit: String
    var weightOrVolume: Int?
    var caloriesKcal: Int
    let baseCalories: Int
    let baseProtein: Double
    let baseCarbs: Double
    let baseFat: Double
    var calorieDensityFactor: Double = 1.0

    private var scaleFactor: Double {
        let weightRatio: Double
        if let baseWeight, baseWeight > 0, let weightOrVolume {
            weightRatio = Double(weightOrVolume) / Double(baseWeight)
        } else {
            weightRatio = 1.0
        }
        let raw = weightRatio * calorieDensityFactor
        return (raw.isFinite && raw >= 0.0) ? raw : 1.0
    }

    var proteinGrams: Double {
        ((baseProtein * scaleFactor) * 10.0).rounded() / 10.0
    }

    var carbsGrams: Double {
        ((baseCarbs * scaleFactor) * 10.0).rounded() / 10.0
    }

    var fatGrams: Double {
        ((baseFat * scaleFactor) * 10.0).rounded() / 10.0
    }

    func withWeight(_ newWeight: Int) -> DiaryEntryEditDraft {
        let clampedWeight = min(MealLimits.maxWeight, max(MealLimits.minWeight, newWeight))
        var updated = self
        updated.weightOrVolume = clampedWeight
        guard let baseWeight, baseWeight > 0 else {
            return updated
        }
        let weightRatio = Double(clampedWeight) / Double(baseWeight)
        if baseCalories > 0 {
            updated.caloriesKcal = min(
                MealLimits.maxCalories,
                max(MealLimits.minCalories, Int((Double(baseCalories) * weightRatio * calorieDensityFactor).rounded()))
            )
        } else {
            let prevWeight = max(MealLimits.minWeight, weightOrVolume ?? baseWeight)
            updated.caloriesKcal = min(
                MealLimits.maxCalories,
                max(MealLimits.minCalories, Int((Double(caloriesKcal) * (Double(clampedWeight) / Double(prevWeight))).rounded()))
            )
        }
        return updated
    }

    func withCalories(_ newCalories: Int) -> DiaryEntryEditDraft {
        let clampedCalories = min(MealLimits.maxCalories, max(MealLimits.minCalories, newCalories))
        let weightRatio: Double
        if let baseWeight, baseWeight > 0, let weightOrVolume {
            weightRatio = Double(weightOrVolume) / Double(baseWeight)
        } else {
            weightRatio = 1.0
        }
        let weightScaledBaseCalories = Double(baseCalories) * weightRatio
        let nextDensity = weightScaledBaseCalories > 0.0
            ? Double(clampedCalories) / weightScaledBaseCalories
            : 1.0
        var updated = self
        updated.caloriesKcal = clampedCalories
        updated.calorieDensityFactor = nextDensity
        return updated
    }

    func resolvedServingLabel(originalLabel: String) -> String {
        guard let currentWeight = weightOrVolume else { return originalLabel }
        if baseWeight == nil || currentWeight != baseWeight {
            return "\(currentWeight) \(unit)"
        }
        return originalLabel
    }

    func resolvedPortionMultiplier(originalMultiplier: Double) -> Double {
        guard let baseWeight, baseWeight > 0, let weightOrVolume else {
            return originalMultiplier
        }
        return originalMultiplier * (Double(weightOrVolume) / Double(baseWeight))
    }

    static func from(entry: FoodLogEntry) -> DiaryEntryEditDraft {
        let parsed = ServingWeightParser.parse(entry.servingLabel)
        let initialWeight: Int?
        if let stored = entry.servingWeightOrVolume, stored >= MealLimits.minWeight {
            initialWeight = stored
        } else {
            initialWeight = parsed?.0
        }
        let unit: String
        if let storedUnit = entry.servingUnit, !storedUnit.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            unit = storedUnit
        } else {
            unit = parsed?.1 ?? "g"
        }
        let initialCalories = min(MealLimits.maxCalories, max(MealLimits.minCalories, entry.caloriesKcal))
        return DiaryEntryEditDraft(
            baseWeight: initialWeight,
            unit: unit,
            weightOrVolume: initialWeight,
            caloriesKcal: initialCalories,
            baseCalories: initialCalories,
            baseProtein: entry.proteinGrams,
            baseCarbs: entry.carbsGrams,
            baseFat: entry.fatGrams,
            calorieDensityFactor: 1.0
        )
    }
}

enum GoalAlertLevel: String, Equatable, Sendable {
    case safe
    case approaching
    case willExceed
    case alreadyReached
}

struct GoalImpactAssessment: Equatable, Sendable {
    let alertLevel: GoalAlertLevel
    let currentCalories: Int
    let addedCalories: Int
    let projectedCalories: Int
    let targetCalories: Int
    let exceededMacroNames: [String]

    var overByCalories: Int {
        max(0, projectedCalories - targetCalories)
    }

    var remainingAfterCalories: Int {
        max(0, targetCalories - projectedCalories)
    }
}

enum GoalImpactEvaluator {
    private static let approachingThreshold = 0.85

    static func evaluate(
        todayTotals: DailyTotals,
        addedNutrition: NutritionValues,
        goal: DailyGoal
    ) -> GoalImpactAssessment {
        let targetKcal = max(1, goal.caloriesTarget)
        let currentKcal = max(0, todayTotals.caloriesKcal)
        let addedKcal = max(0, addedNutrition.caloriesKcal)
        let projectedKcal = currentKcal + addedKcal

        let projectedProtein = todayTotals.proteinGrams + addedNutrition.proteinGrams
        let projectedCarbs = todayTotals.carbsGrams + addedNutrition.carbsGrams
        let projectedFat = todayTotals.fatGrams + addedNutrition.fatGrams

        var exceededMacros: [String] = []
        if goal.proteinTargetGrams > 0 && projectedProtein > Double(goal.proteinTargetGrams) {
            exceededMacros.append("Proteine")
        }
        if goal.carbsTargetGrams > 0 && projectedCarbs > Double(goal.carbsTargetGrams) {
            exceededMacros.append("Carboidrati")
        }
        if goal.fatTargetGrams > 0 && projectedFat > Double(goal.fatTargetGrams) {
            exceededMacros.append("Grassi")
        }

        let alertLevel: GoalAlertLevel
        if currentKcal >= targetKcal {
            alertLevel = .alreadyReached
        } else if projectedKcal > targetKcal || !exceededMacros.isEmpty {
            alertLevel = .willExceed
        } else if Double(projectedKcal) / Double(targetKcal) >= approachingThreshold {
            alertLevel = .approaching
        } else {
            alertLevel = .safe
        }

        return GoalImpactAssessment(
            alertLevel: alertLevel,
            currentCalories: currentKcal,
            addedCalories: addedKcal,
            projectedCalories: projectedKcal,
            targetCalories: targetKcal,
            exceededMacroNames: exceededMacros
        )
    }
}
