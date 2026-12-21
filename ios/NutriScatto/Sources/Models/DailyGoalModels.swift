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
