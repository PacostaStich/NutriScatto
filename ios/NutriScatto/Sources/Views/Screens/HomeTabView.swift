import SwiftUI

struct HomeTabView: View {
    let dailyGoal: DailyGoal
    let todayTotals: DailyTotals
    let todayWaterGlasses: Int
    let recentScans: [FoodAnalysisResult]
    let bannerMessage: String?
    let onTakePhotoClick: () -> Void
    let onPickGalleryClick: () -> Void
    let onWriteMealClick: () -> Void
    let onEditGoalClick: () -> Void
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

                heroScannerCard

                DailyGoalDashboardCard(
                    goal: dailyGoal,
                    totals: todayTotals,
                    waterGlasses: todayWaterGlasses,
                    isToday: true,
                    onEditGoalClick: onEditGoalClick
                )

                if !recentScans.isEmpty {
                    HStack {
                        Text("Analisi recenti")
                            .font(NutriTheme.display(22, weight: .semibold))
                            .foregroundColor(NutriTheme.onBackground)
                        Spacer()
                        Text("\(recentScans.count) analizzati")
                            .font(NutriTheme.body(12, weight: .semibold))
                            .foregroundColor(NutriTheme.onPrimaryContainer)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 5)
                            .background(NutriTheme.primaryContainer)
                            .clipShape(Capsule())
                    }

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
        HStack(spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(NutriTheme.primary)
                Image(systemName: "leaf.fill")
                    .font(.system(size: 20, weight: .semibold))
                    .foregroundColor(NutriTheme.onPrimary)
            }
            .frame(width: 44, height: 44)

            Text("NutriScatto")
                .font(NutriTheme.display(28, weight: .semibold))
                .foregroundColor(NutriTheme.onBackground)
            Spacer()
        }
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
                    .frame(width: 32, height: 32)
            }
        }
        .padding(.leading, 16)
        .padding(.vertical, 10)
        .padding(.trailing, 8)
        .background(NutriTheme.secondaryContainer)
        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
    }

    private var heroScannerCard: some View {
        VStack(spacing: 0) {
            ZStack(alignment: .leading) {
                LinearGradient(
                    colors: [NutriTheme.heroCanopyStart, NutriTheme.heroCanopyEnd],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )

                // Ambient botanical gradient rings
                GeometryReader { geo in
                    let center = CGPoint(x: geo.size.width * 0.88, y: geo.size.height * 0.22)
                    let minDim = min(geo.size.width, geo.size.height)
                    Circle()
                        .fill(NutriTheme.heroAccentPrimary.opacity(0.10))
                        .frame(width: minDim * 1.24, height: minDim * 1.24)
                        .position(center)
                    Circle()
                        .fill(NutriTheme.heroAccentWarm.opacity(0.12))
                        .frame(width: minDim * 0.68, height: minDim * 0.68)
                        .position(center)
                    Circle()
                        .stroke(NutriTheme.heroAccentPrimary.opacity(0.16), lineWidth: 1.2)
                        .frame(width: minDim * 0.96, height: minDim * 0.96)
                        .position(center)
                }

                VStack(alignment: .leading, spacing: 8) {
                    Text("Scopri cosa c'è nel tuo piatto o bicchiere")
                        .font(NutriTheme.display(26, weight: .semibold))
                        .foregroundColor(.white)
                    Text("Scatta una foto, carica dalla galleria o descrivi il tuo pasto per stimare calorie, macro e salubrità.")
                        .font(NutriTheme.body(14))
                        .foregroundColor(.white.opacity(0.88))
                }
                .padding(.horizontal, 22)
                .padding(.vertical, 24)
            }
            .clipped()

            VStack(spacing: 10) {
                HStack(spacing: 12) {
                    Button(action: onTakePhotoClick) {
                        HStack(spacing: 8) {
                            Image(systemName: "camera.fill")
                                .font(.system(size: 16, weight: .semibold))
                            Text("Scatta foto")
                                .font(NutriTheme.body(15, weight: .semibold))
                        }
                        .foregroundColor(NutriTheme.onPrimary)
                        .frame(maxWidth: .infinity)
                        .frame(minHeight: 52)
                        .background(NutriTheme.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }

                    Button(action: onPickGalleryClick) {
                        HStack(spacing: 8) {
                            Image(systemName: "photo.on.rectangle.angled")
                                .font(.system(size: 16, weight: .semibold))
                            Text("Scegli foto")
                                .font(NutriTheme.body(15, weight: .semibold))
                        }
                        .foregroundColor(NutriTheme.onPrimaryContainer)
                        .frame(maxWidth: .infinity)
                        .frame(minHeight: 52)
                        .background(NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                }

                Button(action: onWriteMealClick) {
                    HStack(spacing: 8) {
                        Image(systemName: "square.and.pencil")
                            .font(.system(size: 16, weight: .semibold))
                        Text("Scrivi cosa hai mangiato")
                            .font(NutriTheme.body(15, weight: .semibold))
                    }
                    .foregroundColor(NutriTheme.primary)
                    .frame(maxWidth: .infinity)
                    .frame(minHeight: 48)
                    .overlay(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .stroke(NutriTheme.outline, lineWidth: 1)
                    )
                }
            }
            .padding(16)
        }
        .nutriCard(cornerRadius: 28)
    }
}

private struct RecentScanCard: View {
    let scan: FoodAnalysisResult
    let onTap: () -> Void
    let onDelete: () -> Void

    var body: some View {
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
                    .lineLimit(1)
                HStack(spacing: 6) {
                    Text("\(scan.nutrition.caloriesKcal) kcal")
                        .font(NutriTheme.mono(13, weight: .bold))
                        .foregroundColor(NutriTheme.secondary)
                    Text("•")
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                    Text(scan.healthVerdict)
                        .font(NutriTheme.body(12))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                        .lineLimit(1)
                }
            }

            Spacer(minLength: 4)

            Text(scan.nutriGrade.letter)
                .font(NutriTheme.mono(14, weight: .bold))
                .foregroundColor(.white)
                .frame(width: 36, height: 36)
                .background(NutriTheme.gradeColor(scan.nutriGrade))
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))

            Button(action: onDelete) {
                Image(systemName: "trash")
                    .font(.system(size: 16))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
                    .frame(width: 36, height: 36)
            }
            .accessibilityLabel("Rimuovi dalla cronologia")
        }
        .padding(.leading, 12)
        .padding(.vertical, 12)
        .padding(.trailing, 8)
        .contentShape(Rectangle())
        .onTapGesture(perform: onTap)
        .nutriCard(cornerRadius: 22)
    }
}
