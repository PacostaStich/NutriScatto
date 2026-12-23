import SwiftUI
import UIKit

struct DailyGoalDashboardCard: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let goal: DailyGoal
    let totals: DailyTotals
    let isToday: Bool
    var selectedDayLabel: String? = nil
    let onEditGoalClick: () -> Void

    private var targetKcal: Int { max(1, goal.caloriesTarget) }
    private var rawRatio: Double { Double(totals.caloriesKcal) / Double(targetKcal) }
    private var clampedProgress: Double { min(1.0, max(0.0, rawRatio)) }

    private var isExceeded: Bool { totals.caloriesKcal > targetKcal }
    private var isReached: Bool { totals.caloriesKcal == targetKcal }
    private var isApproaching: Bool { !isExceeded && !isReached && rawRatio >= 0.85 }

    private var ringColor: Color {
        if isExceeded { return NutriTheme.error }
        if isReached || isApproaching { return NutriTheme.gradeD }
        return NutriTheme.primary
    }

    private var statusBg: Color {
        if isExceeded { return NutriTheme.errorContainer }
        if isReached || isApproaching { return NutriTheme.cautionSurface }
        return NutriTheme.positiveSurface
    }

    private var statusFg: Color {
        if isExceeded { return NutriTheme.onErrorContainer }
        if isReached || isApproaching { return NutriTheme.onCautionSurface }
        return NutriTheme.onPositiveSurface
    }

    private var statusLabel: String {
        if isExceeded {
            return "+\(totals.caloriesKcal - targetKcal) kcal oltre il limite"
        } else if isReached {
            return "Obiettivo raggiunto"
        } else {
            return "\(max(0, targetKcal - totals.caloriesKcal)) kcal rimanenti"
        }
    }

    private var titleText: String {
        if isToday { return "Obiettivo di oggi" }
        if let label = selectedDayLabel, !label.isEmpty {
            return "Riepilogo · \(label)"
        }
        return "Riepilogo del giorno"
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack {
                Text(titleText)
                    .font(NutriTheme.display(20, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                Spacer()
                Button(action: onEditGoalClick) {
                    Image(systemName: "slider.horizontal.3")
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundColor(NutriTheme.onSecondaryContainer)
                        .frame(width: 44, height: 44)
                        .background(NutriTheme.secondaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .accessibilityLabel("Personalizza")
            }

            HStack(spacing: 18) {
                ZStack {
                    Circle()
                        .stroke(NutriTheme.surfaceContainerHighest, lineWidth: 10)
                    Circle()
                        .trim(from: 0, to: clampedProgress)
                        .stroke(ringColor, style: StrokeStyle(lineWidth: 10, lineCap: .round))
                        .rotationEffect(.degrees(-90))
                        .animation(reduceMotion ? nil : .spring(response: 0.55, dampingFraction: 0.85), value: clampedProgress)
                    VStack(spacing: 0) {
                        Text("\(Int((rawRatio * 100.0).rounded()))%")
                            .font(NutriTheme.mono(19, weight: .bold))
                            .foregroundColor(ringColor)
                        Text("kcal")
                            .font(NutriTheme.mono(10, weight: .medium))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                    }
                }
                .frame(width: 96, height: 96)

                VStack(alignment: .leading, spacing: 8) {
                    Text("\(totals.caloriesKcal) / \(targetKcal) kcal")
                        .font(NutriTheme.mono(20, weight: .bold))
                        .foregroundColor(NutriTheme.onSurface)
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)

                    Text(statusLabel)
                        .font(NutriTheme.body(12, weight: .semibold))
                        .foregroundColor(statusFg)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 6)
                        .background(statusBg)
                        .clipShape(Capsule())
                }
                Spacer(minLength: 0)
            }

            HStack(spacing: 10) {
                MacroGoalMiniBar(
                    label: "Proteine",
                    consumed: totals.proteinGrams,
                    target: goal.proteinTargetGrams,
                    accent: NutriTheme.protein
                )
                MacroGoalMiniBar(
                    label: "Carboidrati",
                    consumed: totals.carbsGrams,
                    target: goal.carbsTargetGrams,
                    accent: NutriTheme.carbs
                )
                MacroGoalMiniBar(
                    label: "Grassi",
                    consumed: totals.fatGrams,
                    target: goal.fatTargetGrams,
                    accent: NutriTheme.fat
                )
            }

            if !goal.isCustomized {
                Text("Valori di riferimento standard: personalizzali per stime su misura.")
                    .font(NutriTheme.body(12))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }
        }
        .padding(18)
        .nutriCard(cornerRadius: 24)
    }
}

private struct MacroGoalMiniBar: View {
    let label: String
    let consumed: Double
    let target: Int
    let accent: Color

    private var safeTarget: Int { max(1, target) }
    private var ratio: Double { min(1.0, max(0.0, consumed / Double(safeTarget))) }
    private var exceeded: Bool { consumed > Double(safeTarget) }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .font(NutriTheme.body(11, weight: .medium))
                .foregroundColor(NutriTheme.onSurfaceVariant)
                .lineLimit(1)
            Text("\(Int(consumed.rounded()))/\(safeTarget)g")
                .font(NutriTheme.mono(12, weight: .bold))
                .foregroundColor(exceeded ? NutriTheme.error : NutriTheme.onSurface)
                .lineLimit(1)
                .minimumScaleFactor(0.75)
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule()
                        .fill(NutriTheme.surfaceContainerHighest)
                    Capsule()
                        .fill(exceeded ? NutriTheme.error : accent)
                        .frame(width: geo.size.width * ratio)
                }
            }
            .frame(height: 6)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(10)
        .background(NutriTheme.surfaceContainerLow)
        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
    }
}

struct GoalImpactBanner: View {
    let impact: GoalImpactAssessment
    let isLoggedAtCurrentPortion: Bool
    var targetDayLabel: String? = nil
    let onRemoveFromDiaryClick: () -> Void

    private var customDayLabel: String? {
        guard let label = targetDayLabel, !label.isEmpty else { return nil }
        return label
    }

    var body: some View {
        if isLoggedAtCurrentPortion {
            HStack(spacing: 12) {
                Image(systemName: "checkmark.circle.fill")
                    .font(.system(size: 22))
                    .foregroundColor(NutriTheme.gradeA)
                VStack(alignment: .leading, spacing: 2) {
                    Text(
                        customDayLabel.map { "Aggiunto al diario di \($0) (+\(impact.addedCalories) kcal)" }
                            ?? "Aggiunto al diario di oggi (+\(impact.addedCalories) kcal)"
                    )
                        .font(NutriTheme.body(13, weight: .semibold))
                        .foregroundColor(NutriTheme.onPositiveSurface)
                    Text("\(impact.projectedCalories) / \(impact.targetCalories) kcal")
                        .font(NutriTheme.mono(12, weight: .medium))
                        .foregroundColor(NutriTheme.onPositiveSurface.opacity(0.85))
                }
                Spacer()
                Button("Rimuovi") {
                    onRemoveFromDiaryClick()
                }
                .font(NutriTheme.body(13, weight: .semibold))
                .foregroundColor(NutriTheme.onPositiveSurface)
            }
            .padding(14)
            .background(NutriTheme.positiveSurface)
            .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
        } else {
            let (bg, fg, accent, icon, title) = style(for: impact.alertLevel)
            let targetFloat = Double(max(1, impact.targetCalories))
            let existingRatio = min(1.0, max(0.0, Double(impact.currentCalories) / targetFloat))
            let projectedRatio = min(1.0, max(0.0, Double(impact.projectedCalories) / targetFloat))

            VStack(alignment: .leading, spacing: 10) {
                HStack(spacing: 10) {
                    Image(systemName: icon)
                        .font(.system(size: 20, weight: .semibold))
                        .foregroundColor(accent)
                    Text(title)
                        .font(NutriTheme.body(15, weight: .semibold))
                        .foregroundColor(fg)
                }

                Text("\(customDayLabel ?? "Oggi"): \(impact.currentCalories) + \(impact.addedCalories) = \(impact.projectedCalories) / \(impact.targetCalories) kcal")
                    .font(NutriTheme.mono(13, weight: .bold))
                    .foregroundColor(fg)

                GeometryReader { geo in
                    ZStack(alignment: .leading) {
                        Capsule().fill(fg.opacity(0.14))
                        Capsule()
                            .fill(accent)
                            .frame(width: geo.size.width * projectedRatio)
                        Capsule()
                            .fill(fg.opacity(0.5))
                            .frame(width: geo.size.width * existingRatio)
                    }
                }
                .frame(height: 10)

                Text(
                    impact.overByCalories > 0
                        ? "+\(impact.overByCalories) kcal oltre l'obiettivo"
                        : "Resteranno \(impact.remainingAfterCalories) kcal disponibili"
                )
                .font(NutriTheme.body(13))
                .foregroundColor(fg)

                if !impact.exceededMacroNames.isEmpty {
                    Text("Superamento macro: \(impact.exceededMacroNames.joined(separator: ", "))")
                        .font(NutriTheme.body(12, weight: .medium))
                        .foregroundColor(fg)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(accent.opacity(0.16))
                        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                }
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(bg)
            .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
        }
    }

    private func style(for level: GoalAlertLevel) -> (Color, Color, Color, String, String) {
        switch level {
        case .alreadyReached:
            return (
                NutriTheme.errorContainer,
                NutriTheme.onErrorContainer,
                NutriTheme.error,
                "exclamationmark.circle.fill",
                "Obiettivo giornaliero già raggiunto"
            )
        case .willExceed:
            return (
                NutriTheme.cautionSurface,
                NutriTheme.onCautionSurface,
                NutriTheme.gradeD,
                "exclamationmark.triangle.fill",
                "Con questo alimento superi l'obiettivo"
            )
        case .approaching:
            return (
                NutriTheme.cautionSurface,
                NutriTheme.onCautionSurface,
                NutriTheme.gradeC,
                "info.circle.fill",
                "Ti avvicini al limite giornaliero"
            )
        case .safe:
            return (
                NutriTheme.positiveSurface,
                NutriTheme.onPositiveSurface,
                NutriTheme.gradeA,
                "checkmark.circle.fill",
                customDayLabel.map { "Rientra nell'obiettivo di \($0)" } ?? "Rientra nel tuo obiettivo di oggi"
            )
        }
    }
}

struct FoodLogEntryCard: View {
    let entry: FoodLogEntry
    let onEdit: () -> Void
    let onDelete: () -> Void
    var onCopyToToday: (() -> Void)? = nil

    var body: some View {
        let thumb = ImageUtils.loadThumbnail(fileName: entry.thumbnailFileName)
        let badgeColor = NutriTheme.gradeColor(entry.nutriGrade)

        VStack(spacing: 0) {
            HStack(spacing: 12) {
                Button(action: onEdit) {
                    HStack(spacing: 12) {
                        if let thumb {
                            Image(uiImage: thumb)
                                .resizable()
                                .scaledToFill()
                                .frame(width: 58, height: 58)
                                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                        } else {
                            CategoryPlaceholderBadge(
                                category: entry.category,
                                size: 58,
                                cornerRadius: 14
                            )
                        }

                        VStack(alignment: .leading, spacing: 4) {
                            Text(entry.foodName)
                                .font(NutriTheme.body(15, weight: .semibold))
                                .foregroundColor(NutriTheme.onSurface)
                                .lineLimit(1)
                            Text("\(entry.caloriesKcal) kcal")
                                .font(NutriTheme.mono(12, weight: .bold))
                                .foregroundColor(NutriTheme.secondary)
                                .lineLimit(1)
                        }

                        Spacer(minLength: 4)

                        Text(entry.nutriGrade.letter)
                            .font(NutriTheme.mono(14, weight: .bold))
                            .foregroundColor(NutriTheme.onGradeColor(entry.nutriGrade))
                            .minimumScaleFactor(0.7)
                            .frame(width: 34, height: 34)
                            .background(badgeColor)
                            .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)

                Button(action: onDelete) {
                    Image(systemName: "trash")
                        .font(.system(size: 15))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                        .frame(width: 44, height: 44)
                        .contentShape(Rectangle())
                }
                .accessibilityLabel("Rimuovi dal diario")
            }
            .padding(.leading, 12)
            .padding(.vertical, 12)
            .padding(.trailing, 6)

            if let onCopyToToday {
                Divider()
                    .overlay(NutriTheme.outlineVariant.opacity(0.4))
                    .padding(.horizontal, 12)

                HStack {
                    Spacer()
                    Button(action: onCopyToToday) {
                        HStack(spacing: 6) {
                            Image(systemName: "doc.on.doc")
                                .font(.system(size: 12, weight: .semibold))
                            Text("Copia in oggi")
                                .font(NutriTheme.body(12, weight: .semibold))
                        }
                        .foregroundColor(NutriTheme.onPrimaryContainer)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 10)
                        .frame(minHeight: 44)
                        .background(NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
            }
        }
        .nutriCard(cornerRadius: 20)
    }
}
