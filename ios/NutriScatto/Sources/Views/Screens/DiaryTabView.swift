import SwiftUI

struct DiaryTabView: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let dailyGoal: DailyGoal
    let weeklyCalendarState: WeeklyCalendarState
    let selectedDateKey: String
    let selectedDateTotals: DailyTotals
    let waterGlasses: Int
    let diaryEntries: [FoodLogEntry]
    let onEditGoalClick: () -> Void
    let onAddWaterGlass: () -> Void
    let onRemoveWaterGlass: () -> Void
    let onSelectDate: (String) -> Void
    let onPrevWeekClick: () -> Void
    let onNextWeekClick: () -> Void
    let onJumpToTodayClick: () -> Void
    let onWriteMealClick: () -> Void
    let onUpdateDiaryEntry: (FoodLogEntry, DiaryEntryEditDraft) -> Void
    let onRemoveDiaryEntry: (Int64) -> Void
    let onCopyDiaryEntryToToday: (FoodLogEntry) -> Void

    @State private var editingEntry: FoodLogEntry?
    @State private var copiedMealName: String?
    @State private var copyFeedbackTask: Task<Void, Never>?

    private var isToday: Bool { DateUtils.isToday(selectedDateKey) }

    private var dayLabel: String {
        if isToday { return "Oggi" }
        if DateUtils.isYesterday(selectedDateKey) { return "Ieri" }
        return DateUtils.formatShortItalianDate(selectedDateKey)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                HStack {
                    Text("Diario")
                        .font(NutriTheme.display(28, weight: .semibold))
                        .foregroundColor(NutriTheme.onBackground)
                    Spacer()
                    Text(dayLabel)
                        .font(NutriTheme.body(13, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurface)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 7)
                        .background(NutriTheme.surfaceContainerLow)
                        .clipShape(Capsule())
                }

                if let copiedMealName {
                    HStack(spacing: 10) {
                        Image(systemName: "checkmark.circle.fill")
                            .foregroundColor(NutriTheme.gradeA)
                        Text("Copiato in oggi: \(copiedMealName)")
                            .font(NutriTheme.body(14, weight: .semibold))
                            .foregroundColor(NutriTheme.onPositiveSurface)
                            .lineLimit(2)
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(NutriTheme.positiveSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                }

                WeeklyCalendarCard(
                    state: weeklyCalendarState,
                    onSelectDate: onSelectDate,
                    onPrevWeekClick: onPrevWeekClick,
                    onNextWeekClick: onNextWeekClick,
                    onJumpToTodayClick: onJumpToTodayClick
                )

                DailyGoalDashboardCard(
                    goal: dailyGoal,
                    totals: selectedDateTotals,
                    isToday: isToday,
                    selectedDayLabel: dayLabel,
                    onEditGoalClick: onEditGoalClick
                )

                HydrationCounterCard(
                    glassesCount: waterGlasses,
                    targetGlasses: dailyGoal.waterGlassesTarget,
                    reminderEnabled: dailyGoal.hydrationReminderEnabled,
                    reminderIntervalMinutes: dailyGoal.hydrationReminderIntervalMinutes,
                    onDecrement: onRemoveWaterGlass,
                    onIncrement: onAddWaterGlass,
                    onOpenSettings: onEditGoalClick
                )

                HStack(alignment: .center) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Pasti del giorno")
                            .font(NutriTheme.display(22, weight: .semibold))
                            .foregroundColor(NutriTheme.onBackground)
                        if !diaryEntries.isEmpty {
                            Text(diaryEntries.count == 1 ? "1 pasto" : "\(diaryEntries.count) pasti")
                                .font(NutriTheme.body(12))
                                .foregroundColor(NutriTheme.onSurfaceVariant)
                        }
                    }
                    Spacer()
                    Button(action: onWriteMealClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "square.and.pencil")
                                .font(.system(size: 14, weight: .semibold))
                            Text("Scrivi pasto")
                                .font(NutriTheme.body(13, weight: .semibold))
                                .lineLimit(1)
                                .minimumScaleFactor(0.85)
                        }
                        .foregroundColor(NutriTheme.onPrimaryContainer)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 9)
                        .background(NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    }
                }

                if diaryEntries.isEmpty {
                    emptyDiaryCard
                } else {
                    VStack(spacing: 12) {
                        ForEach(diaryEntries) { entry in
                            FoodLogEntryCard(
                                entry: entry,
                                onEdit: { editingEntry = entry },
                                onDelete: { onRemoveDiaryEntry(entry.id) },
                                onCopyToToday: isToday ? nil : {
                                    onCopyDiaryEntryToToday(entry)
                                    showCopiedConfirmation(for: entry.foodName)
                                }
                            )
                        }
                    }
                }
            }
            .padding(.horizontal, 20)
            .padding(.top, 16)
            .padding(.bottom, 28)
            .frame(maxWidth: 760)
            .frame(maxWidth: .infinity)
        }
        .background(NutriTheme.background.ignoresSafeArea())
        .sheet(item: $editingEntry) { entry in
            EditDiaryMealSheet(
                entry: entry,
                onSave: { draft in
                    onUpdateDiaryEntry(entry, draft)
                    editingEntry = nil
                },
                onDismiss: {
                    editingEntry = nil
                }
            )
        }
    }

    private func showCopiedConfirmation(for foodName: String) {
        copyFeedbackTask?.cancel()
        withAnimation(reduceMotion ? nil : .default) {
            copiedMealName = foodName
        }
        copyFeedbackTask = Task {
            try? await Task.sleep(nanoseconds: 2_500_000_000)
            guard !Task.isCancelled else { return }
            await MainActor.run {
                withAnimation(reduceMotion ? nil : .default) {
                    copiedMealName = nil
                }
            }
        }
    }

    private var emptyDiaryCard: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(NutriTheme.surfaceContainerHigh)
                Image(systemName: "fork.knife")
                    .font(.system(size: 19))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }
            .frame(width: 44, height: 44)

            VStack(alignment: .leading, spacing: 2) {
                Text("Nessun alimento registrato")
                    .font(NutriTheme.body(14, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                Text("Scatta una foto, carica dalla galleria oppure descrivi il pasto a parole per aggiungerlo al diario.")
                    .font(NutriTheme.body(12))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }
            Spacer(minLength: 0)
        }
        .padding(16)
        .background(NutriTheme.surfaceContainerLow)
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
    }
}
