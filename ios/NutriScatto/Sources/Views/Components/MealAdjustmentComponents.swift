import SwiftUI
import UIKit

struct MealAdjustmentCard: View {
    let result: FoodAnalysisResult
    let adjustment: MealPortionAdjustment
    let onPresetMultiplierSelect: (Double) -> Void
    let onWeightChange: (Int) -> Void
    let onCaloriesChange: (Int) -> Void
    let onReset: () -> Void

    private var unit: String {
        let trimmed = result.servingUnit.trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.isEmpty ? "g" : trimmed
    }

    private var activePreset: Double? {
        adjustment.activePresetMultiplier(for: result, presets: MealLimits.defaultMultipliers)
    }

    private var isCustomized: Bool {
        adjustment.isCustomized(for: result)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("Porzione e valori")
                    .font(NutriTheme.body(14, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                Spacer()
                if isCustomized {
                    Button(action: onReset) {
                        HStack(spacing: 4) {
                            Image(systemName: "arrow.counterclockwise")
                                .font(.system(size: 12, weight: .semibold))
                            Text("Ripristina")
                                .font(NutriTheme.body(12, weight: .semibold))
                        }
                        .foregroundColor(NutriTheme.primary)
                    }
                    .buttonStyle(.plain)
                }
            }

            HStack(spacing: 8) {
                ForEach(MealLimits.defaultMultipliers, id: \.self) { mult in
                    let selected = mult == activePreset
                    Button {
                        onPresetMultiplierSelect(mult)
                    } label: {
                        Text(NutriFormat.multiplier(mult))
                            .font(NutriTheme.mono(14, weight: .bold))
                            .foregroundColor(selected ? NutriTheme.onPrimary : NutriTheme.onSurface)
                            .frame(maxWidth: .infinity)
                            .frame(height: 40)
                            .background(selected ? NutriTheme.primary : NutriTheme.surfaceContainerLowest)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }
                    .buttonStyle(.plain)
                }
            }

            Divider().overlay(NutriTheme.outlineVariant.opacity(0.5))

            NumericStepperInputRow(
                label: "Quantità (\(unit))",
                value: adjustment.weightOrVolume,
                unitSuffix: unit,
                step: MealLimits.weightStep,
                minValue: MealLimits.minWeight,
                maxValue: MealLimits.maxWeight,
                onValueChange: onWeightChange
            )

            NumericStepperInputRow(
                label: "Calorie (kcal)",
                value: adjustment.caloriesKcal,
                unitSuffix: "kcal",
                step: MealLimits.caloriesStep,
                minValue: MealLimits.minCalories,
                maxValue: MealLimits.maxCalories,
                onValueChange: onCaloriesChange
            )

            Text("Cambiare i grammi aggiorna kcal e macro; cambiare le kcal ricalcola i macro.")
                .font(NutriTheme.body(12))
                .foregroundColor(NutriTheme.onSurfaceVariant)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 14)
        .background(NutriTheme.surfaceContainerLow)
        .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
    }
}

struct NumericStepperInputRow: View {
    let label: String
    let value: Int?
    let unitSuffix: String
    let step: Int
    let minValue: Int
    let maxValue: Int
    var defaultOnFirstStep: Int = 100
    var placeholder: String = "—"
    let onValueChange: (Int) -> Void

    @State private var text: String
    @State private var lastEmittedValue: Int?
    @FocusState private var isFocused: Bool

    init(
        label: String,
        value: Int?,
        unitSuffix: String,
        step: Int,
        minValue: Int,
        maxValue: Int,
        defaultOnFirstStep: Int = 100,
        placeholder: String = "—",
        onValueChange: @escaping (Int) -> Void
    ) {
        self.label = label
        self.value = value
        self.unitSuffix = unitSuffix
        self.step = step
        self.minValue = minValue
        self.maxValue = maxValue
        self.defaultOnFirstStep = defaultOnFirstStep
        self.placeholder = placeholder
        self.onValueChange = onValueChange
        self._text = State(initialValue: value.map(String.init) ?? "")
        self._lastEmittedValue = State(initialValue: value)
    }

    private var canDecrease: Bool {
        guard let value else { return true }
        return value > minValue
    }

    private var canIncrease: Bool {
        guard let value else { return true }
        return value < maxValue
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .font(NutriTheme.body(12, weight: .medium))
                .foregroundColor(NutriTheme.onSurfaceVariant)

            HStack(spacing: 8) {
                Button {
                    let base = value ?? defaultOnFirstStep
                    let next = min(maxValue, max(minValue, base - step))
                    text = String(next)
                    lastEmittedValue = next
                    isFocused = false
                    onValueChange(next)
                    triggerLightHaptic()
                } label: {
                    Image(systemName: "minus")
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundColor(canDecrease ? NutriTheme.onSurface : NutriTheme.onSurfaceVariant.opacity(0.45))
                        .frame(width: 46, height: 46)
                        .background(NutriTheme.surfaceContainerHighest.opacity(canDecrease ? 1.0 : 0.45))
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .buttonStyle(.plain)
                .disabled(!canDecrease)
                .accessibilityLabel("Diminuisci \(label)")

                HStack(spacing: 6) {
                    TextField(placeholder, text: $text)
                        .keyboardType(.numberPad)
                        .focused($isFocused)
                        .multilineTextAlignment(.center)
                        .font(NutriTheme.mono(17, weight: .bold))
                        .foregroundColor(NutriTheme.onSurface)
                        .onChange(of: text) { raw in
                            let filtered = String(raw.filter(\.isNumber).prefix(5))
                            if filtered != raw {
                                text = filtered
                                return
                            }
                            if let parsed = Int(filtered), parsed >= minValue {
                                let clamped = min(maxValue, max(minValue, parsed))
                                lastEmittedValue = clamped
                                onValueChange(clamped)
                            }
                        }

                    Text(unitSuffix)
                        .font(NutriTheme.mono(13, weight: .medium))
                        .foregroundColor(NutriTheme.onSurfaceVariant)
                }
                .padding(.horizontal, 14)
                .frame(maxWidth: .infinity)
                .frame(height: 46)
                .background(NutriTheme.surfaceContainerLowest)
                .overlay(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .stroke(isFocused ? NutriTheme.primary : NutriTheme.outlineVariant, lineWidth: isFocused ? 1.5 : 1)
                )
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))

                Button {
                    let base = value ?? defaultOnFirstStep
                    let next = min(maxValue, max(minValue, base + step))
                    text = String(next)
                    lastEmittedValue = next
                    isFocused = false
                    onValueChange(next)
                    triggerLightHaptic()
                } label: {
                    Image(systemName: "plus")
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundColor(canIncrease ? NutriTheme.onSurface : NutriTheme.onSurfaceVariant.opacity(0.45))
                        .frame(width: 46, height: 46)
                        .background(NutriTheme.surfaceContainerHighest.opacity(canIncrease ? 1.0 : 0.45))
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .buttonStyle(.plain)
                .disabled(!canIncrease)
                .accessibilityLabel("Aumenta \(label)")
            }
        }
        .onChange(of: value) { newValue in
            if newValue != lastEmittedValue {
                text = newValue.map(String.init) ?? ""
                lastEmittedValue = newValue
            }
        }
        .onChange(of: isFocused) { focused in
            if !focused {
                let resolved: Int?
                if let parsed = Int(text) {
                    resolved = min(maxValue, max(minValue, parsed))
                } else {
                    resolved = value
                }
                if let resolved, resolved != value {
                    lastEmittedValue = resolved
                    onValueChange(resolved)
                }
                text = resolved.map(String.init) ?? ""
            }
        }
    }

    private func triggerLightHaptic() {
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
    }
}

struct EditDiaryMealSheet: View {
    let entry: FoodLogEntry
    let onSave: (DiaryEntryEditDraft) -> Void
    let onDismiss: () -> Void

    @State private var draft: DiaryEntryEditDraft

    init(
        entry: FoodLogEntry,
        onSave: @escaping (DiaryEntryEditDraft) -> Void,
        onDismiss: @escaping () -> Void
    ) {
        self.entry = entry
        self.onSave = onSave
        self.onDismiss = onDismiss
        self._draft = State(initialValue: DiaryEntryEditDraft.from(entry: entry))
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    HStack(spacing: 12) {
                        if let thumb = ImageUtils.loadThumbnail(fileName: entry.thumbnailFileName) {
                            Image(uiImage: thumb)
                                .resizable()
                                .scaledToFill()
                                .frame(width: 48, height: 48)
                                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                        } else {
                            ZStack {
                                RoundedRectangle(cornerRadius: 14, style: .continuous)
                                    .fill(NutriTheme.surfaceContainerHigh)
                                Image(systemName: "fork.knife")
                                    .font(.system(size: 19))
                                    .foregroundColor(NutriTheme.onSurfaceVariant)
                            }
                            .frame(width: 48, height: 48)
                        }

                        VStack(alignment: .leading, spacing: 2) {
                            Text("Modifica pasto")
                                .font(NutriTheme.body(12, weight: .medium))
                                .foregroundColor(NutriTheme.onSurfaceVariant)
                            Text(entry.foodName)
                                .font(NutriTheme.body(16, weight: .semibold))
                                .foregroundColor(NutriTheme.onSurface)
                                .lineLimit(2)
                        }
                        Spacer(minLength: 0)
                    }

                    NumericStepperInputRow(
                        label: "Quantità (\(draft.unit))",
                        value: draft.weightOrVolume,
                        unitSuffix: draft.unit,
                        step: MealLimits.weightStep,
                        minValue: MealLimits.minWeight,
                        maxValue: MealLimits.maxWeight,
                        onValueChange: { newWeight in
                            draft = draft.withWeight(newWeight)
                        }
                    )

                    NumericStepperInputRow(
                        label: "Calorie (kcal)",
                        value: draft.caloriesKcal,
                        unitSuffix: "kcal",
                        step: MealLimits.caloriesStep,
                        minValue: MealLimits.minCalories,
                        maxValue: MealLimits.maxCalories,
                        onValueChange: { newCalories in
                            draft = draft.withCalories(newCalories)
                        }
                    )

                    HStack(spacing: 8) {
                        macroPreviewPill(label: "Proteine", grams: draft.proteinGrams, accent: NutriTheme.protein)
                        macroPreviewPill(label: "Carboidrati", grams: draft.carbsGrams, accent: NutriTheme.carbs)
                        macroPreviewPill(label: "Grassi", grams: draft.fatGrams, accent: NutriTheme.fat)
                    }

                    Text("Cambiare i grammi aggiorna kcal e macro; cambiare le kcal ricalcola i macro.")
                        .font(NutriTheme.body(12))
                        .foregroundColor(NutriTheme.onSurfaceVariant)

                    HStack(spacing: 12) {
                        Button(action: onDismiss) {
                            Text("Annulla")
                                .font(NutriTheme.body(14, weight: .semibold))
                                .foregroundColor(NutriTheme.primary)
                                .frame(maxWidth: .infinity)
                                .frame(height: 50)
                                .overlay(
                                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                                        .stroke(NutriTheme.outline, lineWidth: 1)
                                )
                        }
                        .frame(maxWidth: 130)

                        Button {
                            hideKeyboard()
                            onSave(draft)
                        } label: {
                            Text("Salva modifiche")
                                .font(NutriTheme.body(14, weight: .semibold))
                                .foregroundColor(NutriTheme.onPrimary)
                                .frame(maxWidth: .infinity)
                                .frame(height: 50)
                                .background(NutriTheme.primary)
                                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                        }
                    }
                    .padding(.top, 4)
                }
                .padding(20)
            }
            .background(NutriTheme.surfaceContainerLowest.ignoresSafeArea())
            .toolbar {
                ToolbarItemGroup(placement: .keyboard) {
                    Spacer()
                    Button("Fatto") {
                        hideKeyboard()
                    }
                }
            }
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    private func macroPreviewPill(label: String, grams: Double, accent: Color) -> some View {
        VStack(spacing: 2) {
            Text(label)
                .font(NutriTheme.body(11, weight: .medium))
                .foregroundColor(NutriTheme.onSurfaceVariant)
                .lineLimit(1)
            Text(NutriFormat.grams(grams))
                .font(NutriTheme.mono(13, weight: .bold))
                .foregroundColor(accent)
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 10)
        .padding(.horizontal, 8)
        .background(accent.opacity(0.12))
        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
    }

    private func hideKeyboard() {
        UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
    }
}
