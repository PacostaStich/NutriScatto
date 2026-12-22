package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.model.ScannerUiState
import com.example.model.TextMealInput
import com.example.ui.ScannerViewModel
import com.example.ui.components.NotificationOnboardingDialog
import com.example.ui.components.TextMealInputSheet
import com.example.ui.screens.AnalysisResultScreen
import com.example.ui.screens.AnalyzingScreen
import com.example.ui.screens.FeedbackErrorScreen
import com.example.ui.screens.NutriTab
import com.example.ui.screens.ScannerHomeScreen
import com.example.ui.theme.NutriScattoTheme
import com.example.util.DateUtils
import com.example.util.HydrationReminderManager
import com.example.util.ImageUtils
import com.example.util.MorningReminderManager
import com.example.util.NotificationPreferences
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            NutriScattoTheme {
                NutriScattoApp()
            }
        }
    }
}

@Composable
private fun NutriScattoApp() {
    val context = LocalContext.current
    val factory = remember(context) { ScannerViewModel.factory(context) }
    val viewModel: ScannerViewModel = viewModel(factory = factory)
    val coroutineScope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dailyGoal by viewModel.dailyGoal.collectAsStateWithLifecycle()
    val weeklyCalendarState by viewModel.weeklyCalendarState.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val selectedDateTotals by viewModel.selectedDateTotals.collectAsStateWithLifecycle()
    val selectedDateWaterGlasses by viewModel.selectedDateWaterGlasses.collectAsStateWithLifecycle()
    val diaryEntries by viewModel.selectedDateEntries.collectAsStateWithLifecycle()
    val todayTotals by viewModel.todayTotals.collectAsStateWithLifecycle()
    val analysisTargetDateKey by viewModel.analysisTargetDateKey.collectAsStateWithLifecycle()
    val analysisTargetTotals by viewModel.analysisTargetTotals.collectAsStateWithLifecycle()
    val todayWaterGlasses by viewModel.todayWaterGlasses.collectAsStateWithLifecycle()
    val recentScans by viewModel.recentScans.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(NutriTab.HOME) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var showTextMealSheet by remember { mutableStateOf(false) }
    var textMealSheetDraft by remember { mutableStateOf<TextMealInput?>(null) }
    var textMealSheetTargetDateKey by remember { mutableStateOf<String?>(null) }
    var showNotificationOnboarding by rememberSaveable {
        mutableStateOf(!NotificationPreferences.hasShownNotificationOnboarding(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            NotificationPreferences.setMorningReminderEnabled(context, true)
            MorningReminderManager.syncSchedule(context)
        } else {
            NotificationPreferences.setMorningReminderEnabled(context, false)
            MorningReminderManager.cancel(context)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTodayIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (NotificationPreferences.isMorningReminderEnabled(context) &&
            HydrationReminderManager.hasNotificationPermission(context)
        ) {
            MorningReminderManager.ensureScheduled(context)
        }
    }

    fun decodeAndAnalyze(uri: Uri) {
        coroutineScope.launch {
            val bitmap = ImageUtils.loadScaledBitmap(context, uri)
            if (bitmap != null) {
                viewModel.analyzePhoto(bitmap)
            } else {
                viewModel.showBannerMessage(context.getString(R.string.error_image_load))
                viewModel.returnToScanner()
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uriStr = pendingCameraUriString
        pendingCameraUriString = null
        if (success && !uriStr.isNullOrBlank()) {
            decodeAndAnalyze(Uri.parse(uriStr))
        }
    }

    fun launchCameraCapture() {
        try {
            val uri = ImageUtils.createTempCameraUri(context)
            pendingCameraUriString = uri.toString()
            takePictureLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingCameraUriString = null
            viewModel.showBannerMessage(context.getString(R.string.error_camera_unavailable))
        } catch (_: Exception) {
            pendingCameraUriString = null
            viewModel.showBannerMessage(context.getString(R.string.error_camera_unavailable))
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCameraCapture()
        } else {
            viewModel.showBannerMessage(context.getString(R.string.error_camera_permission))
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            decodeAndAnalyze(uri)
        }
    }

    val onTakePhotoClick = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val onPickGalleryClick = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun openTextMealSheet(
        draft: TextMealInput? = null,
        targetDateKey: String? = null
    ) {
        textMealSheetDraft = draft
        textMealSheetTargetDateKey = targetDateKey
        showTextMealSheet = true
    }

    BackHandler(enabled = uiState is ScannerUiState.Idle && selectedTab != NutriTab.HOME) {
        selectedTab = NutriTab.HOME
    }

    when (val state = uiState) {
        is ScannerUiState.Idle -> {
            ScannerHomeScreen(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                dailyGoal = dailyGoal,
                todayTotals = todayTotals,
                todayWaterGlasses = todayWaterGlasses,
                weeklyCalendarState = weeklyCalendarState,
                selectedDateKey = selectedDateKey,
                selectedDateTotals = selectedDateTotals,
                selectedDateWaterGlasses = selectedDateWaterGlasses,
                diaryEntries = diaryEntries,
                recentScans = recentScans,
                bannerMessage = bannerMessage,
                onTakePhotoClick = onTakePhotoClick,
                onPickGalleryClick = onPickGalleryClick,
                onWriteMealClick = { openTextMealSheet(draft = null, targetDateKey = null) },
                onWriteDiaryMealClick = { openTextMealSheet(draft = null, targetDateKey = selectedDateKey) },
                onSaveGoal = viewModel::saveDailyGoal,
                onAddWaterGlass = { viewModel.adjustSelectedDayWater(1) },
                onRemoveWaterGlass = { viewModel.adjustSelectedDayWater(-1) },
                onSelectDate = viewModel::selectDate,
                onPrevWeekClick = { viewModel.shiftDisplayedWeek(-1) },
                onNextWeekClick = { viewModel.shiftDisplayedWeek(1) },
                onJumpToTodayClick = viewModel::jumpToToday,
                onUpdateDiaryEntry = viewModel::updateDiaryEntry,
                onRemoveDiaryEntry = viewModel::removeDiaryEntry,
                onOpenRecentScan = viewModel::openRecentScan,
                onRemoveRecentScan = viewModel::removeRecentScan,
                onDismissBanner = viewModel::dismissBannerMessage
            )
        }

        is ScannerUiState.Analyzing -> {
            AnalyzingScreen(
                previewBitmap = state.previewBitmap,
                textInput = state.textInput,
                onCancelClick = viewModel::cancelAnalysis
            )
        }

        is ScannerUiState.Success -> {
            AnalysisResultScreen(
                result = state.result,
                adjustment = state.adjustment,
                targetDateKey = state.targetDateKey,
                loggedEntryId = state.loggedEntryId,
                loggedSnapshot = state.loggedSnapshot,
                dailyGoal = dailyGoal,
                targetDayTotals = analysisTargetTotals,
                onPresetMultiplierSelect = viewModel::selectPresetMultiplier,
                onWeightChange = viewModel::updateMealWeight,
                onCaloriesChange = viewModel::updateMealCalories,
                onResetAdjustment = viewModel::resetMealAdjustment,
                onAddToDiaryClick = viewModel::addCurrentScanToDiary,
                onRemoveFromDiaryClick = viewModel::removeCurrentScanFromDiary,
                onLeaveOutClick = viewModel::returnToScanner,
                onBackClick = viewModel::returnToScanner,
                onTakePhotoClick = onTakePhotoClick,
                onPickGalleryClick = onPickGalleryClick,
                onWriteMealClick = {
                    openTextMealSheet(
                        draft = null,
                        targetDateKey = state.targetDateKey.takeIf { it.isNotBlank() }
                    )
                }
            )
        }

        is ScannerUiState.NotFood -> {
            FeedbackErrorScreen(
                previewBitmap = state.previewBitmap,
                textInput = state.textInput,
                isNotFood = true,
                message = state.explanation,
                canRetry = false,
                onRetryClick = {},
                onEditTextClick = {
                    openTextMealSheet(
                        draft = state.textInput,
                        targetDateKey = analysisTargetDateKey
                    )
                },
                onTakePhotoClick = onTakePhotoClick,
                onPickGalleryClick = onPickGalleryClick,
                onWriteMealClick = {
                    openTextMealSheet(draft = null, targetDateKey = analysisTargetDateKey)
                },
                onBackClick = viewModel::returnToScanner
            )
        }

        is ScannerUiState.Error -> {
            FeedbackErrorScreen(
                previewBitmap = state.previewBitmap,
                textInput = state.textInput,
                isNotFood = false,
                message = state.message,
                canRetry = state.previewBitmap != null || state.textInput != null,
                onRetryClick = viewModel::retryLastAnalysis,
                onEditTextClick = {
                    openTextMealSheet(
                        draft = state.textInput,
                        targetDateKey = analysisTargetDateKey
                    )
                },
                onTakePhotoClick = onTakePhotoClick,
                onPickGalleryClick = onPickGalleryClick,
                onWriteMealClick = {
                    openTextMealSheet(draft = null, targetDateKey = analysisTargetDateKey)
                },
                onBackClick = viewModel::returnToScanner
            )
        }
    }

    if (showTextMealSheet) {
        val resolvedSheetDate = textMealSheetTargetDateKey
        val targetDayLabel = when {
            resolvedSheetDate.isNullOrBlank() || DateUtils.isToday(resolvedSheetDate) -> null
            DateUtils.isYesterday(resolvedSheetDate) -> context.getString(R.string.day_yesterday)
            else -> DateUtils.formatShortItalianDate(resolvedSheetDate)
        }
        TextMealInputSheet(
            initialInput = textMealSheetDraft,
            targetDayLabel = targetDayLabel,
            onAnalyze = { input ->
                showTextMealSheet = false
                viewModel.analyzeFoodText(input, targetDateKey = resolvedSheetDate)
            },
            onDismiss = {
                showTextMealSheet = false
            }
        )
    }

    if (showNotificationOnboarding) {
        NotificationOnboardingDialog(
            onEnableClick = {
                NotificationPreferences.setNotificationOnboardingShown(context, true)
                showNotificationOnboarding = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !HydrationReminderManager.hasNotificationPermission(context)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    NotificationPreferences.setMorningReminderEnabled(context, true)
                    MorningReminderManager.syncSchedule(context)
                }
            },
            onSkipClick = {
                NotificationPreferences.setNotificationOnboardingShown(context, true)
                NotificationPreferences.setMorningReminderEnabled(context, false)
                MorningReminderManager.cancel(context)
                showNotificationOnboarding = false
            }
        )
    }
}
