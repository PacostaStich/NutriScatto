import AVFoundation
import PhotosUI
import SwiftUI

struct RootView: View {
    @ObservedObject var viewModel: ScannerViewModel
    @Environment(\.scenePhase) private var scenePhase

    @State private var showCamera = false
    @State private var showGalleryPicker = false
    @State private var selectedPhotoItem: PhotosPickerItem?
    @State private var textMealSheet: TextMealSheetPresentation?

    var body: some View {
        ZStack {
            NutriTheme.background.ignoresSafeArea()

            switch viewModel.uiState {
            case .idle:
                mainTabScaffold
            case .analyzing(let image, let textInput):
                AnalyzingView(
                    previewImage: image,
                    textInput: textInput,
                    onCancelClick: viewModel.cancelAnalysis
                )
            case .success(let result, let adjustment, let targetDateKey, let loggedId, let loggedSnapshot):
                AnalysisResultView(
                    result: result,
                    adjustment: adjustment,
                    targetDateKey: targetDateKey,
                    loggedEntryId: loggedId,
                    loggedSnapshot: loggedSnapshot,
                    dailyGoal: viewModel.dailyGoal,
                    targetDayTotals: viewModel.analysisTargetTotals,
                    onPresetMultiplierSelect: viewModel.selectPresetMultiplier,
                    onWeightChange: viewModel.updateMealWeight,
                    onCaloriesChange: viewModel.updateMealCalories,
                    onResetAdjustment: viewModel.resetMealAdjustment,
                    onAddToDiaryClick: viewModel.addCurrentScanToDiary,
                    onRemoveFromDiaryClick: viewModel.removeCurrentScanFromDiary,
                    onLeaveOutClick: viewModel.returnToScanner,
                    onBackClick: viewModel.returnToScanner,
                    onTakePhotoClick: requestCamera,
                    onPickGalleryClick: { showGalleryPicker = true },
                    onWriteMealClick: {
                        openTextMealSheet(
                            draft: nil,
                            targetDateKey: targetDateKey.isEmpty ? nil : targetDateKey
                        )
                    }
                )
            case .notFood(let image, let textInput, let explanation):
                FeedbackErrorView(
                    previewImage: image,
                    textInput: textInput,
                    isNotFood: true,
                    message: explanation,
                    canRetry: false,
                    onRetryClick: {},
                    onEditTextClick: {
                        openTextMealSheet(
                            draft: textInput,
                            targetDateKey: viewModel.analysisTargetDateKey
                        )
                    },
                    onTakePhotoClick: requestCamera,
                    onPickGalleryClick: { showGalleryPicker = true },
                    onWriteMealClick: {
                        openTextMealSheet(
                            draft: nil,
                            targetDateKey: viewModel.analysisTargetDateKey
                        )
                    },
                    onBackClick: viewModel.returnToScanner
                )
            case .error(let image, let textInput, let message):
                FeedbackErrorView(
                    previewImage: image,
                    textInput: textInput,
                    isNotFood: false,
                    message: message,
                    canRetry: image != nil || textInput != nil,
                    onRetryClick: viewModel.retryLastAnalysis,
                    onEditTextClick: {
                        openTextMealSheet(
                            draft: textInput,
                            targetDateKey: viewModel.analysisTargetDateKey
                        )
                    },
                    onTakePhotoClick: requestCamera,
                    onPickGalleryClick: { showGalleryPicker = true },
                    onWriteMealClick: {
                        openTextMealSheet(
                            draft: nil,
                            targetDateKey: viewModel.analysisTargetDateKey
                        )
                    },
                    onBackClick: viewModel.returnToScanner
                )
            }
        }
        .photosPicker(isPresented: $showGalleryPicker, selection: $selectedPhotoItem, matching: .images)
        .onChange(of: selectedPhotoItem) { newItem in
            guard let newItem else { return }
            selectedPhotoItem = nil
            Task {
                if let data = try? await newItem.loadTransferable(type: Data.self),
                   let image = UIImage(data: data) {
                    viewModel.analyzePhoto(image)
                } else {
                    viewModel.showBanner("Impossibile leggere l'immagine selezionata. Riprova con un'altra foto.")
                    viewModel.returnToScanner()
                }
            }
        }
        .fullScreenCover(isPresented: $showCamera) {
            CameraPickerView(
                onImagePicked: { image in
                    showCamera = false
                    viewModel.analyzePhoto(image)
                },
                onCancel: {
                    showCamera = false
                }
            )
            .ignoresSafeArea()
        }
        .sheet(isPresented: $viewModel.showNotificationOnboarding) {
            NotificationOnboardingSheet(
                onEnableClick: { viewModel.completeNotificationOnboarding(enable: true) },
                onSkipClick: { viewModel.completeNotificationOnboarding(enable: false) }
            )
        }
        .sheet(item: $textMealSheet) { presentation in
            TextMealInputSheet(
                initialInput: presentation.initialInput,
                targetDayLabel: sheetTargetDayLabel(for: presentation.targetDateKey),
                onAnalyze: { input in
                    textMealSheet = nil
                    viewModel.analyzeFoodText(input, targetDateKey: presentation.targetDateKey)
                },
                onDismiss: {
                    textMealSheet = nil
                }
            )
        }
        .onAppear {
            viewModel.refreshTodayIfNeeded()
            viewModel.syncRemindersOnAppear()
        }
        .onChange(of: scenePhase) { newPhase in
            if newPhase == .active {
                viewModel.refreshTodayIfNeeded()
            }
        }
    }

    private var mainTabScaffold: some View {
        TabView(selection: $viewModel.selectedTab) {
            HomeTabView(
                recentScans: viewModel.recentScans,
                bannerMessage: viewModel.bannerMessage,
                onTakePhotoClick: requestCamera,
                onPickGalleryClick: { showGalleryPicker = true },
                onWriteMealClick: { openTextMealSheet(draft: nil, targetDateKey: nil) },
                onOpenRecentScan: viewModel.openRecentScan,
                onRemoveRecentScan: viewModel.removeRecentScan,
                onDismissBanner: viewModel.dismissBanner
            )
            .tabItem {
                Label("Home", systemImage: viewModel.selectedTab == .home ? "house.fill" : "house")
            }
            .tag(NutriTab.home)

            DiaryTabView(
                dailyGoal: viewModel.dailyGoal,
                weeklyCalendarState: viewModel.weeklyCalendarState,
                selectedDateKey: viewModel.selectedDateKey,
                selectedDateTotals: viewModel.selectedDateTotals,
                waterGlasses: viewModel.selectedDateWaterGlasses,
                diaryEntries: viewModel.selectedDateEntries,
                onEditGoalClick: { viewModel.selectedTab = .goals },
                onAddWaterGlass: { viewModel.adjustSelectedDayWater(delta: 1) },
                onRemoveWaterGlass: { viewModel.adjustSelectedDayWater(delta: -1) },
                onSelectDate: viewModel.selectDate,
                onPrevWeekClick: { viewModel.shiftDisplayedWeek(deltaWeeks: -1) },
                onNextWeekClick: { viewModel.shiftDisplayedWeek(deltaWeeks: 1) },
                onJumpToTodayClick: viewModel.jumpToToday,
                onWriteMealClick: { openTextMealSheet(draft: nil, targetDateKey: viewModel.selectedDateKey) },
                onUpdateDiaryEntry: viewModel.updateDiaryEntry,
                onRemoveDiaryEntry: viewModel.removeDiaryEntry,
                onCopyDiaryEntryToToday: viewModel.copyDiaryEntryToToday
            )
            .tabItem {
                Label("Diario", systemImage: viewModel.selectedTab == .diary ? "calendar.circle.fill" : "calendar.circle")
            }
            .tag(NutriTab.diary)

            GoalsTabView(
                currentGoal: viewModel.dailyGoal,
                onSaveGoal: viewModel.saveDailyGoal
            )
            .tabItem {
                Label(
                    "Obiettivi",
                    systemImage: viewModel.selectedTab == .goals
                        ? "line.3.horizontal.decrease.circle.fill"
                        : "line.3.horizontal.decrease.circle"
                )
            }
            .tag(NutriTab.goals)
        }
    }

    private func openTextMealSheet(draft: TextMealInput?, targetDateKey: String?) {
        textMealSheet = TextMealSheetPresentation(
            initialInput: draft,
            targetDateKey: targetDateKey
        )
    }

    private func sheetTargetDayLabel(for dateKey: String?) -> String? {
        guard let dateKey, !dateKey.isEmpty, !DateUtils.isToday(dateKey) else { return nil }
        if DateUtils.isYesterday(dateKey) { return "Ieri" }
        return DateUtils.formatShortItalianDate(dateKey)
    }

    private func requestCamera() {
        guard UIImagePickerController.isSourceTypeAvailable(.camera) else {
            viewModel.showBanner("Fotocamera non disponibile su questo dispositivo. Prova a scegliere una foto dalla galleria.")
            return
        }

        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized:
            showCamera = true
        case .notDetermined:
            AVCaptureDevice.requestAccess(for: .video) { granted in
                Task { @MainActor in
                    if granted {
                        showCamera = true
                    } else {
                        viewModel.showBanner("Per scattare una foto è necessario consentire l'accesso alla fotocamera. Puoi comunque scegliere un'immagine dalla galleria.")
                    }
                }
            }
        default:
            viewModel.showBanner("Per scattare una foto è necessario consentire l'accesso alla fotocamera. Puoi comunque scegliere un'immagine dalla galleria.")
        }
    }
}
