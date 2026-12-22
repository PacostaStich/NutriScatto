import SwiftUI
import UIKit

struct TextMealSheetPresentation: Identifiable {
    let id = UUID()
    let initialInput: TextMealInput?
    let targetDateKey: String?
}

struct TextMealInputSheet: View {
    let initialInput: TextMealInput?
    let targetDayLabel: String?
    let onAnalyze: (TextMealInput) -> Void
    let onDismiss: () -> Void

    @State private var descriptionText: String
    @State private var portionSize: TextMealPortionSize?
    @State private var amountText: String
    @State private var unit: TextMealQuantityUnit

    init(
        initialInput: TextMealInput? = nil,
        targetDayLabel: String? = nil,
        onAnalyze: @escaping (TextMealInput) -> Void,
        onDismiss: @escaping () -> Void
    ) {
        self.initialInput = initialInput
        self.targetDayLabel = targetDayLabel
        self.onAnalyze = onAnalyze
        self.onDismiss = onDismiss
        self._descriptionText = State(initialValue: initialInput?.description ?? "")
        self._portionSize = State(initialValue: initialInput?.portionSize)
        self._amountText = State(initialValue: initialInput?.exactAmount.map { String($0) } ?? "")
        self._unit = State(initialValue: initialInput?.unit ?? .grams)
    }

    private var parsedAmount: Int? {
        guard let parsed = Int(amountText), parsed > 0 else { return nil }
        return min(parsed, MealLimits.maxWeight)
    }

    private var currentInput: TextMealInput {
        TextMealInput(
            description: descriptionText,
            portionSize: parsedAmount != nil ? nil : portionSize,
            exactAmount: parsedAmount,
            unit: unit
        )
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    headerRow

                    VStack(alignment: .leading, spacing: 6) {
                        Text("Alimento, piatto o bevanda")
                            .font(NutriTheme.body(12, weight: .semibold))
                            .foregroundColor(NutriTheme.onSurfaceVariant)

                        TextField(
                            "Es. Pasta al pesto con parmigiano, oppure cappuccino e cornetto alla crema",
                            text: $descriptionText,
                            axis: .vertical
                        )
                        .font(NutriTheme.body(15))
                        .lineLimit(2...5)
                        .padding(14)
                        .background(NutriTheme.surfaceContainerLow)
                        .overlay(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(NutriTheme.outlineVariant, lineWidth: 1)
                        )
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                        .onChange(of: descriptionText) { newValue in
                            if newValue.count > 360 {
                                descriptionText = String(newValue.prefix(360))
                            }
                        }
                    }

                    quantityCard

                    HStack(spacing: 12) {
                        Button(action: onDismiss) {
                            Text("Annulla")
                                .font(NutriTheme.body(14, weight: .semibold))
                                .foregroundColor(NutriTheme.primary)
                                .frame(maxWidth: .infinity)
                                .frame(height: 52)
                                .overlay(
                                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                                        .stroke(NutriTheme.outline, lineWidth: 1)
                                )
                        }
                        .frame(maxWidth: 125)

                        Button {
                            hideKeyboard()
                            if currentInput.isValid {
                                onAnalyze(currentInput)
                            }
                        } label: {
                            HStack(spacing: 8) {
                                Image(systemName: "sparkles")
                                    .font(.system(size: 15, weight: .semibold))
                                Text("Analizza pasto")
                                    .font(NutriTheme.body(15, weight: .semibold))
                            }
                            .foregroundColor(currentInput.isValid ? NutriTheme.onPrimary : NutriTheme.onSurfaceVariant)
                            .frame(maxWidth: .infinity)
                            .frame(height: 52)
                            .background(currentInput.isValid ? NutriTheme.primary : NutriTheme.surfaceContainerHigh)
                            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                        }
                        .disabled(!currentInput.isValid)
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
        .presentationDetents([.large])
        .presentationDragIndicator(.visible)
    }

    private var headerRow: some View {
        HStack(alignment: .center, spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(NutriTheme.primaryContainer)
                Image(systemName: "square.and.pencil")
                    .font(.system(size: 20, weight: .semibold))
                    .foregroundColor(NutriTheme.onPrimaryContainer)
            }
            .frame(width: 46, height: 46)

            VStack(alignment: .leading, spacing: 2) {
                Text("Descrivi cosa hai mangiato")
                    .font(NutriTheme.display(20, weight: .semibold))
                    .foregroundColor(NutriTheme.onSurface)
                Text("Scrivi alimento, ingredienti o pasto completo: l'AI stimerà calorie, macro e Nutri-Grade.")
                    .font(NutriTheme.body(12))
                    .foregroundColor(NutriTheme.onSurfaceVariant)
            }

            Spacer(minLength: 4)

            if let label = targetDayLabel, !label.isEmpty {
                Text("Per \(label)")
                    .font(NutriTheme.body(11, weight: .semibold))
                    .foregroundColor(NutriTheme.onSecondaryContainer)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 5)
                    .background(NutriTheme.secondaryContainer)
                    .clipShape(Capsule())
            }
        }
    }

    private var quantityCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Quantità (opzionale)")
                .font(NutriTheme.body(14, weight: .semibold))
                .foregroundColor(NutriTheme.onSurface)

            HStack(spacing: 8) {
                ForEach(TextMealPortionSize.allCases) { sizeOption in
                    let isSelected = (portionSize == sizeOption && parsedAmount == nil)
                    Button {
                        if isSelected {
                            portionSize = nil
                        } else {
                            portionSize = sizeOption
                            amountText = ""
                        }
                    } label: {
                        Text(sizeOption.label)
                            .font(NutriTheme.body(13, weight: .semibold))
                            .foregroundColor(isSelected ? NutriTheme.onPrimary : NutriTheme.onSurface)
                            .frame(maxWidth: .infinity)
                            .frame(height: 38)
                            .background(isSelected ? NutriTheme.primary : NutriTheme.surfaceContainerLowest)
                            .overlay(
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .stroke(isSelected ? NutriTheme.primary : NutriTheme.outlineVariant, lineWidth: 1)
                            )
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }
                    .buttonStyle(.plain)
                }
            }

            VStack(alignment: .leading, spacing: 8) {
                Text("Oppure quantità precisa")
                    .font(NutriTheme.body(12, weight: .medium))
                    .foregroundColor(NutriTheme.onSurfaceVariant)

                HStack(spacing: 8) {
                    TextField("Es. 120", text: $amountText)
                        .keyboardType(.numberPad)
                        .font(NutriTheme.mono(16, weight: .bold))
                        .padding(.horizontal, 12)
                        .frame(height: 44)
                        .background(NutriTheme.surfaceContainerLowest)
                        .overlay(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .stroke(NutriTheme.outlineVariant, lineWidth: 1)
                        )
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                        .onChange(of: amountText) { newValue in
                            let digits = String(newValue.filter { $0.isNumber }.prefix(4))
                            if digits != newValue {
                                amountText = digits
                            }
                            if !digits.isEmpty {
                                portionSize = nil
                            }
                        }

                    HStack(spacing: 6) {
                        ForEach(TextMealQuantityUnit.allCases) { unitOption in
                            let isSelected = (unit == unitOption)
                            Button {
                                unit = unitOption
                            } label: {
                                Text(unitOption.shortLabel)
                                    .font(NutriTheme.mono(12, weight: .semibold))
                                    .foregroundColor(isSelected ? NutriTheme.onSecondaryContainer : NutriTheme.onSurfaceVariant)
                                    .padding(.horizontal, 10)
                                    .frame(height: 38)
                                    .background(isSelected ? NutriTheme.secondaryContainer : NutriTheme.surfaceContainerLowest)
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 10, style: .continuous)
                                            .stroke(isSelected ? NutriTheme.secondaryContainer : NutriTheme.outlineVariant, lineWidth: 1)
                                    )
                                    .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }

            Text("Se lasci vuoto, l'AI stima una porzione standard o usa i grammi scritti nella descrizione.")
                .font(NutriTheme.body(12))
                .foregroundColor(NutriTheme.onSurfaceVariant)
        }
        .padding(14)
        .background(NutriTheme.surfaceContainerLow)
        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
    }

    private func hideKeyboard() {
        UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
    }
}
