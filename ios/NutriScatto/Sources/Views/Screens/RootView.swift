import AVFoundation
import PhotosUI
import SwiftUI

struct RootView: View {
    @ObservedObject var viewModel: ScannerViewModel
    @Environment(\.scenePhase) private var scenePhase

    @State private var showCamera = false
    @State private var showGalleryPicker = false
    @State private var selectedPhotoItem: PhotosPickerItem?

    var body: some View {
        ZStack {
            NutriTheme.background.ignoresSafeArea()

            switch viewModel.uiState {
            case .idle:
                mainTabScaffold
            case .analyzing(let image):
                AnalyzingView(
                    previewImage: image,
                    onCancelClick: viewModel.cancelAnalysis
                )
            case .success(let result, let adjustment, let loggedId, let loggedSnapshot):
                AnalysisResultView(
                    result: result,
                    adjustment: adjustment,
                    loggedEntryId: loggedId,
                    loggedSnapshot: loggedSnapshot,
                    dailyGoal: viewModel.dailyGoal,
                    todayTotals: viewModel.todayTotals,
                    onPresetMultiplierSelect: viewModel.selectPresetMultiplier,
                    onWeightChange: viewModel.updateMealWeight,
                    onCaloriesChange: viewModel.updateMealCalories,
                    onResetAdjustment: viewModel.resetMealAdjustment,
                    onAddToDiaryClick: viewModel.addCurrentScanToDiary,
                    onRemoveFromDiaryClick: viewModel.removeCurrentScanFromDiary,
                    onLeaveOutClick: viewModel.returnToScanner,
                    onBackClick: viewModel.returnToScanner,
                    onTakePhotoClick: requestCamera,
                    onPickGalleryClick: { showGalleryPicker = true }
                )
            case .notFood(let image, let explanation):
                FeedbackErrorView(
                    previewImage: image,
                    isNotFood: true,
                    message: explanation,
                    canRetry: false,
                    onRetryClick: {},
                    onTakePhotoClick: requestCamera,
                    onPickGalleryClick: { showGalleryPicker = true },
                    onBackClick: viewModel.returnToScanner
                )
            case .error(let image, let message):
                FeedbackErrorView(
                    previewImage: image,
                    isNotFood: false,
                    message: message,
                    canRetry: image != nil,
                    onRetryClick: viewModel.retryLastAnalysis,
                    onTakePhotoClick: requestCamera,
                    onPickGalleryClick: { showGalleryPicker = true },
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
                dailyGoal: viewModel.dailyGoal,
                todayTotals: viewModel.todayTotals,
                todayWaterGlasses: viewModel.todayWaterGlasses,
                recentScans: viewModel.recentScans,
                bannerMessage: viewModel.bannerMessage,
                onTakePhotoClick: requestCamera,
                onPickGalleryClick: { showGalleryPicker = true },
                onEditGoalClick: { viewModel.selectedTab = .goals },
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
                onUpdateDiaryEntry: viewModel.updateDiaryEntry,
                onRemoveDiaryEntry: viewModel.removeDiaryEntry
            )
            .tabItem {
                Label("Diario", systemImage: "calendar")
            }
            .tag(NutriTab.diary)

            GoalsTabView(
                currentGoal: viewModel.dailyGoal,
                onSaveGoal: viewModel.saveDailyGoal
            )
            .tabItem {
                Label("Obiettivi", systemImage: "slider.horizontal.3")
            }
            .tag(NutriTab.goals)
        }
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
