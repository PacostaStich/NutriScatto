import SwiftUI

struct WeeklyCalendarCard: View {
    let state: WeeklyCalendarState
    let onSelectDate: (String) -> Void
    let onPrevWeekClick: () -> Void
    let onNextWeekClick: () -> Void
    let onJumpToTodayClick: () -> Void

    private var rangeLabel: String {
        DateUtils.formatWeekRangeItalian(state.weekStartKey)
    }

    private var titleText: String {
        if state.isCurrentWeek { return "Questa settimana" }
        if state.isPreviousWeek { return "Settimana scorsa" }
        return rangeLabel
    }

    private var showRangeSubtitle: Bool {
        state.isCurrentWeek || state.isPreviousWeek
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            // Header row
            HStack(spacing: 8) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(titleText)
                        .font(NutriTheme.body(16, weight: .semibold))
                        .foregroundColor(NutriTheme.onSurface)
                        .lineLimit(1)
                    if showRangeSubtitle {
                        Text(rangeLabel)
                            .font(NutriTheme.mono(11, weight: .medium))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                    }
                }
                Spacer()

                if !state.isCurrentWeek {
                    Button(action: onJumpToTodayClick) {
                        Text("Oggi")
                            .font(NutriTheme.body(12, weight: .semibold))
                            .foregroundColor(NutriTheme.onPrimaryContainer)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 6)
                            .background(NutriTheme.primaryContainer)
                            .clipShape(Capsule())
                    }
                }

                HStack(spacing: 0) {
                    Button(action: onPrevWeekClick) {
                        Image(systemName: "chevron.left")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundColor(NutriTheme.onSurface)
                            .frame(width: 44, height: 44)
                            .contentShape(Rectangle())
                    }
                    .accessibilityLabel("Settimana precedente")

                    Button(action: onNextWeekClick) {
                        Image(systemName: "chevron.right")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundColor(state.canGoNextWeek ? NutriTheme.onSurface : NutriTheme.onSurfaceVariant.opacity(0.35))
                            .frame(width: 44, height: 44)
                            .contentShape(Rectangle())
                    }
                    .disabled(!state.canGoNextWeek)
                    .accessibilityLabel("Settimana successiva")
                }
                .background(NutriTheme.surfaceContainerLow)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
            }

            // 7-day strip (Lun..Dom)
            HStack(spacing: 6) {
                ForEach(state.days) { day in
                    WeeklyDayCell(day: day) {
                        onSelectDate(day.dateKey)
                    }
                }
            }
        }
        .padding(20)
        .nutriCard(cornerRadius: 24)
    }
}

private struct WeeklyDayCell: View {
    let day: WeeklyDayState
    let onTap: () -> Void

    private var accessibilityDescription: String {
        let weekday = DateUtils.shortItalianWeekdayLabel(day.dayIndexFromMonday)
        let dateText = DateUtils.formatShortItalianDate(day.dateKey)
        let pct = Int((day.progressFraction * 100.0).rounded())
        let statusText: String
        switch day.status {
        case .completed: statusText = "obiettivo completato"
        case .exceeded: statusText = "obiettivo superato"
        case .inProgress: statusText = "in corso, \(pct)%"
        case .partial: statusText = "parziale, \(pct)%"
        case .noData: statusText = "nessun dato"
        case .future: statusText = "giorno futuro"
        }
        let waterText = day.hydrationGoalMet ? ", obiettivo acqua raggiunto" : ""
        return "\(weekday) \(dateText), \(statusText)\(waterText)"
    }

    var body: some View {
        Button(action: onTap) {
            VStack(spacing: 6) {
                Text(DateUtils.shortItalianWeekdayLabel(day.dayIndexFromMonday))
                    .font(NutriTheme.body(10, weight: .medium))
                    .foregroundColor((day.isToday || day.isSelected) ? NutriTheme.primary : NutriTheme.onSurfaceVariant)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)

                Text("\(day.dayOfMonth)")
                    .font(NutriTheme.mono(13, weight: .bold))
                    .foregroundColor(day.isSelected ? NutriTheme.onPrimaryContainer : NutriTheme.onSurface)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)

                DayStatusIndicator(status: day.status, progressFraction: day.progressFraction)

                Circle()
                    .fill(day.hydrationGoalMet ? NutriTheme.water : .clear)
                    .frame(width: 5, height: 5)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .padding(.horizontal, 2)
            .opacity(day.status == .future ? 0.42 : 1.0)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(day.isSelected ? NutriTheme.primaryContainer.opacity(0.55) : .clear)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(day.isSelected ? NutriTheme.primary : .clear, lineWidth: 1.5)
            )
        }
        .buttonStyle(.plain)
        .disabled(!day.isClickable)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(accessibilityDescription)
        .accessibilityAddTraits(day.isSelected ? [.isButton, .isSelected] : .isButton)
    }
}

private struct DayStatusIndicator: View {
    let status: DailyGoalStatus
    let progressFraction: Double

    var body: some View {
        ZStack {
            switch status {
            case .completed:
                Circle().fill(NutriTheme.gradeA)
                Image(systemName: "checkmark")
                    .font(.system(size: 12, weight: .bold))
                    .foregroundColor(NutriTheme.onGradeA)
            case .exceeded:
                Circle()
                    .fill(NutriTheme.errorContainer)
                    .overlay(Circle().stroke(NutriTheme.error, lineWidth: 1.5))
                Image(systemName: "exclamationmark")
                    .font(.system(size: 12, weight: .bold))
                    .foregroundColor(NutriTheme.error)
            case .inProgress:
                Circle().stroke(NutriTheme.surfaceContainerHighest, lineWidth: 3)
                if progressFraction > 0 {
                    Circle()
                        .trim(from: 0, to: progressFraction)
                        .stroke(NutriTheme.primary, style: StrokeStyle(lineWidth: 3, lineCap: .round))
                        .rotationEffect(.degrees(-90))
                }
            case .partial:
                Circle().stroke(NutriTheme.surfaceContainerHighest, lineWidth: 3)
                if progressFraction > 0 {
                    Circle()
                        .trim(from: 0, to: progressFraction)
                        .stroke(NutriTheme.gradeC, style: StrokeStyle(lineWidth: 3, lineCap: .round))
                        .rotationEffect(.degrees(-90))
                }
            case .noData, .future:
                Circle().stroke(NutriTheme.surfaceContainerHighest, lineWidth: 2)
            }
        }
        .frame(width: 28, height: 28)
    }
}
