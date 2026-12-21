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

struct FoodAnalysisResult: Identifiable, Equatable {
    let id: String
    let timestampMs: Int64
    let photo: UIImage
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

enum ScannerUiState {
    case idle
    case analyzing(previewImage: UIImage)
    case success(
        result: FoodAnalysisResult,
        portionMultiplier: Double = 1.0,
        loggedEntryId: Int64? = nil,
        loggedMultiplier: Double? = nil
    )
    case notFood(previewImage: UIImage, explanation: String)
    case error(previewImage: UIImage?, message: String)
}
