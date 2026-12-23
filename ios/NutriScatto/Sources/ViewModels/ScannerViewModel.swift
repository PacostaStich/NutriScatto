import Foundation
import SwiftUI
import UIKit

enum NutriTab: Hashable {
    case home
    case diary
    case goals
}

@MainActor
final class ScannerViewModel: ObservableObject {
    private static let maxRecentScans = 15

    private let store = NutritionLogStore()
    private let analyzer = FoodNutritionAnalyzer()

    @Published var selectedTab: NutriTab = .home
    @Published var uiState: ScannerUiState = .idle
    @Published var recentScans: [FoodAnalysisResult] = []
    @Published var bannerMessage: String?

    @Published var dailyGoal: DailyGoal
    @Published var selectedDateKey: String
    @Published var displayedWeekStartKey: String
    @Published var todayDateKey: String

    @Published var selectedDateEntries: [FoodLogEntry] = []
    @Published var selectedDateWaterGlasses: Int = 0
    @Published var selectedDateTotals: DailyTotals = DailyTotals()
    @Published var todayTotals: DailyTotals = DailyTotals()
    @Published var analysisTargetDateKey: String
    @Published var analysisTargetTotals: DailyTotals = DailyTotals()
    @Published var todayWaterGlasses: Int = 0
    @Published var weeklyCalendarState: WeeklyCalendarState

    @Published var showNotificationOnboarding: Bool

    private var lastAnalyzedImage: UIImage?
    private var lastAnalyzedTextInput: TextMealInput?
    private var lastTargetDateKey: String
    private var analysisTask: Task<Void, Never>?

    init() {
        let today = DateUtils.todayDateKey()
        let weekStart = DateUtils.weekStartDateKey(today)
        let goal = store.dailyGoal
        self.dailyGoal = goal
        self.todayDateKey = today
        self.selectedDateKey = today
        self.analysisTargetDateKey = today
        self.lastTargetDateKey = today
        self.displayedWeekStartKey = weekStart
        self.showNotificationOnboarding = !AppPreferences.hasShownNotificationOnboarding
        self.weeklyCalendarState = WeeklyCalendarEvaluator.buildWeekState(
            weekStartKey: weekStart,
            selectedDateKey: today,
            todayKey: today,
            goal: goal,
            aggregatesByDate: [:],
            hydrationByDate: [:]
        )
        refreshAllData()
    }

    func refreshTodayIfNeeded() {
        let currentToday = DateUtils.todayDateKey()
        if todayDateKey != currentToday {
            let wasViewingPreviousToday = selectedDateKey == todayDateKey
            let wasViewingPreviousWeek = displayedWeekStartKey == DateUtils.weekStartDateKey(todayDateKey)
            todayDateKey = currentToday
            if wasViewingPreviousToday {
                selectedDateKey = currentToday
            }
            if wasViewingPreviousWeek {
                displayedWeekStartKey = DateUtils.weekStartDateKey(currentToday)
            }
            refreshAllData()
        }
    }

    func syncRemindersOnAppear() {
        Task {
            if AppPreferences.isMorningReminderEnabled {
                await ReminderManager.syncMorningReminders(enabled: true)
            }
            if dailyGoal.hydrationReminderEnabled {
                await ReminderManager.syncHydrationReminders(
                    enabled: true,
                    intervalMinutes: dailyGoal.hydrationReminderIntervalMinutes,
                    todayGlasses: todayWaterGlasses,
                    targetGlasses: dailyGoal.waterGlassesTarget
                )
            }
        }
    }

    func completeNotificationOnboarding(enable: Bool) {
        AppPreferences.hasShownNotificationOnboarding = true
        showNotificationOnboarding = false
        Task {
            if enable {
                let granted = await ReminderManager.requestAuthorization()
                AppPreferences.isMorningReminderEnabled = granted
                await ReminderManager.syncMorningReminders(enabled: granted)
            } else {
                AppPreferences.isMorningReminderEnabled = false
                await ReminderManager.syncMorningReminders(enabled: false)
            }
        }
    }

    func showBanner(_ message: String) {
        bannerMessage = message
    }

    func dismissBanner() {
        bannerMessage = nil
    }

    func saveDailyGoal(_ goal: DailyGoal) {
        Task {
            let authorized = await ReminderManager.isAuthorized()
            var persisted = goal
            if persisted.hydrationReminderEnabled && !authorized {
                persisted.hydrationReminderEnabled = false
            }
            store.saveDailyGoal(persisted)
            dailyGoal = persisted
            refreshAllData()
            await ReminderManager.syncHydrationReminders(
                enabled: persisted.hydrationReminderEnabled,
                intervalMinutes: persisted.hydrationReminderIntervalMinutes,
                todayGlasses: todayWaterGlasses,
                targetGlasses: persisted.waterGlassesTarget
            )
        }
    }

    func adjustSelectedDayWater(delta: Int) {
        refreshTodayIfNeeded()
        _ = store.adjustWaterGlasses(for: selectedDateKey, delta: delta)
        refreshAllData()
        if selectedDateKey == todayDateKey && dailyGoal.hydrationReminderEnabled {
            let glasses = todayWaterGlasses
            let target = dailyGoal.waterGlassesTarget
            let interval = dailyGoal.hydrationReminderIntervalMinutes
            Task {
                await ReminderManager.syncHydrationReminders(
                    enabled: true,
                    intervalMinutes: interval,
                    todayGlasses: glasses,
                    targetGlasses: target
                )
            }
        }
    }

    func selectDate(_ dateKey: String) {
        refreshTodayIfNeeded()
        guard dateKey <= todayDateKey else { return }
        selectedDateKey = dateKey
        displayedWeekStartKey = DateUtils.weekStartDateKey(dateKey)
        refreshAllData()
    }

    func shiftDisplayedWeek(deltaWeeks: Int) {
        refreshTodayIfNeeded()
        let currentWeekStart = DateUtils.weekStartDateKey(todayDateKey)
        let targetWeekStart = DateUtils.shiftWeekStartKey(displayedWeekStartKey, deltaWeeks: deltaWeeks)
        guard targetWeekStart <= currentWeekStart else { return }
        displayedWeekStartKey = targetWeekStart
        selectedDateKey = (targetWeekStart == currentWeekStart)
            ? todayDateKey
            : DateUtils.shiftDateKey(targetWeekStart, deltaDays: 6)
        refreshAllData()
    }

    func jumpToToday() {
        refreshTodayIfNeeded()
        selectedDateKey = todayDateKey
        displayedWeekStartKey = DateUtils.weekStartDateKey(todayDateKey)
        refreshAllData()
    }

    func analyzePhoto(_ image: UIImage, targetDateKey: String? = nil) {
        refreshTodayIfNeeded()
        let resolvedDateKey = resolveTargetDateKey(targetDateKey)
        analysisTask?.cancel()
        let prepared = ImageUtils.prepareForAnalysis(image)
        lastAnalyzedImage = prepared
        lastAnalyzedTextInput = nil
        lastTargetDateKey = resolvedDateKey
        analysisTargetDateKey = resolvedDateKey
        analysisTargetTotals = sumTotals(store.entries(for: resolvedDateKey))
        bannerMessage = nil
        uiState = .analyzing(previewImage: prepared, textInput: nil)

        analysisTask = Task {
            do {
                let outcome = try await analyzer.analyzeFoodImage(prepared)
                guard !Task.isCancelled else { return }
                switch outcome {
                case .validFood(let result):
                    recentScans.insert(result, at: 0)
                    if recentScans.count > Self.maxRecentScans {
                        recentScans = Array(recentScans.prefix(Self.maxRecentScans))
                    }
                    uiState = .success(
                        result: result,
                        adjustment: MealPortionAdjustment.from(result: result),
                        targetDateKey: resolvedDateKey,
                        loggedEntryId: nil,
                        loggedSnapshot: nil
                    )
                case .notFoodOrDrink(let explanation):
                    uiState = .notFood(previewImage: prepared, textInput: nil, explanation: explanation)
                }
            } catch is CancellationError {
                return
            } catch {
                guard !Task.isCancelled else { return }
                uiState = .error(previewImage: prepared, textInput: nil, message: error.localizedDescription)
            }
        }
    }

    func analyzeFoodText(_ input: TextMealInput, targetDateKey: String? = nil) {
        guard input.isValid else { return }
        refreshTodayIfNeeded()
        let resolvedDateKey = resolveTargetDateKey(targetDateKey)
        analysisTask?.cancel()
        lastAnalyzedImage = nil
        lastAnalyzedTextInput = input
        lastTargetDateKey = resolvedDateKey
        analysisTargetDateKey = resolvedDateKey
        analysisTargetTotals = sumTotals(store.entries(for: resolvedDateKey))
        bannerMessage = nil
        uiState = .analyzing(previewImage: nil, textInput: input)

        analysisTask = Task {
            do {
                let outcome = try await analyzer.analyzeFoodText(input)
                guard !Task.isCancelled else { return }
                switch outcome {
                case .validFood(let result):
                    recentScans.insert(result, at: 0)
                    if recentScans.count > Self.maxRecentScans {
                        recentScans = Array(recentScans.prefix(Self.maxRecentScans))
                    }
                    uiState = .success(
                        result: result,
                        adjustment: MealPortionAdjustment.from(result: result),
                        targetDateKey: resolvedDateKey,
                        loggedEntryId: nil,
                        loggedSnapshot: nil
                    )
                case .notFoodOrDrink(let explanation):
                    uiState = .notFood(previewImage: nil, textInput: input, explanation: explanation)
                }
            } catch is CancellationError {
                return
            } catch {
                guard !Task.isCancelled else { return }
                uiState = .error(previewImage: nil, textInput: input, message: error.localizedDescription)
            }
        }
    }

    private func resolveTargetDateKey(_ requested: String?) -> String {
        let candidate = (requested?.isEmpty == false) ? requested! : todayDateKey
        return candidate <= todayDateKey ? candidate : todayDateKey
    }

    func retryLastAnalysis() {
        if let image = lastAnalyzedImage {
            analyzePhoto(image, targetDateKey: lastTargetDateKey)
            return
        }
        if let textInput = lastAnalyzedTextInput {
            analyzeFoodText(textInput, targetDateKey: lastTargetDateKey)
        }
    }

    func cancelAnalysis() {
        analysisTask?.cancel()
        analysisTask = nil
        uiState = .idle
    }

    func returnToScanner() {
        analysisTask?.cancel()
        analysisTask = nil
        uiState = .idle
    }

    func selectPresetMultiplier(_ multiplier: Double) {
        guard case .success(let result, let adjustment, let targetDateKey, let loggedId, let loggedSnapshot) = uiState else { return }
        uiState = .success(
            result: result,
            adjustment: adjustment.withPresetMultiplier(multiplier, for: result),
            targetDateKey: targetDateKey,
            loggedEntryId: loggedId,
            loggedSnapshot: loggedSnapshot
        )
    }

    func updateMealWeight(_ weightOrVolume: Int) {
        guard case .success(let result, let adjustment, let targetDateKey, let loggedId, let loggedSnapshot) = uiState else { return }
        uiState = .success(
            result: result,
            adjustment: adjustment.withWeight(weightOrVolume, for: result),
            targetDateKey: targetDateKey,
            loggedEntryId: loggedId,
            loggedSnapshot: loggedSnapshot
        )
    }

    func updateMealCalories(_ caloriesKcal: Int) {
        guard case .success(let result, let adjustment, let targetDateKey, let loggedId, let loggedSnapshot) = uiState else { return }
        uiState = .success(
            result: result,
            adjustment: adjustment.withCalories(caloriesKcal, for: result),
            targetDateKey: targetDateKey,
            loggedEntryId: loggedId,
            loggedSnapshot: loggedSnapshot
        )
    }

    func resetMealAdjustment() {
        guard case .success(let result, _, let targetDateKey, let loggedId, let loggedSnapshot) = uiState else { return }
        uiState = .success(
            result: result,
            adjustment: MealPortionAdjustment.from(result: result),
            targetDateKey: targetDateKey,
            loggedEntryId: loggedId,
            loggedSnapshot: loggedSnapshot
        )
    }

    func addCurrentScanToDiary() {
        guard case .success(let result, let adjustment, let targetDateKey, let loggedId, _) = uiState else { return }
        refreshTodayIfNeeded()
        let resolvedDate = resolveTargetDateKey(targetDateKey)
        let snapshot = LoggedMealSnapshot(
            weightOrVolume: adjustment.weightOrVolume,
            caloriesKcal: adjustment.caloriesKcal,
            nutrition: adjustment.effectiveNutrition(for: result)
        )
        if let existingId = loggedId {
            store.updateLoggedMeal(entryId: existingId, result: result, adjustment: adjustment)
            uiState = .success(
                result: result,
                adjustment: adjustment,
                targetDateKey: resolvedDate,
                loggedEntryId: existingId,
                loggedSnapshot: snapshot
            )
        } else {
            let newId = store.addFoodToLog(result: result, adjustment: adjustment, dateKey: resolvedDate)
            selectedDateKey = resolvedDate
            displayedWeekStartKey = DateUtils.weekStartDateKey(resolvedDate)
            uiState = .success(
                result: result,
                adjustment: adjustment,
                targetDateKey: resolvedDate,
                loggedEntryId: newId,
                loggedSnapshot: snapshot
            )
        }
        refreshAllData()
    }

    func removeCurrentScanFromDiary() {
        guard case .success(let result, let adjustment, let targetDateKey, let loggedId, _) = uiState,
              let entryId = loggedId else { return }
        store.removeEntry(entryId: entryId)
        uiState = .success(
            result: result,
            adjustment: adjustment,
            targetDateKey: targetDateKey,
            loggedEntryId: nil,
            loggedSnapshot: nil
        )
        refreshAllData()
    }

    func updateDiaryEntry(_ entry: FoodLogEntry, draft: DiaryEntryEditDraft) {
        let resolvedLabel = draft.resolvedServingLabel(originalLabel: entry.servingLabel)
        let resolvedMultiplier = draft.resolvedPortionMultiplier(originalMultiplier: entry.portionMultiplier)
        let resolvedUnit = (draft.weightOrVolume != nil) ? draft.unit : entry.servingUnit
        store.updateDiaryEntry(
            entryId: entry.id,
            servingLabel: resolvedLabel,
            portionMultiplier: resolvedMultiplier,
            servingWeightOrVolume: draft.weightOrVolume,
            servingUnit: resolvedUnit,
            caloriesKcal: draft.caloriesKcal,
            proteinGrams: draft.proteinGrams,
            carbsGrams: draft.carbsGrams,
            fatGrams: draft.fatGrams
        )
        if case .success(let result, let adjustment, let targetDateKey, let loggedId, _) = uiState, loggedId == entry.id {
            let updatedWeight = draft.weightOrVolume ?? adjustment.weightOrVolume
            let updatedAdjustment = adjustment
                .withWeight(updatedWeight, for: result)
                .withCalories(draft.caloriesKcal, for: result)
            uiState = .success(
                result: result,
                adjustment: updatedAdjustment,
                targetDateKey: targetDateKey,
                loggedEntryId: loggedId,
                loggedSnapshot: LoggedMealSnapshot(
                    weightOrVolume: updatedAdjustment.weightOrVolume,
                    caloriesKcal: updatedAdjustment.caloriesKcal,
                    nutrition: updatedAdjustment.effectiveNutrition(for: result)
                )
            )
        }
        refreshAllData()
    }

    func copyDiaryEntryToToday(_ entry: FoodLogEntry) {
        refreshTodayIfNeeded()
        _ = store.copyEntryToDate(entry, dateKey: todayDateKey)
        refreshAllData()
    }

    func removeDiaryEntry(_ entryId: Int64) {
        store.removeEntry(entryId: entryId)
        if case .success(let result, let adjustment, let targetDateKey, let loggedId, _) = uiState, loggedId == entryId {
            uiState = .success(
                result: result,
                adjustment: adjustment,
                targetDateKey: targetDateKey,
                loggedEntryId: nil,
                loggedSnapshot: nil
            )
        }
        refreshAllData()
    }

    func openRecentScan(_ result: FoodAnalysisResult) {
        refreshTodayIfNeeded()
        lastAnalyzedImage = result.photo
        lastAnalyzedTextInput = nil
        lastTargetDateKey = todayDateKey
        analysisTargetDateKey = todayDateKey
        analysisTargetTotals = todayTotals
        uiState = .success(
            result: result,
            adjustment: MealPortionAdjustment.from(result: result),
            targetDateKey: todayDateKey,
            loggedEntryId: nil,
            loggedSnapshot: nil
        )
    }

    func removeRecentScan(_ id: String) {
        recentScans.removeAll { $0.id == id }
    }

    private func refreshAllData() {
        let selEntries = store.entries(for: selectedDateKey)
        selectedDateEntries = selEntries
        selectedDateTotals = sumTotals(selEntries)
        selectedDateWaterGlasses = store.waterGlasses(for: selectedDateKey)

        let todEntries = (selectedDateKey == todayDateKey) ? selEntries : store.entries(for: todayDateKey)
        todayTotals = sumTotals(todEntries)
        todayWaterGlasses = store.waterGlasses(for: todayDateKey)

        if analysisTargetDateKey == selectedDateKey {
            analysisTargetTotals = selectedDateTotals
        } else if analysisTargetDateKey == todayDateKey {
            analysisTargetTotals = todayTotals
        } else {
            analysisTargetTotals = sumTotals(store.entries(for: analysisTargetDateKey))
        }

        let weekEnd = DateUtils.shiftDateKey(displayedWeekStartKey, deltaDays: 6)
        let aggregates = store.dailyAggregates(from: displayedWeekStartKey, to: weekEnd)
        let hydration = store.hydrationInRange(from: displayedWeekStartKey, to: weekEnd)

        weeklyCalendarState = WeeklyCalendarEvaluator.buildWeekState(
            weekStartKey: displayedWeekStartKey,
            selectedDateKey: selectedDateKey,
            todayKey: todayDateKey,
            goal: dailyGoal,
            aggregatesByDate: aggregates,
            hydrationByDate: hydration
        )
    }

    private func sumTotals(_ entries: [FoodLogEntry]) -> DailyTotals {
        DailyTotals(
            caloriesKcal: entries.reduce(0) { $0 + $1.caloriesKcal },
            proteinGrams: entries.reduce(0.0) { $0 + $1.proteinGrams },
            carbsGrams: entries.reduce(0.0) { $0 + $1.carbsGrams },
            fatGrams: entries.reduce(0.0) { $0 + $1.fatGrams }
        )
    }
}
