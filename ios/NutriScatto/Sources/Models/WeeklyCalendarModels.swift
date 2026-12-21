import Foundation

enum DailyGoalStatus: Equatable, Sendable {
    case completed
    case exceeded
    case inProgress
    case partial
    case noData
    case future
}

struct DayLogAggregate: Equatable, Sendable {
    let dateKey: String
    let totalCalories: Int
    let entryCount: Int
}

struct WeeklyDayState: Identifiable, Equatable, Sendable {
    var id: String { dateKey }
    let dateKey: String
    let dayIndexFromMonday: Int
    let dayOfMonth: Int
    let caloriesKcal: Int
    let caloriesTarget: Int
    let entryCount: Int
    let waterGlasses: Int
    let waterTarget: Int
    let status: DailyGoalStatus
    let isToday: Bool
    let isSelected: Bool

    var progressFraction: Double {
        let ratio = Double(caloriesKcal) / Double(max(1, caloriesTarget))
        return min(1.0, max(0.0, ratio))
    }

    var hydrationGoalMet: Bool {
        waterGlasses >= max(1, waterTarget)
    }

    var isClickable: Bool {
        status != .future
    }
}

struct WeeklyCalendarState: Equatable, Sendable {
    let weekStartKey: String
    let weekEndKey: String
    let isCurrentWeek: Bool
    let isPreviousWeek: Bool
    let days: [WeeklyDayState]
    let completedDaysCount: Int
    let trackedDaysCount: Int
    let averageTrackedCalories: Int?

    var canGoNextWeek: Bool {
        !isCurrentWeek
    }
}

enum WeeklyCalendarEvaluator {
    static let minCompletionRatio = 0.85
    static let maxCompletionRatio = 1.05

    static func evaluateDayStatus(
        dateKey: String,
        todayKey: String,
        caloriesKcal: Int,
        entryCount: Int,
        caloriesTarget: Int
    ) -> DailyGoalStatus {
        if dateKey > todayKey { return .future }
        if entryCount <= 0 && caloriesKcal <= 0 { return .noData }

        let safeTarget = max(1, caloriesTarget)
        let ratio = Double(caloriesKcal) / Double(safeTarget)

        if ratio > maxCompletionRatio {
            return .exceeded
        } else if ratio >= minCompletionRatio {
            return .completed
        } else if dateKey == todayKey {
            return .inProgress
        } else {
            return .partial
        }
    }

    static func buildWeekState(
        weekStartKey: String,
        selectedDateKey: String,
        todayKey: String,
        goal: DailyGoal,
        aggregatesByDate: [String: DayLogAggregate],
        hydrationByDate: [String: Int]
    ) -> WeeklyCalendarState {
        let currentWeekStart = DateUtils.weekStartDateKey(todayKey)
        let previousWeekStart = DateUtils.shiftWeekStartKey(currentWeekStart, deltaWeeks: -1)
        let weekKeys = DateUtils.weekDateKeys(from: weekStartKey)
        let safeTarget = max(1, goal.caloriesTarget)
        let safeWaterTarget = max(1, goal.waterGlassesTarget)

        let days: [WeeklyDayState] = weekKeys.enumerated().map { index, dateKey in
            let aggregate = aggregatesByDate[dateKey]
            let calories = aggregate?.totalCalories ?? 0
            let entryCount = aggregate?.entryCount ?? 0
            let waterGlasses = hydrationByDate[dateKey] ?? 0
            let status = evaluateDayStatus(
                dateKey: dateKey,
                todayKey: todayKey,
                caloriesKcal: calories,
                entryCount: entryCount,
                caloriesTarget: safeTarget
            )
            return WeeklyDayState(
                dateKey: dateKey,
                dayIndexFromMonday: index,
                dayOfMonth: DateUtils.dayOfMonthNumber(dateKey),
                caloriesKcal: calories,
                caloriesTarget: safeTarget,
                entryCount: entryCount,
                waterGlasses: waterGlasses,
                waterTarget: safeWaterTarget,
                status: status,
                isToday: dateKey == todayKey,
                isSelected: dateKey == selectedDateKey
            )
        }

        let completedDaysCount = days.filter { $0.status == .completed }.count
        let trackedDays = days.filter {
            $0.status != .future && ($0.entryCount > 0 || $0.caloriesKcal > 0)
        }
        let averageTrackedCalories: Int?
        if trackedDays.isEmpty {
            averageTrackedCalories = nil
        } else {
            let sum = trackedDays.reduce(0) { $0 + $1.caloriesKcal }
            averageTrackedCalories = Int((Double(sum) / Double(trackedDays.count)).rounded())
        }

        return WeeklyCalendarState(
            weekStartKey: weekStartKey,
            weekEndKey: weekKeys.last ?? weekStartKey,
            isCurrentWeek: weekStartKey == currentWeekStart,
            isPreviousWeek: weekStartKey == previousWeekStart,
            days: days,
            completedDaysCount: completedDaysCount,
            trackedDaysCount: trackedDays.count,
            averageTrackedCalories: averageTrackedCalories
        )
    }
}
