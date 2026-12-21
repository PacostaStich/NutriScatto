import SwiftUI

struct NotificationOnboardingSheet: View {
    let onEnableClick: () -> Void
    let onSkipClick: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            HStack(spacing: 14) {
                ZStack {
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(NutriTheme.primaryContainer)
                    Image(systemName: "bell.badge.fill")
                        .font(.system(size: 22))
                        .foregroundColor(NutriTheme.onPrimaryContainer)
                }
                .frame(width: 48, height: 48)

                Text("Attiva le notifiche")
                    .font(NutriTheme.display(22, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
            }

            Text("NutriScatto può inviarti promemoria mirati per aiutarti a restare costante:")
                .font(NutriTheme.body(15))
                .foregroundColor(NutriTheme.onSurfaceVariant)

            VStack(spacing: 10) {
                NotificationInfoRow(
                    icon: "sun.max.fill",
                    tint: NutriTheme.primary,
                    title: "Promemoria mattutino",
                    description: "Ogni mattina (alle 7:00 nei giorni feriali e alle 9:00 nel weekend) per ricordarti di registrare cibi e bevande."
                )
                NotificationInfoRow(
                    icon: "drop.fill",
                    tint: NutriTheme.water,
                    title: "Promemoria acqua (opzionale)",
                    description: "Notifiche periodiche durante il giorno per raggiungere il tuo obiettivo di bicchieri d'acqua, attivabili dagli obiettivi giornalieri."
                )
            }

            Spacer(minLength: 8)

            VStack(spacing: 8) {
                Button(action: onEnableClick) {
                    Text("Attiva notifiche")
                        .font(NutriTheme.body(16, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .background(NutriTheme.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                }

                Button(action: onSkipClick) {
                    Text("Non ora")
                        .font(NutriTheme.body(15, weight: .semibold))
                        .foregroundColor(NutriTheme.primary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 44)
                }
            }
        }
        .padding(24)
        .background(NutriTheme.surfaceContainerLowest.ignoresSafeArea())
        .presentationDetents([.medium])
        .interactiveDismissDisabled(true)
    }
}

private struct NotificationInfoRow: View {
    let icon: String
    let tint: Color
    let title: String
    let description: String

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: icon)
                .font(.system(size: 20))
                .foregroundColor(tint)
                .padding(.top, 2)
            VStack(alignment: .leading, spacing: 3) {
                Text(title)
                    .font(NutriTheme.body(14, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                Text(description)
                    .font(NutriTheme.body(13))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(NutriTheme.surfaceContainerLow)
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}
