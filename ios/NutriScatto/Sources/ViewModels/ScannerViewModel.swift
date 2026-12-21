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
    @Published var todayWaterGlasses: Int = 0
    @Published var weeklyCalendarState: WeeklyCalendarState

    @Published var showNotificationOnboarding: Bool

    private var lastAnalyzedImage: UIImage?
    private var analysisTask: Task<Void, Never>?

    init() {
        let today = DateUtils.todayDateKey()
        let weekStart = DateUtils.weekStartDateKey(today)
        let goal = store.dailyGoal
        self.dailyGoal = goal
        self.todayDateKey = today
        self.selectedDateKey = today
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

    func analyzePhoto(_ image: UIImage) {
        refreshTodayIfNeeded()
        analysisTask?.cancel()
        let prepared = ImageUtils.prepareForAnalysis(image)
        lastAnalyzedImage = prepared
        bannerMessage = nil
        uiState = .analyzing(previewImage: prepared)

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
                        portionMultiplier: 1.0,
                        loggedEntryId: nil,
                        loggedMultiplier: nil
                    )
                case .notFoodOrDrink(let explanation):
                    uiState = .notFood(previewImage: prepared, explanation: explanation)
                }
            } catch is CancellationError {
                return
            } catch {
                guard !Task.isCancelled else { return }
                uiState = .error(previewImage: prepared, message: error.localizedDescription)
            }
        }
    }

    func retryLastAnalysis() {
        guard let image = lastAnalyzedImage else { return }
        analyzePhoto(image)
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

    func setPortionMultiplier(_ multiplier: Double) {
        guard case .success(let result, _, let loggedId, let loggedMult) = uiState else { return }
        uiState = .success(
            result: result,
            portionMultiplier: multiplier,
            loggedEntryId: loggedId,
            loggedMultiplier: loggedMult
        )
    }

    func addCurrentScanToDiary() {
        guard case .success(let result, let multiplier, let loggedId, _) = uiState else { return }
        refreshTodayIfNeeded()
        if let existingId = loggedId {
            store.updateLoggedPortion(entryId: existingId, result: result, portionMultiplier: multiplier)
            uiState = .success(
                result: result,
                portionMultiplier: multiplier,
                loggedEntryId: existingId,
                loggedMultiplier: multiplier
            )
        } else {
            let newId = store.addFoodToTodayLog(result: result, portionMultiplier: multiplier)
            selectedDateKey = todayDateKey
            displayedWeekStartKey = DateUtils.weekStartDateKey(todayDateKey)
            uiState = .success(
                result: result,
                portionMultiplier: multiplier,
                loggedEntryId: newId,
                loggedMultiplier: multiplier
            )
        }
        refreshAllData()
    }

    func removeCurrentScanFromDiary() {
        guard case .success(let result, let multiplier, let loggedId, _) = uiState,
              let entryId = loggedId else { return }
        store.removeEntry(entryId: entryId)
        uiState = .success(
            result: result,
            portionMultiplier: multiplier,
            loggedEntryId: nil,
            loggedMultiplier: nil
        )
        refreshAllData()
    }

    func removeDiaryEntry(_ entryId: Int64) {
        store.removeEntry(entryId: entryId)
        if case .success(let result, let multiplier, let loggedId, _) = uiState, loggedId == entryId {
            uiState = .success(
                result: result,
                portionMultiplier: multiplier,
                loggedEntryId: nil,
                loggedMultiplier: nil
            )
        }
        refreshAllData()
    }

    func openRecentScan(_ result: FoodAnalysisResult) {
        refreshTodayIfNeeded()
        lastAnalyzedImage = result.photo
        uiState = .success(
            result: result,
            portionMultiplier: 1.0,
            loggedEntryId: nil,
            loggedMultiplier: nil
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
