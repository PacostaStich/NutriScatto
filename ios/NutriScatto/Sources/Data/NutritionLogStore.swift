import Foundation
import UIKit

@MainActor
final class NutritionLogStore {
    private let storageDirectory: URL
    private let goalFileURL: URL
    private let entriesFileURL: URL
    private let hydrationFileURL: URL

    private let encoder: JSONEncoder = {
        let enc = JSONEncoder()
        enc.outputFormatting = [.sortedKeys]
        return enc
    }()
    private let decoder = JSONDecoder()

    private(set) var dailyGoal: DailyGoal
    private(set) var entries: [FoodLogEntry]
    private(set) var hydrationByDate: [String: Int]

    init() {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        self.storageDirectory = base.appendingPathComponent("NutriScatto", isDirectory: true)
        self.goalFileURL = storageDirectory.appendingPathComponent("daily_goal.json")
        self.entriesFileURL = storageDirectory.appendingPathComponent("food_log.json")
        self.hydrationFileURL = storageDirectory.appendingPathComponent("daily_hydration.json")

        if !FileManager.default.fileExists(atPath: storageDirectory.path) {
            try? FileManager.default.createDirectory(at: storageDirectory, withIntermediateDirectories: true)
        }

        if let data = try? Data(contentsOf: goalFileURL),
           let decoded = try? decoder.decode(DailyGoal.self, from: data) {
            self.dailyGoal = decoded
        } else {
            self.dailyGoal = DailyGoal()
        }

        if let data = try? Data(contentsOf: entriesFileURL),
           let decoded = try? decoder.decode([FoodLogEntry].self, from: data) {
            self.entries = decoded
        } else {
            self.entries = []
        }

        if let data = try? Data(contentsOf: hydrationFileURL),
           let decoded = try? decoder.decode([String: Int].self, from: data) {
            self.hydrationByDate = decoded
        } else {
            self.hydrationByDate = [:]
        }
    }

    func saveDailyGoal(_ goal: DailyGoal) {
        dailyGoal = goal
        persist(goal, to: goalFileURL)
    }

    func entries(for dateKey: String) -> [FoodLogEntry] {
        entries
            .filter { $0.dateKey == dateKey }
            .sorted { $0.timestampMs > $1.timestampMs }
    }

    func waterGlasses(for dateKey: String) -> Int {
        hydrationByDate[dateKey] ?? 0
    }

    func adjustWaterGlasses(for dateKey: String, delta: Int) -> Int {
        let current = waterGlasses(for: dateKey)
        let updated = min(NutriConstants.maxDailyWaterGlasses, max(0, current + delta))
        if updated == 0 {
            hydrationByDate.removeValue(forKey: dateKey)
        } else {
            hydrationByDate[dateKey] = updated
        }
        persist(hydrationByDate, to: hydrationFileURL)
        return updated
    }

    func dailyAggregates(from startKey: String, to endKey: String) -> [String: DayLogAggregate] {
        var result: [String: (calories: Int, count: Int)] = [:]
        for entry in entries where entry.dateKey >= startKey && entry.dateKey <= endKey {
            let current = result[entry.dateKey] ?? (0, 0)
            result[entry.dateKey] = (current.calories + entry.caloriesKcal, current.count + 1)
        }
        var output: [String: DayLogAggregate] = [:]
        for (key, value) in result {
            output[key] = DayLogAggregate(
                dateKey: key,
                totalCalories: value.calories,
                entryCount: value.count
            )
        }
        return output
    }

    func hydrationInRange(from startKey: String, to endKey: String) -> [String: Int] {
        hydrationByDate.filter { $0.key >= startKey && $0.key <= endKey }
    }

    @discardableResult
    func addFoodToLog(
        result: FoodAnalysisResult,
        adjustment: MealPortionAdjustment,
        dateKey: String = DateUtils.todayDateKey()
    ) -> Int64 {
        let scaled = adjustment.effectiveNutrition(for: result)
        let unit = result.servingUnit.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "g" : result.servingUnit
        let servingLabel = adjustment.formatServingLabel(for: result)
        let nextId = (entries.map(\.id).max() ?? 0) + 1
        let thumbnailName = result.photo.flatMap {
            ImageUtils.saveThumbnail($0, id: "\(nextId)_\(Int64(Date().timeIntervalSince1970))")
        }
        let entry = FoodLogEntry(
            id: nextId,
            dateKey: dateKey,
            timestampMs: Int64(Date().timeIntervalSince1970 * 1000),
            foodName: result.foodName,
            category: result.category,
            servingLabel: servingLabel,
            portionMultiplier: adjustment.effectivePortionMultiplier(for: result),
            caloriesKcal: scaled.caloriesKcal,
            proteinGrams: scaled.proteinGrams,
            carbsGrams: scaled.carbsGrams,
            fatGrams: scaled.fatGrams,
            healthScore: result.healthScore,
            nutriGrade: result.nutriGrade,
            thumbnailFileName: thumbnailName,
            servingWeightOrVolume: adjustment.weightOrVolume,
            servingUnit: unit
        )
        entries.insert(entry, at: 0)
        persist(entries, to: entriesFileURL)
        return nextId
    }

    func updateLoggedMeal(entryId: Int64, result: FoodAnalysisResult, adjustment: MealPortionAdjustment) {
        guard let idx = entries.firstIndex(where: { $0.id == entryId }) else { return }
        let existing = entries[idx]
        let scaled = adjustment.effectiveNutrition(for: result)
        let unit = result.servingUnit.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "g" : result.servingUnit
        let servingLabel = adjustment.formatServingLabel(for: result)
        entries[idx] = FoodLogEntry(
            id: existing.id,
            dateKey: existing.dateKey,
            timestampMs: existing.timestampMs,
            foodName: existing.foodName,
            category: existing.category,
            servingLabel: servingLabel,
            portionMultiplier: adjustment.effectivePortionMultiplier(for: result),
            caloriesKcal: scaled.caloriesKcal,
            proteinGrams: scaled.proteinGrams,
            carbsGrams: scaled.carbsGrams,
            fatGrams: scaled.fatGrams,
            healthScore: existing.healthScore,
            nutriGrade: existing.nutriGrade,
            thumbnailFileName: existing.thumbnailFileName,
            servingWeightOrVolume: adjustment.weightOrVolume,
            servingUnit: unit
        )
        persist(entries, to: entriesFileURL)
    }

    func updateDiaryEntry(
        entryId: Int64,
        servingLabel: String,
        portionMultiplier: Double,
        servingWeightOrVolume: Int?,
        servingUnit: String?,
        caloriesKcal: Int,
        proteinGrams: Double,
        carbsGrams: Double,
        fatGrams: Double
    ) {
        guard let idx = entries.firstIndex(where: { $0.id == entryId }) else { return }
        let existing = entries[idx]
        entries[idx] = FoodLogEntry(
            id: existing.id,
            dateKey: existing.dateKey,
            timestampMs: existing.timestampMs,
            foodName: existing.foodName,
            category: existing.category,
            servingLabel: servingLabel,
            portionMultiplier: portionMultiplier,
            caloriesKcal: caloriesKcal,
            proteinGrams: proteinGrams,
            carbsGrams: carbsGrams,
            fatGrams: fatGrams,
            healthScore: existing.healthScore,
            nutriGrade: existing.nutriGrade,
            thumbnailFileName: existing.thumbnailFileName,
            servingWeightOrVolume: servingWeightOrVolume,
            servingUnit: servingUnit
        )
        persist(entries, to: entriesFileURL)
    }

    @discardableResult
    func copyEntryToDate(
        _ entry: FoodLogEntry,
        dateKey: String = DateUtils.todayDateKey()
    ) -> Int64 {
        let nextId = (entries.map(\.id).max() ?? 0) + 1
        let copiedThumb = ImageUtils.copyThumbnail(
            fileName: entry.thumbnailFileName,
            newId: "\(nextId)_\(Int64(Date().timeIntervalSince1970))"
        )
        let copied = FoodLogEntry(
            id: nextId,
            dateKey: dateKey,
            timestampMs: Int64(Date().timeIntervalSince1970 * 1000),
            foodName: entry.foodName,
            category: entry.category,
            servingLabel: entry.servingLabel,
            portionMultiplier: entry.portionMultiplier,
            caloriesKcal: entry.caloriesKcal,
            proteinGrams: entry.proteinGrams,
            carbsGrams: entry.carbsGrams,
            fatGrams: entry.fatGrams,
            healthScore: entry.healthScore,
            nutriGrade: entry.nutriGrade,
            thumbnailFileName: copiedThumb,
            servingWeightOrVolume: entry.servingWeightOrVolume,
            servingUnit: entry.servingUnit
        )
        entries.insert(copied, at: 0)
        persist(entries, to: entriesFileURL)
        return nextId
    }

    func removeEntry(entryId: Int64) {
        if let existing = entries.first(where: { $0.id == entryId }) {
            ImageUtils.deleteThumbnail(fileName: existing.thumbnailFileName)
        }
        entries.removeAll { $0.id == entryId }
        persist(entries, to: entriesFileURL)
    }

    private func persist<T: Encodable>(_ value: T, to url: URL) {
        do {
            let data = try encoder.encode(value)
            try data.write(to: url, options: .atomic)
        } catch {
            // Keep app functional in memory if disk write fails transiently
        }
    }
}
