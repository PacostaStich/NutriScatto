import Foundation
import UIKit

enum NutriGrade: String, CaseIterable, Codable, Sendable {
    case a = "A"
    case b = "B"
    case c = "C"
    case d = "D"
    case e = "E"

    var letter: String { rawValue }

    static func fromString(_ raw: String) -> NutriGrade {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
        return NutriGrade(rawValue: trimmed) ?? .c
    }
}

struct NutritionValues: Equatable, Sendable {
    let caloriesKcal: Int
    let proteinGrams: Double
    let carbsGrams: Double
    let fatGrams: Double
    let sugarsGrams: Double
    let saturatedFatGrams: Double
    let fiberGrams: Double
    let sodiumMg: Int
    let cholesterolMg: Int

    func scaled(by multiplier: Double) -> NutritionValues {
        NutritionValues(
            caloriesKcal: Int((Double(caloriesKcal) * multiplier).rounded()),
            proteinGrams: ((proteinGrams * multiplier) * 10.0).rounded() / 10.0,
            carbsGrams: ((carbsGrams * multiplier) * 10.0).rounded() / 10.0,
            fatGrams: ((fatGrams * multiplier) * 10.0).rounded() / 10.0,
            sugarsGrams: ((sugarsGrams * multiplier) * 10.0).rounded() / 10.0,
            saturatedFatGrams: ((saturatedFatGrams * multiplier) * 10.0).rounded() / 10.0,
            fiberGrams: ((fiberGrams * multiplier) * 10.0).rounded() / 10.0,
            sodiumMg: Int((Double(sodiumMg) * multiplier).rounded()),
            cholesterolMg: Int((Double(cholesterolMg) * multiplier).rounded())
        )
    }

    var dailyCaloriePercent: Int {
        max(0, Int(((Double(caloriesKcal) / 2000.0) * 100.0).rounded()))
    }
}

enum TextMealPortionSize: String, CaseIterable, Equatable, Sendable, Identifiable {
    case small = "Piccola"
    case medium = "Media"
    case large = "Grande"

    var id: String { rawValue }
    var label: String { rawValue }

    var promptDescriptor: String {
        switch self {
        case .small: return "porzione piccola"
        case .medium: return "porzione media / standard"
        case .large: return "porzione grande / abbondante"
        }
    }
}

enum TextMealQuantityUnit: String, CaseIterable, Equatable, Sendable, Identifiable {
    case grams = "g"
    case milliliters = "ml"
    case servings = "porzioni"

    var id: String { rawValue }
    var shortLabel: String { rawValue }

    var promptUnit: String {
        switch self {
        case .grams: return "g"
        case .milliliters: return "ml"
        case .servings: return "porzioni/pezzi"
        }
    }
}

struct TextMealInput: Equatable, Sendable {
    var description: String
    var portionSize: TextMealPortionSize? = nil
    var exactAmount: Int? = nil
    var unit: TextMealQuantityUnit = .grams

    var trimmedDescription: String {
        description.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    var isValid: Bool {
        !trimmedDescription.isEmpty
    }

    var normalizedAmount: Int? {
        guard let amount = exactAmount, amount >= MealLimits.minWeight else { return nil }
        return min(amount, MealLimits.maxWeight)
    }

    func formatQuantityLabel() -> String? {
        if let amount = normalizedAmount {
            switch unit {
            case .grams: return "\(amount) g"
            case .milliliters: return "\(amount) ml"
            case .servings: return amount == 1 ? "1 porzione" : "\(amount) porzioni"
            }
        }
        if let portionSize {
            return "Porzione \(portionSize.label.lowercased())"
        }
        return nil
    }

    func formatSummaryLabel() -> String {
        if let quantity = formatQuantityLabel() {
            return "\(trimmedDescription) · \(quantity)"
        }
        return trimmedDescription
    }

    func buildPromptText() -> String {
        var lines: [String] = [
            "Analizza questo alimento, pasto o bevanda descritto dall'utente e stima porzione, calorie, valori nutrizionali e indice di salubrità.",
            "Descrizione dell'utente: \"\(trimmedDescription)\""
        ]
        if let amount = normalizedAmount {
            switch unit {
            case .grams, .milliliters:
                lines.append(
                    "Quantità esatta indicata dall'utente: \(amount) \(unit.promptUnit). Usa ESATTAMENTE servingWeightOrVolume = \(amount) e servingUnit = \"\(unit.promptUnit)\" e calcola calorie e tutti i nutrienti per questa esatta quantità."
                )
            case .servings:
                let label = amount == 1 ? "1 porzione/pezzo" : "\(amount) porzioni/pezzi"
                lines.append(
                    "Quantità indicata dall'utente: \(label). Stima il peso totale realistico in g o volume in ml corrispondente e calcola calorie e nutrienti per questa quantità."
                )
            }
        } else if let portionSize {
            lines.append(
                "Dimensione della porzione indicata dall'utente: \(portionSize.promptDescriptor). Stima un peso in g o volume in ml realistico coerente con questa taglia."
            )
        } else {
            lines.append(
                "Se la descrizione include già pesi, volumi o quantità specifiche (es. '120g', '2 fette', '330ml'), rispettali fedelmente; altrimenti stima una porzione media standard realistica."
            )
        }
        return lines.joined(separator: "\n")
    }
}

struct FoodAnalysisResult: Identifiable, Equatable {
    let id: String
    let timestampMs: Int64
    let photo: UIImage?
    let inputDescription: String?
    let foodName: String
    let category: String
    let servingDescription: String
    let servingWeightOrVolume: Int
    let servingUnit: String
    let nutrition: NutritionValues
    let healthScore: Int
    let nutriGrade: NutriGrade
    let healthVerdict: String
    let healthSummary: String
    let pros: [String]
    let cons: [String]
    let keyMicronutrients: [String]
    let ingredients: [String]
    let allergens: [String]
    let nutritionAdvice: String
    let healthierAlternative: String
    let confidenceLevel: String

    var isTextAnalysis: Bool { photo == nil }

    static func == (lhs: FoodAnalysisResult, rhs: FoodAnalysisResult) -> Bool {
        lhs.id == rhs.id &&
        lhs.timestampMs == rhs.timestampMs &&
        lhs.foodName == rhs.foodName &&
        lhs.nutrition == rhs.nutrition
    }
}

enum FoodAnalysisOutcome {
    case validFood(FoodAnalysisResult)
    case notFoodOrDrink(String)
}

enum MealLimits {
    static let minWeight = 1
    static let maxWeight = 5000
    static let minCalories = 0
    static let maxCalories = 10000
    static let weightStep = 10
    static let caloriesStep = 25
    static let defaultMultipliers: [Double] = [0.5, 1.0, 1.5, 2.0]
}

struct MealPortionAdjustment: Equatable, Sendable {
    var weightOrVolume: Int
    var caloriesKcal: Int
    var calorieDensityFactor: Double = 1.0

    static func from(result: FoodAnalysisResult) -> MealPortionAdjustment {
        MealPortionAdjustment(
            weightOrVolume: min(MealLimits.maxWeight, max(MealLimits.minWeight, result.servingWeightOrVolume)),
            caloriesKcal: min(MealLimits.maxCalories, max(MealLimits.minCalories, result.nutrition.caloriesKcal)),
            calorieDensityFactor: 1.0
        )
    }

    func withPresetMultiplier(_ multiplier: Double, for result: FoodAnalysisResult) -> MealPortionAdjustment {
        let baseWeight = max(MealLimits.minWeight, result.servingWeightOrVolume)
        let baseCalories = max(MealLimits.minCalories, result.nutrition.caloriesKcal)
        let nextWeight = min(MealLimits.maxWeight, max(MealLimits.minWeight, Int((Double(baseWeight) * multiplier).rounded())))
        let nextCalories = min(MealLimits.maxCalories, max(MealLimits.minCalories, Int((Double(baseCalories) * multiplier).rounded())))
        return MealPortionAdjustment(
            weightOrVolume: nextWeight,
            caloriesKcal: nextCalories,
            calorieDensityFactor: 1.0
        )
    }

    func withWeight(_ newWeight: Int, for result: FoodAnalysisResult) -> MealPortionAdjustment {
        let baseWeight = max(MealLimits.minWeight, result.servingWeightOrVolume)
        let baseCalories = max(MealLimits.minCalories, result.nutrition.caloriesKcal)
        let clampedWeight = min(MealLimits.maxWeight, max(MealLimits.minWeight, newWeight))
        let weightRatio = Double(clampedWeight) / Double(baseWeight)
        let nextCalories: Int
        if baseCalories > 0 {
            nextCalories = min(
                MealLimits.maxCalories,
                max(MealLimits.minCalories, Int((Double(baseCalories) * weightRatio * calorieDensityFactor).rounded()))
            )
        } else {
            let prevWeight = max(MealLimits.minWeight, weightOrVolume)
            nextCalories = min(
                MealLimits.maxCalories,
                max(MealLimits.minCalories, Int((Double(caloriesKcal) * (Double(clampedWeight) / Double(prevWeight))).rounded()))
            )
        }
        var updated = self
        updated.weightOrVolume = clampedWeight
        updated.caloriesKcal = nextCalories
        return updated
    }

    func withCalories(_ newCalories: Int, for result: FoodAnalysisResult) -> MealPortionAdjustment {
        let baseWeight = max(MealLimits.minWeight, result.servingWeightOrVolume)
        let baseCalories = max(MealLimits.minCalories, result.nutrition.caloriesKcal)
        let clampedCalories = min(MealLimits.maxCalories, max(MealLimits.minCalories, newCalories))
        let weightScaledBaseCalories = Double(baseCalories) * (Double(weightOrVolume) / Double(baseWeight))
        let nextDensity = weightScaledBaseCalories > 0.0
            ? Double(clampedCalories) / weightScaledBaseCalories
            : 1.0
        var updated = self
        updated.caloriesKcal = clampedCalories
        updated.calorieDensityFactor = nextDensity
        return updated
    }

    func effectivePortionMultiplier(for result: FoodAnalysisResult) -> Double {
        let baseWeight = max(MealLimits.minWeight, result.servingWeightOrVolume)
        return Double(weightOrVolume) / Double(baseWeight)
    }

    func effectiveNutrition(for result: FoodAnalysisResult) -> NutritionValues {
        let rawFactor = effectivePortionMultiplier(for: result) * calorieDensityFactor
        let safeFactor = (rawFactor.isFinite && rawFactor >= 0.0) ? rawFactor : 1.0
        let scaled = result.nutrition.scaled(by: safeFactor)
        return NutritionValues(
            caloriesKcal: caloriesKcal,
            proteinGrams: scaled.proteinGrams,
            carbsGrams: scaled.carbsGrams,
            fatGrams: scaled.fatGrams,
            sugarsGrams: scaled.sugarsGrams,
            saturatedFatGrams: scaled.saturatedFatGrams,
            fiberGrams: scaled.fiberGrams,
            sodiumMg: scaled.sodiumMg,
            cholesterolMg: scaled.cholesterolMg
        )
    }

    func activePresetMultiplier(
        for result: FoodAnalysisResult,
        presets: [Double] = MealLimits.defaultMultipliers
    ) -> Double? {
        guard abs(calorieDensityFactor - 1.0) < 0.001 else { return nil }
        let baseWeight = max(MealLimits.minWeight, result.servingWeightOrVolume)
        let baseCalories = max(MealLimits.minCalories, result.nutrition.caloriesKcal)
        return presets.first { preset in
            let expectedWeight = min(MealLimits.maxWeight, max(MealLimits.minWeight, Int((Double(baseWeight) * preset).rounded())))
            let expectedCalories = min(MealLimits.maxCalories, max(MealLimits.minCalories, Int((Double(baseCalories) * preset).rounded())))
            return weightOrVolume == expectedWeight && caloriesKcal == expectedCalories
        }
    }

    func isCustomized(for result: FoodAnalysisResult) -> Bool {
        let baseWeight = max(MealLimits.minWeight, result.servingWeightOrVolume)
        let baseCalories = max(MealLimits.minCalories, result.nutrition.caloriesKcal)
        return weightOrVolume != baseWeight || caloriesKcal != baseCalories
    }

    func formatServingLabel(for result: FoodAnalysisResult) -> String {
        let unit = result.servingUnit.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
            ? "g"
            : result.servingUnit
        if !isCustomized(for: result) {
            return result.servingDescription
        }
        if let preset = activePresetMultiplier(for: result) {
            return "~\(weightOrVolume) \(unit) (\(NutriFormat.multiplier(preset)))"
        }
        return "\(weightOrVolume) \(unit)"
    }
}

struct LoggedMealSnapshot: Equatable, Sendable {
    let weightOrVolume: Int
    let caloriesKcal: Int
    let nutrition: NutritionValues
}

enum ScannerUiState {
    case idle
    case analyzing(previewImage: UIImage? = nil, textInput: TextMealInput? = nil)
    case success(
        result: FoodAnalysisResult,
        adjustment: MealPortionAdjustment,
        targetDateKey: String = "",
        loggedEntryId: Int64? = nil,
        loggedSnapshot: LoggedMealSnapshot? = nil
    )
    case notFood(previewImage: UIImage? = nil, textInput: TextMealInput? = nil, explanation: String)
    case error(previewImage: UIImage? = nil, textInput: TextMealInput? = nil, message: String)
}
