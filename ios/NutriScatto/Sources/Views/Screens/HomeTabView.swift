import SwiftUI

struct HomeTabView: View {
    let recentScans: [FoodAnalysisResult]
    let bannerMessage: String?
    let onTakePhotoClick: () -> Void
    let onPickGalleryClick: () -> Void
    let onWriteMealClick: () -> Void
    let onOpenRecentScan: (FoodAnalysisResult) -> Void
    let onRemoveRecentScan: (String) -> Void
    let onDismissBanner: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                brandHeader

                if let message = bannerMessage, !message.isEmpty {
                    infoBanner(message: message)
                }

                homeCaptureActions

                HStack {
                    Text("Analisi recenti")
                        .font(NutriTheme.display(22, weight: .semibold))
                        .foregroundColor(NutriTheme.onBackground)
                    Spacer()
                    if !recentScans.isEmpty {
                        Text("\(recentScans.count) analizzati")
                            .font(NutriTheme.body(12, weight: .semibold))
                            .foregroundColor(NutriTheme.onPrimaryContainer)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 5)
                            .background(NutriTheme.primaryContainer)
                            .clipShape(Capsule())
                    }
                }

                if recentScans.isEmpty {
                    emptyRecentScansCard
                } else {
                    VStack(spacing: 12) {
                        ForEach(recentScans) { scan in
                            RecentScanCard(
                                scan: scan,
                                onTap: { onOpenRecentScan(scan) },
                                onDelete: { onRemoveRecentScan(scan.id) }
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
    }

    private var brandHeader: some View {
        Text("NutriScatto")
            .font(NutriTheme.display(28, weight: .semibold))
            .foregroundColor(NutriTheme.onBackground)
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func infoBanner(message: String) -> some View {
        HStack(spacing: 10) {
            Image(systemName: "info.circle")
                .font(.system(size: 18))
                .foregroundColor(NutriTheme.onSecondaryContainer)
            Text(message)
                .font(NutriTheme.body(13))
                .foregroundColor(NutriTheme.onSecondaryContainer)
            Spacer()
            Button(action: onDismissBanner) {
                Image(systemName: "xmark")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(NutriTheme.onSecondaryContainer)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel("Chiudi")
        }
        .padding(.leading, 16)
        .padding(.vertical, 10)
        .padding(.trailing, 8)
        .background(NutriTheme.secondaryContainer)
        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
    }

    private var homeCaptureActions: some View {
        VStack(spacing: 12) {
            Button(action: onTakePhotoClick) {
                HStack(spacing: 16) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(NutriTheme.primary)
                        Image(systemName: "camera.fill")
                            .font(.system(size: 20, weight: .semibold))
                            .foregroundColor(NutriTheme.onPrimary)
                    }
                    .frame(width: 52, height: 52)

                    VStack(alignment: .leading, spacing: 2) {
                        Text("Scatta foto")
                            .font(NutriTheme.display(20, weight: .semibold))
                            .foregroundColor(NutriTheme.onSurface)
                        Text("Inquadra piatto o bevanda")
                            .font(NutriTheme.body(13))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                    }

                    Spacer(minLength: 4)

                    ZStack {
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .fill(NutriTheme.surfaceContainerLowest.opacity(0.72))
                        Image(systemName: "arrow.right")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundColor(NutriTheme.primary)
                    }
                    .frame(width: 36, height: 36)
                }
                .padding(.horizontal, 18)
                .padding(.vertical, 20)
                .frame(maxWidth: .infinity, minHeight: 96, alignment: .leading)
                .background(
                    ZStack {
                        LinearGradient(
                            colors: [
                                NutriTheme.primaryContainer,
                                NutriTheme.secondaryContainer.opacity(0.65)
                            ],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                        RadialGradient(
                            colors: [NutriTheme.secondary.opacity(0.16), .clear],
                            center: UnitPoint(x: 0.92, y: 0.15),
                            startRadius: 0,
                            endRadius: 180
                        )
                        RadialGradient(
                            colors: [NutriTheme.primary.opacity(0.14), .clear],
                            center: UnitPoint(x: 0.12, y: 0.95),
                            startRadius: 0,
                            endRadius: 150
                        )
                    }
                )
                .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 24, style: .continuous)
                        .stroke(NutriTheme.primary.opacity(0.14), lineWidth: 1)
                )
            }
            .buttonStyle(.plain)

            HStack(spacing: 12) {
                secondaryCaptureTile(
                    icon: "photo.on.rectangle.angled",
                    label: "Galleria",
                    badgeBg: NutriTheme.primaryContainer,
                    badgeFg: NutriTheme.onPrimaryContainer,
                    action: onPickGalleryClick
                )
                secondaryCaptureTile(
                    icon: "square.and.pencil",
                    label: "Scrivi pasto",
                    badgeBg: NutriTheme.secondaryContainer,
                    badgeFg: NutriTheme.onSecondaryContainer,
                    action: onWriteMealClick
                )
            }
        }
    }

    private func secondaryCaptureTile(
        icon: String,
        label: String,
        badgeBg: Color,
        badgeFg: Color,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 12) {
                ZStack {
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(badgeBg)
                    Image(systemName: icon)
                        .font(.system(size: 17, weight: .semibold))
                        .foregroundColor(badgeFg)
                }
                .frame(width: 40, height: 40)

                Text(label)
                    .font(NutriTheme.body(15, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                    .lineLimit(2)
                    .minimumScaleFactor(0.85)
            }
            .frame(maxWidth: .infinity, minHeight: 100, alignment: .leading)
            .padding(16)
            .nutriCard(cornerRadius: 20)
        }
        .buttonStyle(.plain)
    }

    private var emptyRecentScansCard: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(NutriTheme.surfaceContainerHigh)
                Image(systemName: "clock.arrow.circlepath")
                    .font(.system(size: 19))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }
            .frame(width: 44, height: 44)

            VStack(alignment: .leading, spacing: 2) {
                Text("Nessuna analisi recente")
                    .font(NutriTheme.body(14, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                Text("Le tue ultime analisi appariranno qui.")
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

private struct RecentScanCard: View {
    let scan: FoodAnalysisResult
    let onTap: () -> Void
    let onDelete: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            Button(action: onTap) {
                HStack(spacing: 14) {
                    if let photo = scan.photo {
                        Image(uiImage: photo)
                            .resizable()
                            .scaledToFill()
                            .frame(width: 64, height: 64)
                            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    } else {
                        CategoryPlaceholderBadge(
                            category: scan.category,
                            size: 64,
                            cornerRadius: 16
                        )
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        Text(scan.foodName)
                            .font(NutriTheme.body(16, weight: .semibold))
                            .foregroundColor(NutriTheme.onSurface)
                            .lineLimit(2)
                        Text("\(scan.nutrition.caloriesKcal) kcal")
                            .font(NutriTheme.mono(13, weight: .bold))
                            .foregroundColor(NutriTheme.secondary)
                            .lineLimit(1)
                    }

                    Spacer(minLength: 4)

                    Text(scan.nutriGrade.letter)
                        .font(NutriTheme.mono(14, weight: .bold))
                        .foregroundColor(NutriTheme.onGradeColor(scan.nutriGrade))
                        .minimumScaleFactor(0.7)
                        .frame(width: 36, height: 36)
                        .background(NutriTheme.gradeColor(scan.nutriGrade))
                        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)

            Button(action: onDelete) {
                Image(systemName: "trash")
                    .font(.system(size: 16))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel("Rimuovi dalla cronologia")
        }
        .padding(.leading, 12)
        .padding(.vertical, 12)
        .padding(.trailing, 6)
        .nutriCard(cornerRadius: 22)
    }
}
