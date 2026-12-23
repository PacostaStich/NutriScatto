import SwiftUI
import UIKit

struct HealthScoreGauge: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let score: Int
    let grade: NutriGrade
    @State private var revealed = false

    private var activeColor: Color {
        NutriTheme.gradeColor(grade)
    }

    private var fraction: Double {
        revealed ? Double(min(100, max(0, score))) / 100.0 : 0.0
    }

    var body: some View {
        ZStack {
            Circle()
                .trim(from: 0, to: 260.0 / 360.0)
                .stroke(
                    NutriTheme.surfaceContainerHighest,
                    style: StrokeStyle(lineWidth: 12, lineCap: .round)
                )
                .rotationEffect(.degrees(140))

            Circle()
                .trim(from: 0, to: (260.0 / 360.0) * fraction)
                .stroke(
                    activeColor,
                    style: StrokeStyle(lineWidth: 12, lineCap: .round)
                )
                .rotationEffect(.degrees(140))
                .animation(reduceMotion ? nil : .spring(response: 0.75, dampingFraction: 0.72), value: revealed)

            VStack(spacing: 1) {
                Text("\(score)")
                    .font(NutriTheme.mono(32, weight: .bold))
                    .foregroundColor(activeColor)
                    .minimumScaleFactor(0.75)
                    .lineLimit(1)
                Text("/ 100")
                    .font(NutriTheme.mono(11, weight: .medium))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }
        }
        .frame(width: 126, height: 126)
        .onAppear { revealed = true }
        .onChange(of: score) { _ in
            if reduceMotion {
                revealed = true
            } else {
                revealed = false
                withAnimation { revealed = true }
            }
        }
    }
}

struct NutriGradeStrip: View {
    let activeGrade: NutriGrade

    var body: some View {
        HStack(spacing: 6) {
            ForEach(NutriGrade.allCases, id: \.self) { grade in
                let isActive = (grade == activeGrade)
                let color = NutriTheme.gradeColor(grade)
                ZStack {
                    RoundedRectangle(cornerRadius: isActive ? 14 : 10, style: .continuous)
                        .fill(isActive ? color : color.opacity(0.22))
                    Text(grade.letter)
                        .font(NutriTheme.mono(isActive ? 16 : 13, weight: isActive ? .bold : .semibold))
                        .foregroundColor(isActive ? NutriTheme.onGradeColor(grade) : color)
                        .minimumScaleFactor(0.7)
                }
                .frame(maxWidth: .infinity)
                .frame(height: isActive ? 44 : 32)
                .shadow(color: isActive ? color.opacity(0.28) : .clear, radius: 4, y: 2)
            }
        }
    }
}

struct MacroDistributionBar: View {
    let proteinGrams: Double
    let carbsGrams: Double
    let fatGrams: Double

    private var ratios: (p: Double, c: Double, f: Double) {
        let pKcal = max(0, proteinGrams * 4.0)
        let cKcal = max(0, carbsGrams * 4.0)
        let fKcal = max(0, fatGrams * 9.0)
        let total = max(1.0, pKcal + cKcal + fKcal)
        let p = min(1, max(0, pKcal / total))
        let c = min(1, max(0, cKcal / total))
        let f = min(1, max(0, 1.0 - p - c))
        return (p, c, f)
    }

    var body: some View {
        let r = ratios
        VStack(spacing: 14) {
            GeometryReader { geo in
                let w = geo.size.width
                let h = geo.size.height
                let gap: CGFloat = 3
                HStack(spacing: gap) {
                    if r.p > 0.01 {
                        Capsule()
                            .fill(NutriTheme.protein)
                            .frame(width: max(4, (w - gap * 2) * r.p), height: h)
                    }
                    if r.c > 0.01 {
                        Capsule()
                            .fill(NutriTheme.carbs)
                            .frame(width: max(4, (w - gap * 2) * r.c), height: h)
                    }
                    if r.f > 0.01 {
                        Capsule()
                            .fill(NutriTheme.fat)
                            .frame(maxWidth: .infinity)
                            .frame(height: h)
                    }
                }
                .background(Capsule().fill(NutriTheme.surfaceContainerHighest))
                .clipShape(Capsule())
            }
            .frame(height: 12)

            HStack(spacing: 10) {
                MacroStatTile(
                    label: "Proteine",
                    grams: proteinGrams,
                    percent: Int((r.p * 100).rounded()),
                    accentColor: NutriTheme.protein
                )
                MacroStatTile(
                    label: "Carboidrati",
                    grams: carbsGrams,
                    percent: Int((r.c * 100).rounded()),
                    accentColor: NutriTheme.carbs
                )
                MacroStatTile(
                    label: "Grassi",
                    grams: fatGrams,
                    percent: Int((r.f * 100).rounded()),
                    accentColor: NutriTheme.fat
                )
            }
        }
    }
}

private struct MacroStatTile: View {
    let label: String
    let grams: Double
    let percent: Int
    let accentColor: Color

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(spacing: 6) {
                Circle()
                    .fill(accentColor)
                    .frame(width: 8, height: 8)
                Text(label)
                    .font(NutriTheme.body(11, weight: .medium))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
                    .lineLimit(1)
            }
            Text(NutriFormat.grams(grams))
                .font(NutriTheme.mono(18, weight: .bold))
                .foregroundColor(NutriTheme.onSurface)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
            Text("\(percent)% kcal")
                .font(NutriTheme.mono(11, weight: .medium))
                .foregroundColor(accentColor)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 12)
        .padding(.vertical, 12)
        .background(NutriTheme.surfaceContainerLow)
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}

struct ScanningPhotoPreview: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let image: UIImage
    @State private var sweepProgress: CGFloat = 0.08
    @State private var glowAlpha: Double = 0.6

    var body: some View {
        GeometryReader { geo in
            ZStack {
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
                    .frame(width: geo.size.width, height: geo.size.height)
                    .clipped()

                let lineY = geo.size.height * sweepProgress
                let bandHeight = geo.size.height * 0.22

                LinearGradient(
                    colors: [
                        .clear,
                        NutriTheme.primary.opacity(0.38 * glowAlpha),
                        NutriTheme.primaryContainer.opacity(0.62 * glowAlpha),
                        .clear
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .frame(height: bandHeight)
                .position(x: geo.size.width / 2, y: lineY)

                Rectangle()
                    .fill(Color.white.opacity(0.92))
                    .frame(height: 3)
                    .shadow(color: NutriTheme.primary.opacity(0.6), radius: 6)
                    .position(x: geo.size.width / 2, y: lineY)
            }
        }
        .aspectRatio(4.0 / 3.0, contentMode: .fit)
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        .onAppear {
            if reduceMotion {
                sweepProgress = 0.5
                glowAlpha = 0.75
            } else {
                withAnimation(.easeInOut(duration: 1.9).repeatForever(autoreverses: true)) {
                    sweepProgress = 0.92
                }
                withAnimation(.linear(duration: 1.1).repeatForever(autoreverses: true)) {
                    glowAlpha = 0.95
                }
            }
        }
    }
}

enum CategoryIconHelper {
    static func systemImageName(for category: String) -> String {
        switch category.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() {
        case "bevanda":
            return "cup.and.saucer.fill"
        case "dolce":
            return "birthday.cake.fill"
        case "frutta e verdura":
            return "leaf.fill"
        case "snack":
            return "takeoutbag.and.cup.and.straw.fill"
        default:
            return "fork.knife"
        }
    }
}

struct CategoryPlaceholderBadge: View {
    let category: String
    let size: CGFloat
    let cornerRadius: CGFloat

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                .fill(NutriTheme.primaryContainer)
            Image(systemName: CategoryIconHelper.systemImageName(for: category))
                .font(.system(size: size * 0.40, weight: .semibold))
                .foregroundColor(NutriTheme.onPrimaryContainer)
        }
        .frame(width: size, height: size)
        .accessibilityLabel(category)
    }
}

struct AnalyzingTextMealPreview: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let textInput: TextMealInput
    @State private var ringOpacity: Double = 0.08

    var body: some View {
        ZStack(alignment: .leading) {
            LinearGradient(
                colors: [NutriTheme.heroCanopyStart, NutriTheme.heroCanopyEnd],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )

            GeometryReader { geo in
                let center = CGPoint(x: geo.size.width * 0.88, y: geo.size.height * 0.24)
                let minDim = min(geo.size.width, geo.size.height)
                Circle()
                    .fill(NutriTheme.heroAccentPrimary.opacity(ringOpacity))
                    .frame(width: minDim * 1.30, height: minDim * 1.30)
                    .position(center)
                Circle()
                    .fill(NutriTheme.heroAccentWarm.opacity(ringOpacity * 0.85))
                    .frame(width: minDim * 0.72, height: minDim * 0.72)
                    .position(center)
                Circle()
                    .stroke(NutriTheme.heroAccentPrimary.opacity(ringOpacity + 0.08), lineWidth: 1.4)
                    .frame(width: minDim * 1.0, height: minDim * 1.0)
                    .position(center)
            }

            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 6) {
                    Image(systemName: "square.and.pencil")
                        .font(.system(size: 13, weight: .semibold))
                    Text("Analisi da descrizione")
                        .font(NutriTheme.body(12, weight: .semibold))
                }
                .foregroundColor(.white)
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .background(Color.white.opacity(0.16))
                .clipShape(Capsule())

                Text("“\(textInput.trimmedDescription)”")
                    .font(NutriTheme.display(22, weight: .semibold))
                    .foregroundColor(.white)
                    .lineLimit(4)

                if let quantity = textInput.formatQuantityLabel() {
                    Text(quantity)
                        .font(NutriTheme.mono(13, weight: .semibold))
                        .foregroundColor(.white)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 6)
                        .background(Color.white.opacity(0.14))
                        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                }
            }
            .padding(22)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        .onAppear {
            if reduceMotion {
                ringOpacity = 0.14
            } else {
                withAnimation(.easeInOut(duration: 1.5).repeatForever(autoreverses: true)) {
                    ringOpacity = 0.22
                }
            }
        }
    }
}

struct FlowLayout: Layout {
    var spacing: CGFloat = 8
    var lineSpacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? .infinity
        var currentX: CGFloat = 0
        var currentY: CGFloat = 0
        var rowHeight: CGFloat = 0
        var usedWidth: CGFloat = 0

        for subview in subviews {
            let size = subview.sizeThatFits(.unspecified)
            if currentX + size.width > maxWidth, currentX > 0 {
                currentX = 0
                currentY += rowHeight + lineSpacing
                rowHeight = 0
            }
            currentX += size.width + spacing
            usedWidth = max(usedWidth, currentX - spacing)
            rowHeight = max(rowHeight, size.height)
        }
        return CGSize(width: min(maxWidth, usedWidth), height: currentY + rowHeight)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var currentX = bounds.minX
        var currentY = bounds.minY
        var rowHeight: CGFloat = 0

        for subview in subviews {
            let size = subview.sizeThatFits(.unspecified)
            if currentX + size.width > bounds.maxX, currentX > bounds.minX {
                currentX = bounds.minX
                currentY += rowHeight + lineSpacing
                rowHeight = 0
            }
            subview.place(
                at: CGPoint(x: currentX, y: currentY),
                proposal: ProposedViewSize(width: size.width, height: size.height)
            )
            currentX += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
    }
}
