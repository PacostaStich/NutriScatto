import SwiftUI

struct HydrationDashboardMiniStrip: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let waterGlasses: Int
    let targetGlasses: Int

    private var safeTarget: Int { max(1, targetGlasses) }
    private var reached: Bool { waterGlasses >= safeTarget }
    private var ratio: Double { min(1.0, max(0.0, Double(waterGlasses) / Double(safeTarget))) }
    private var barColor: Color { reached ? NutriTheme.gradeA : NutriTheme.water }

    var body: some View {
        VStack(spacing: 8) {
            HStack {
                HStack(spacing: 6) {
                    Image(systemName: "drop.fill")
                        .font(.system(size: 13))
                        .foregroundColor(barColor)
                    Text("Idratazione")
                        .font(NutriTheme.body(12, weight: .medium))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
                Spacer()
                HStack(spacing: 8) {
                    Text("\(waterGlasses)/\(safeTarget) bicchieri")
                        .font(NutriTheme.mono(12, weight: .bold))
                        .foregroundColor(reached ? NutriTheme.gradeA : NutriTheme.onSurface)
                    Text("\(NutriFormat.waterLitersItalian(glasses: waterGlasses)) L")
                        .font(NutriTheme.mono(11, weight: .medium))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
            }

            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule().fill(NutriTheme.surfaceContainerHighest)
                    Capsule()
                        .fill(barColor)
                        .frame(width: geo.size.width * ratio)
                        .animation(reduceMotion ? nil : .spring(response: 0.4, dampingFraction: 0.85), value: ratio)
                }
            }
            .frame(height: 6)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .background(NutriTheme.surfaceContainerLow)
        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
    }
}

struct HydrationCounterCard: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let glassesCount: Int
    let targetGlasses: Int
    let reminderEnabled: Bool
    let reminderIntervalMinutes: Int
    let onDecrement: () -> Void
    let onIncrement: () -> Void
    let onOpenSettings: () -> Void

    private var safeTarget: Int { max(1, targetGlasses) }
    private var goalReached: Bool { glassesCount >= safeTarget }
    private var accentColor: Color { goalReached ? NutriTheme.gradeA : NutriTheme.water }
    private var onAccentColor: Color { goalReached ? NutriTheme.onGradeA : NutriTheme.onWater }
    private var accentSurface: Color { goalReached ? NutriTheme.positiveSurface : NutriTheme.waterSurface }
    private var onAccentSurface: Color { goalReached ? NutriTheme.onPositiveSurface : NutriTheme.onWaterSurface }
    private var ratio: Double { min(1.0, max(0.0, Double(glassesCount) / Double(safeTarget))) }

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(spacing: 10) {
                ZStack {
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(accentSurface)
                    Image(systemName: "drop.fill")
                        .font(.system(size: 17))
                        .foregroundColor(accentColor)
                }
                .frame(width: 38, height: 38)

                Text("Idratazione")
                    .font(NutriTheme.body(16, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)

                Spacer()

                if reminderEnabled {
                    Button(action: onOpenSettings) {
                        HStack(spacing: 4) {
                            Image(systemName: "bell.badge.fill")
                                .font(.system(size: 11))
                                .foregroundColor(NutriTheme.water)
                            Text("Ogni \(HydrationReminderInterval.fromMinutes(reminderIntervalMinutes).label)")
                                .font(NutriTheme.body(11, weight: .semibold))
                                .foregroundColor(NutriTheme.onWaterSurface)
                        }
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(NutriTheme.waterSurface)
                        .clipShape(Capsule())
                    }
                }
            }

            if safeTarget <= 12 {
                HStack(spacing: 5) {
                    ForEach(0..<safeTarget, id: \.self) { index in
                        let filled = index < glassesCount
                        Capsule()
                            .fill(filled ? accentColor : NutriTheme.surfaceContainerHighest)
                            .frame(height: 10)
                            .animation(reduceMotion ? nil : .easeInOut(duration: 0.2), value: glassesCount)
                    }
                }
            } else {
                GeometryReader { geo in
                    ZStack(alignment: .leading) {
                        Capsule().fill(NutriTheme.surfaceContainerHighest)
                        Capsule()
                            .fill(accentColor)
                            .frame(width: geo.size.width * ratio)
                            .animation(reduceMotion ? nil : .spring(response: 0.4, dampingFraction: 0.85), value: ratio)
                    }
                }
                .frame(height: 10)
            }

            HStack {
                Button(action: onDecrement) {
                    Image(systemName: "minus")
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundColor(glassesCount > 0 ? NutriTheme.onSurface : NutriTheme.onSurfaceVariant.opacity(0.4))
                        .frame(width: 48, height: 48)
                        .background(glassesCount > 0 ? NutriTheme.surfaceContainerHigh : NutriTheme.surfaceContainerLow)
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .disabled(glassesCount <= 0)
                .accessibilityLabel("Rimuovi un bicchiere")

                Spacer()

                VStack(spacing: 3) {
                    Text("\(glassesCount)/\(safeTarget) bicchieri")
                        .font(NutriTheme.mono(16, weight: .bold))
                        .foregroundColor(accentColor)
                    Text("\(NutriFormat.waterLitersItalian(glasses: glassesCount)) / \(NutriFormat.waterLitersItalian(glasses: safeTarget)) L")
                        .font(NutriTheme.mono(11, weight: .medium))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                    if goalReached {
                        HStack(spacing: 4) {
                            Image(systemName: "checkmark.circle.fill")
                                .font(.system(size: 12))
                                .foregroundColor(NutriTheme.gradeA)
                            Text("Obiettivo acqua raggiunto")
                                .font(NutriTheme.body(11, weight: .semibold))
                                .foregroundColor(onAccentSurface)
                        }
                        .padding(.top, 2)
                    }
                }

                Spacer()

                Button(action: onIncrement) {
                    Image(systemName: "plus")
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundColor(glassesCount < NutriConstants.maxDailyWaterGlasses ? onAccentColor : NutriTheme.onSurfaceVariant.opacity(0.4))
                        .frame(width: 48, height: 48)
                        .background(glassesCount < NutriConstants.maxDailyWaterGlasses ? accentColor : NutriTheme.surfaceContainerLow)
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .disabled(glassesCount >= NutriConstants.maxDailyWaterGlasses)
                .accessibilityLabel("Aggiungi un bicchiere")
            }
        }
        .padding(16)
        .nutriCard(cornerRadius: 22)
    }
}
