import SwiftUI
import UIKit

extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }

    static func adaptive(light: UInt32, dark: UInt32) -> Color {
        Color(uiColor: UIColor { traits in
            let hex = traits.userInterfaceStyle == .dark ? dark : light
            let r = CGFloat((hex >> 16) & 0xFF) / 255.0
            let g = CGFloat((hex >> 8) & 0xFF) / 255.0
            let b = CGFloat(hex & 0xFF) / 255.0
            return UIColor(red: r, green: g, blue: b, alpha: 1.0)
        })
    }
}

enum NutriTheme {
    // Primary — Forest / Mint
    static let primary = Color.adaptive(light: 0x1E4D3B, dark: 0x8BD3AE)
    static let onPrimary = Color.adaptive(light: 0xFFFFFF, dark: 0x063825)
    static let primaryContainer = Color.adaptive(light: 0xD6EDE1, dark: 0x154734)
    static let onPrimaryContainer = Color.adaptive(light: 0x0A2A1E, dark: 0xD6EDE1)

    // Secondary — Terracotta / Peach
    static let secondary = Color.adaptive(light: 0xB34D1C, dark: 0xFFB693)
    static let onSecondary = Color.adaptive(light: 0xFFFFFF, dark: 0x5A2104)
    static let secondaryContainer = Color.adaptive(light: 0xFFE2D3, dark: 0x7A320D)
    static let onSecondaryContainer = Color.adaptive(light: 0x3E1603, dark: 0xFFE2D3)

    // Tertiary — Olive / Moss
    static let tertiary = Color.adaptive(light: 0x5A6D3C, dark: 0xC0D09D)
    static let tertiaryContainer = Color.adaptive(light: 0xDDE8C6, dark: 0x415026)
    static let onTertiaryContainer = Color.adaptive(light: 0x1A2609, dark: 0xDDE8C6)

    // Surfaces — Alabaster / Deep Botanical Slate
    static let background = Color.adaptive(light: 0xFAF8F4, dark: 0x111613)
    static let onBackground = Color.adaptive(light: 0x1A1D1A, dark: 0xEAECE8)
    static let surfaceContainerLowest = Color.adaptive(light: 0xFFFFFF, dark: 0x0C100E)
    static let surfaceContainerLow = Color.adaptive(light: 0xF5F1EA, dark: 0x171E1A)
    static let surfaceContainer = Color.adaptive(light: 0xEFEAE0, dark: 0x1D2520)
    static let surfaceContainerHigh = Color.adaptive(light: 0xE8E2D6, dark: 0x26302A)
    static let surfaceContainerHighest = Color.adaptive(light: 0xE1DACD, dark: 0x313C35)
    static let onSurface = Color.adaptive(light: 0x1A1D1A, dark: 0xEAECE8)
    static let onSurfaceVariant = Color.adaptive(light: 0x4B524C, dark: 0xB5BEB7)
    static let outline = Color.adaptive(light: 0x7B827B, dark: 0x88928A)
    static let outlineVariant = Color.adaptive(light: 0xD4CEC2, dark: 0x39443D)

    // Error
    static let error = Color.adaptive(light: 0xBA2D25, dark: 0xFFB4AB)
    static let onError = Color.adaptive(light: 0xFFFFFF, dark: 0x690005)
    static let errorContainer = Color.adaptive(light: 0xFFDAD6, dark: 0x93000A)
    static let onErrorContainer = Color.adaptive(light: 0x410002, dark: 0xFFDAD6)

    // Nutri-Score Palette (adaptive for light & dark contrast parity with Android)
    static let gradeA = Color.adaptive(light: 0x1B7F4B, dark: 0x4CC682)
    static let gradeB = Color.adaptive(light: 0x5D9E31, dark: 0x8FD15E)
    static let gradeC = Color.adaptive(light: 0xD99B16, dark: 0xF2BE42)
    static let gradeD = Color.adaptive(light: 0xE06D22, dark: 0xF39353)
    static let gradeE = Color.adaptive(light: 0xC93B2B, dark: 0xEF6C5E)

    static let onGradeA = Color.adaptive(light: 0xFFFFFF, dark: 0x052816)
    static let onGradeB = Color.adaptive(light: 0x112206, dark: 0x132605)
    static let onGradeC = Color.adaptive(light: 0x241700, dark: 0x261A00)
    static let onGradeD = Color.adaptive(light: 0x240E02, dark: 0x291203)
    static let onGradeE = Color.adaptive(light: 0xFFFFFF, dark: 0x2A0906)

    // Positive & Caution Surfaces
    static let positiveSurface = Color.adaptive(light: 0xE3F3EA, dark: 0x143325)
    static let onPositiveSurface = Color.adaptive(light: 0x0C3A23, dark: 0xC9F0D9)
    static let cautionSurface = Color.adaptive(light: 0xFFF1E3, dark: 0x3C2611)
    static let onCautionSurface = Color.adaptive(light: 0x4A2504, dark: 0xFFDDBB)

    // Macro Palette
    static let protein = Color.adaptive(light: 0x1B7A6E, dark: 0x5FD3C4)
    static let carbs = Color.adaptive(light: 0xD47E1E, dark: 0xF3B45A)
    static let fat = Color.adaptive(light: 0xC24F45, dark: 0xF28B82)

    // Hydration Palette
    static let water = Color.adaptive(light: 0x1A73A7, dark: 0x68C3F5)
    static let onWater = Color.adaptive(light: 0xFFFFFF, dark: 0x042436)
    static let waterSurface = Color.adaptive(light: 0xE3F2FA, dark: 0x122C3C)
    static let onWaterSurface = Color.adaptive(light: 0x0A334E, dark: 0xC5E8FA)

    // Hero Editorial Canopy
    static let heroCanopyStart = Color.adaptive(light: 0x194233, dark: 0x132E23)
    static let heroCanopyEnd = Color.adaptive(light: 0x2B674F, dark: 0x1F4B3A)
    static let heroAccentPrimary = Color(hex: 0xA7E3C5)
    static let heroAccentWarm = Color(hex: 0xFFC8A2)

    static func gradeColor(_ grade: NutriGrade) -> Color {
        switch grade {
        case .a: return gradeA
        case .b: return gradeB
        case .c: return gradeC
        case .d: return gradeD
        case .e: return gradeE
        }
    }

    static func onGradeColor(_ grade: NutriGrade) -> Color {
        switch grade {
        case .a: return onGradeA
        case .b: return onGradeB
        case .c: return onGradeC
        case .d: return onGradeD
        case .e: return onGradeE
        }
    }

    private static func inferredTextStyle(for size: CGFloat) -> Font.TextStyle {
        switch size {
        case 28...: return .title
        case 22..<28: return .title2
        case 19..<22: return .title3
        case 16..<19: return .headline
        case 14..<16: return .body
        case 12..<14: return .footnote
        default: return .caption
        }
    }

    private static func uiTextStyle(for textStyle: Font.TextStyle) -> UIFont.TextStyle {
        switch textStyle {
        case .largeTitle: return .largeTitle
        case .title: return .title1
        case .title2: return .title2
        case .title3: return .title3
        case .headline: return .headline
        case .subheadline: return .subheadline
        case .callout: return .callout
        case .footnote: return .footnote
        case .caption: return .caption1
        case .caption2: return .caption2
        default: return .body
        }
    }

    // Typography helpers (custom bundled fonts with Dynamic Type support and safe fallbacks)
    static func display(
        _ size: CGFloat,
        weight: Font.Weight = .semibold,
        relativeTo textStyle: Font.TextStyle? = nil
    ) -> Font {
        let style = textStyle ?? inferredTextStyle(for: size)
        if UIFont(name: "Fraunces", size: size) != nil {
            return .custom("Fraunces", size: size, relativeTo: style).weight(weight)
        }
        let scaledSize = UIFontMetrics(forTextStyle: uiTextStyle(for: style)).scaledValue(for: size)
        return .system(size: scaledSize, weight: weight, design: .serif)
    }

    static func body(
        _ size: CGFloat,
        weight: Font.Weight = .regular,
        relativeTo textStyle: Font.TextStyle? = nil
    ) -> Font {
        let style = textStyle ?? inferredTextStyle(for: size)
        if UIFont(name: "Plus Jakarta Sans", size: size) != nil {
            return .custom("Plus Jakarta Sans", size: size, relativeTo: style).weight(weight)
        }
        let scaledSize = UIFontMetrics(forTextStyle: uiTextStyle(for: style)).scaledValue(for: size)
        return .system(size: scaledSize, weight: weight, design: .rounded)
    }

    static func mono(
        _ size: CGFloat,
        weight: Font.Weight = .semibold,
        relativeTo textStyle: Font.TextStyle? = nil
    ) -> Font {
        let style = textStyle ?? inferredTextStyle(for: size)
        if UIFont(name: "JetBrains Mono", size: size) != nil {
            return .custom("JetBrains Mono", size: size, relativeTo: style).weight(weight)
        }
        let scaledSize = UIFontMetrics(forTextStyle: uiTextStyle(for: style)).scaledValue(for: size)
        return .system(size: scaledSize, weight: weight, design: .monospaced)
    }
}

struct NutriCardStyle: ViewModifier {
    var cornerRadius: CGFloat = 24
    var background: Color = NutriTheme.surfaceContainerLowest

    func body(content: Content) -> some View {
        content
            .background(background)
            .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .stroke(NutriTheme.outlineVariant.opacity(0.28), lineWidth: 0.75)
            )
            .shadow(color: Color.black.opacity(0.035), radius: 8, x: 0, y: 2)
    }
}

extension View {
    func nutriCard(cornerRadius: CGFloat = 24, background: Color = NutriTheme.surfaceContainerLowest) -> some View {
        modifier(NutriCardStyle(cornerRadius: cornerRadius, background: background))
    }
}
