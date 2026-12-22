import SwiftUI

struct AnalyzingView: View {
    let previewImage: UIImage?
    let textInput: TextMealInput?
    let onCancelClick: () -> Void

    var body: some View {
        VStack(spacing: 20) {
            Spacer()

            if let previewImage {
                ScanningPhotoPreview(image: previewImage)
                    .frame(maxWidth: 520)
            } else if let textInput {
                AnalyzingTextMealPreview(textInput: textInput)
                    .frame(maxWidth: 520)
            }

            ProgressView()
                .scaleEffect(1.25)
                .tint(NutriTheme.primary)
                .padding(.top, 4)

            VStack(spacing: 6) {
                Text("Analisi in corso…")
                    .font(NutriTheme.display(22, weight: .semibold))
                    .foregroundColor(NutriTheme.onBackground)
                    .multilineTextAlignment(.center)
                Text(
                    (textInput != nil && previewImage == nil)
                        ? "Stiamo analizzando la tua descrizione per stimare porzioni, calorie e profilo nutrizionale."
                        : "Stiamo riconoscendo ingredienti, porzioni, calorie e profilo nutrizionale."
                )
                    .font(NutriTheme.body(14))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
                    .multilineTextAlignment(.center)
            }

            Button(action: onCancelClick) {
                Text("Annulla")
                    .font(NutriTheme.body(15, weight: .semibold))
                    .foregroundColor(NutriTheme.primary)
                    .padding(.horizontal, 28)
                    .frame(height: 48)
                    .overlay(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .stroke(NutriTheme.outline, lineWidth: 1)
                    )
            }

            Spacer()
        }
        .padding(24)
        .background(NutriTheme.background.ignoresSafeArea())
    }
}

struct FeedbackErrorView: View {
    let previewImage: UIImage?
    let textInput: TextMealInput?
    let isNotFood: Bool
    let message: String
    let canRetry: Bool
    let onRetryClick: () -> Void
    let onEditTextClick: () -> Void
    let onTakePhotoClick: () -> Void
    let onPickGalleryClick: () -> Void
    let onWriteMealClick: () -> Void
    let onBackClick: () -> Void

    var body: some View {
        ScrollView {
            VStack(spacing: 18) {
                if let previewImage {
                    Image(uiImage: previewImage)
                        .resizable()
                        .scaledToFill()
                        .frame(maxWidth: .infinity)
                        .aspectRatio(4.0 / 3.0, contentMode: .fit)
                        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                } else if let textInput {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Hai descritto:")
                            .font(NutriTheme.body(12, weight: .medium))
                            .foregroundColor(NutriTheme.onSurfaceVariant)
                        Text("“\(textInput.formatSummaryLabel())”")
                            .font(NutriTheme.body(16, weight: .semibold))
                            .foregroundColor(NutriTheme.onSurface)
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(NutriTheme.surfaceContainerLow)
                    .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                }

                ZStack {
                    RoundedRectangle(cornerRadius: 20, style: .continuous)
                        .fill(isNotFood ? NutriTheme.secondaryContainer : NutriTheme.errorContainer)
                    Image(systemName: isNotFood ? "fork.knife.circle" : "exclamationmark.triangle")
                        .font(.system(size: 28, weight: .semibold))
                        .foregroundColor(isNotFood ? NutriTheme.onSecondaryContainer : NutriTheme.onErrorContainer)
                }
                .frame(width: 60, height: 60)

                Text(isNotFood ? "Nessun cibo o bevanda rilevato" : "Impossibile completare l'analisi")
                    .font(NutriTheme.display(22, weight: .semibold))
                    .foregroundColor(NutriTheme.onBackground)
                    .multilineTextAlignment(.center)

                Text(message)
                    .font(NutriTheme.body(14))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
                    .multilineTextAlignment(.center)

                if canRetry && !isNotFood {
                    Button(action: onRetryClick) {
                        HStack(spacing: 8) {
                            Image(systemName: "arrow.clockwise")
                            Text("Riprova")
                        }
                        .font(NutriTheme.body(15, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .background(NutriTheme.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                }

                if textInput != nil {
                    let isPrimary = isNotFood || !canRetry
                    Button(action: onEditTextClick) {
                        HStack(spacing: 8) {
                            Image(systemName: "square.and.pencil")
                            Text("Modifica descrizione")
                        }
                        .font(NutriTheme.body(15, weight: .semibold))
                        .foregroundColor(isPrimary ? NutriTheme.onPrimary : NutriTheme.onPrimaryContainer)
                        .frame(maxWidth: .infinity)
                        .frame(height: isPrimary ? 52 : 50)
                        .background(isPrimary ? NutriTheme.primary : NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                }

                HStack(spacing: 12) {
                    Button(action: onTakePhotoClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "camera.fill")
                            Text("Scatta foto")
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimaryContainer)
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .background(NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }

                    Button(action: onPickGalleryClick) {
                        HStack(spacing: 6) {
                            Image(systemName: "photo.on.rectangle.angled")
                            Text("Scegli foto")
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimaryContainer)
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .background(NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                }

                if textInput == nil {
                    Button(action: onWriteMealClick) {
                        HStack(spacing: 8) {
                            Image(systemName: "square.and.pencil")
                            Text("Scrivi cosa hai mangiato")
                        }
                        .font(NutriTheme.body(14, weight: .semibold))
                        .foregroundColor(NutriTheme.onPrimaryContainer)
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .background(NutriTheme.primaryContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                }

                Button(action: onBackClick) {
                    Text("Indietro")
                        .font(NutriTheme.body(15, weight: .semibold))
                        .foregroundColor(NutriTheme.primary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 48)
                        .overlay(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(NutriTheme.outline, lineWidth: 1)
                        )
                }
            }
            .padding(24)
            .frame(maxWidth: 540)
            .frame(maxWidth: .infinity)
        }
        .background(NutriTheme.background.ignoresSafeArea())
    }
}
