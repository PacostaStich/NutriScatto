package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.FoodNutritionAnalyzer
import com.example.data.NutriScattoDatabase
import com.example.data.NutritionLogRepository
import com.example.model.DailyGoal
import com.example.model.DailyTotals
import com.example.model.DiaryEntryEditDraft
import com.example.model.FoodAnalysisOutcome
import com.example.model.FoodAnalysisResult
import com.example.model.FoodLogEntry
import com.example.model.LoggedMealSnapshot
import com.example.model.MealPortionAdjustment
import com.example.model.ScannerUiState
import com.example.model.TextMealInput
import com.example.model.WeeklyCalendarEvaluator
import com.example.model.WeeklyCalendarState
import com.example.util.DateUtils
import com.example.util.HydrationReminderManager
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.UnsupportedUserLocationException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ScannerViewModel"
private const val MAX_RECENT_SCANS = 15

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerViewModel(
    private val appContext: Context,
    private val repository: NutritionLogRepository,
    private val analyzer: FoodNutritionAnalyzer = FoodNutritionAnalyzer()
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private val _recentScans = MutableStateFlow<List<FoodAnalysisResult>>(emptyList())
    val recentScans: StateFlow<List<FoodAnalysisResult>> = _recentScans.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _selectedDateKey = MutableStateFlow(DateUtils.todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _displayedWeekStartKey = MutableStateFlow(
        DateUtils.weekStartDateKey(DateUtils.todayDateKey())
    )

    val dailyGoal: StateFlow<DailyGoal> = repository.dailyGoalFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DailyGoal()
        )

    val selectedDateEntries: StateFlow<List<FoodLogEntry>> = _selectedDateKey
        .flatMapLatest { dateKey -> repository.observeEntriesForDate(dateKey) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val selectedDateWaterGlasses: StateFlow<Int> = _selectedDateKey
        .flatMapLatest { dateKey -> repository.observeWaterGlassesForDate(dateKey) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val selectedDateTotals: StateFlow<DailyTotals> = selectedDateEntries
        .map { entries -> entries.sumTotals() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DailyTotals()
        )

    private val _todayDateKey = MutableStateFlow(DateUtils.todayDateKey())
    private val _analysisTargetDateKey = MutableStateFlow(DateUtils.todayDateKey())
    val analysisTargetDateKey: StateFlow<String> = _analysisTargetDateKey.asStateFlow()

    val todayTotals: StateFlow<DailyTotals> = _todayDateKey
        .flatMapLatest { today -> repository.observeEntriesForDate(today) }
        .map { entries -> entries.sumTotals() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DailyTotals()
        )

    val analysisTargetTotals: StateFlow<DailyTotals> = _analysisTargetDateKey
        .flatMapLatest { dateKey -> repository.observeEntriesForDate(dateKey) }
        .map { entries -> entries.sumTotals() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DailyTotals()
        )

    val todayWaterGlasses: StateFlow<Int> = _todayDateKey
        .flatMapLatest { today -> repository.observeWaterGlassesForDate(today) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val weeklyCalendarState: StateFlow<WeeklyCalendarState> = _displayedWeekStartKey
        .flatMapLatest { weekStart ->
            val weekEnd = DateUtils.shiftDateKey(weekStart, 6)
            combine(
                repository.observeDailyAggregatesInRange(weekStart, weekEnd),
                repository.observeHydrationInRange(weekStart, weekEnd),
                _selectedDateKey,
                _todayDateKey,
                dailyGoal
            ) { aggregates, hydration, selectedKey, todayKey, goal ->
                WeeklyCalendarEvaluator.buildWeekState(
                    weekStartKey = weekStart,
                    selectedDateKey = selectedKey,
                    todayKey = todayKey,
                    goal = goal,
                    aggregatesByDate = aggregates,
                    hydrationByDate = hydration
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WeeklyCalendarEvaluator.buildWeekState(
                weekStartKey = _displayedWeekStartKey.value,
                selectedDateKey = _selectedDateKey.value,
                todayKey = _todayDateKey.value,
                goal = DailyGoal(),
                aggregatesByDate = emptyMap(),
                hydrationByDate = emptyMap()
            )
        )

    private var lastAnalyzedBitmap: Bitmap? = null
    private var lastAnalyzedTextInput: TextMealInput? = null
    private var lastTargetDateKey: String = DateUtils.todayDateKey()
    private var analysisJob: Job? = null

    init {
        viewModelScope.launch {
            val goal = repository.getDailyGoalOnce()
            runCatching {
                HydrationReminderManager.ensureMigratedSchedule(
                    context = appContext,
                    enabled = goal.hydrationReminderEnabled,
                    intervalMinutes = goal.hydrationReminderIntervalMinutes
                )
            }
        }
    }

    fun refreshTodayIfNeeded() {
        val currentToday = DateUtils.todayDateKey()
        val previousToday = _todayDateKey.value
        if (previousToday != currentToday) {
            val wasViewingPreviousToday = _selectedDateKey.value == previousToday
            val wasViewingPreviousWeek =
                _displayedWeekStartKey.value == DateUtils.weekStartDateKey(previousToday)
            _todayDateKey.value = currentToday
            if (wasViewingPreviousToday) {
                _selectedDateKey.value = currentToday
            }
            if (wasViewingPreviousWeek) {
                _displayedWeekStartKey.value = DateUtils.weekStartDateKey(currentToday)
            }
        }
    }

    fun showBannerMessage(message: String) {
        _bannerMessage.value = message
    }

    fun dismissBannerMessage() {
        _bannerMessage.value = null
    }

    fun saveDailyGoal(goal: DailyGoal) {
        viewModelScope.launch {
            val effectiveReminderEnabled = goal.hydrationReminderEnabled &&
                HydrationReminderManager.hasNotificationPermission(appContext)
            val persistedGoal = goal.copy(hydrationReminderEnabled = effectiveReminderEnabled)
            repository.saveDailyGoal(persistedGoal)
            HydrationReminderManager.syncSchedule(
                context = appContext,
                enabled = persistedGoal.hydrationReminderEnabled,
                intervalMinutes = persistedGoal.hydrationReminderIntervalMinutes
            )
            _uiState.value = ScannerUiState.Idle
        }
    }

    fun adjustSelectedDayWater(delta: Int) {
        refreshTodayIfNeeded()
        val targetDate = _selectedDateKey.value
        viewModelScope.launch {
            repository.adjustWaterGlasses(targetDate, delta)
        }
    }

    fun selectDate(dateKey: String) {
        refreshTodayIfNeeded()
        if (dateKey <= _todayDateKey.value) {
            _selectedDateKey.value = dateKey
            _displayedWeekStartKey.value = DateUtils.weekStartDateKey(dateKey)
        }
    }

    fun shiftDisplayedWeek(deltaWeeks: Int) {
        refreshTodayIfNeeded()
        val today = _todayDateKey.value
        val currentWeekStart = DateUtils.weekStartDateKey(today)
        val targetWeekStart = DateUtils.shiftWeekStartKey(_displayedWeekStartKey.value, deltaWeeks)
        if (targetWeekStart <= currentWeekStart) {
            _displayedWeekStartKey.value = targetWeekStart
            _selectedDateKey.value = if (targetWeekStart == currentWeekStart) {
                today
            } else {
                DateUtils.shiftDateKey(targetWeekStart, 6)
            }
        }
    }

    fun jumpToToday() {
        refreshTodayIfNeeded()
        val today = _todayDateKey.value
        _selectedDateKey.value = today
        _displayedWeekStartKey.value = DateUtils.weekStartDateKey(today)
    }

    fun shiftSelectedDay(deltaDays: Int) {
        refreshTodayIfNeeded()
        val current = _selectedDateKey.value
        val shifted = DateUtils.shiftDateKey(current, deltaDays)
        val today = _todayDateKey.value
        if (shifted <= today) {
            _selectedDateKey.value = shifted
            _displayedWeekStartKey.value = DateUtils.weekStartDateKey(shifted)
        }
    }

    fun analyzePhoto(bitmap: Bitmap, targetDateKey: String? = null) {
        refreshTodayIfNeeded()
        val resolvedDateKey = resolveTargetDateKey(targetDateKey)
        analysisJob?.cancel()
        lastAnalyzedBitmap = bitmap
        lastAnalyzedTextInput = null
        lastTargetDateKey = resolvedDateKey
        _analysisTargetDateKey.value = resolvedDateKey
        _bannerMessage.value = null
        _uiState.value = ScannerUiState.Analyzing(previewBitmap = bitmap)

        analysisJob = viewModelScope.launch {
            try {
                when (val outcome = analyzer.analyzeFoodImage(bitmap)) {
                    is FoodAnalysisOutcome.ValidFood -> {
                        val result = outcome.result
                        _recentScans.update { current ->
                            (listOf(result) + current).take(MAX_RECENT_SCANS)
                        }
                        _uiState.value = ScannerUiState.Success(
                            result = result,
                            adjustment = MealPortionAdjustment.fromResult(result),
                            targetDateKey = resolvedDateKey,
                            loggedEntryId = null,
                            loggedSnapshot = null
                        )
                    }
                    is FoodAnalysisOutcome.NotFoodOrDrink -> {
                        _uiState.value = ScannerUiState.NotFood(
                            previewBitmap = bitmap,
                            explanation = outcome.explanation
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Food analysis timed out after fallback attempt", e)
                _uiState.value = ScannerUiState.Error(
                    previewBitmap = bitmap,
                    message = "L'analisi ha richiesto troppo tempo. Controlla la connessione e riprova."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Food analysis failed", e)
                _uiState.value = ScannerUiState.Error(
                    previewBitmap = bitmap,
                    message = mapAnalysisErrorMessage(
                        e = e,
                        fallback = "Si è verificato un errore durante l'analisi della foto."
                    )
                )
            }
        }
    }

    fun analyzeFoodText(input: TextMealInput, targetDateKey: String? = null) {
        if (!input.isValid) return
        refreshTodayIfNeeded()
        val resolvedDateKey = resolveTargetDateKey(targetDateKey)
        analysisJob?.cancel()
        lastAnalyzedBitmap = null
        lastAnalyzedTextInput = input
        lastTargetDateKey = resolvedDateKey
        _analysisTargetDateKey.value = resolvedDateKey
        _bannerMessage.value = null
        _uiState.value = ScannerUiState.Analyzing(textInput = input)

        analysisJob = viewModelScope.launch {
            try {
                when (val outcome = analyzer.analyzeFoodText(input)) {
                    is FoodAnalysisOutcome.ValidFood -> {
                        val result = outcome.result
                        _recentScans.update { current ->
                            (listOf(result) + current).take(MAX_RECENT_SCANS)
                        }
                        _uiState.value = ScannerUiState.Success(
                            result = result,
                            adjustment = MealPortionAdjustment.fromResult(result),
                            targetDateKey = resolvedDateKey,
                            loggedEntryId = null,
                            loggedSnapshot = null
                        )
                    }
                    is FoodAnalysisOutcome.NotFoodOrDrink -> {
                        _uiState.value = ScannerUiState.NotFood(
                            textInput = input,
                            explanation = outcome.explanation
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Text food analysis timed out after fallback attempt", e)
                _uiState.value = ScannerUiState.Error(
                    textInput = input,
                    message = "L'analisi ha richiesto troppo tempo. Controlla la connessione e riprova."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Text food analysis failed", e)
                _uiState.value = ScannerUiState.Error(
                    textInput = input,
                    message = mapAnalysisErrorMessage(
                        e = e,
                        fallback = "Si è verificato un errore durante l'analisi della descrizione."
                    )
                )
            }
        }
    }

    private fun resolveTargetDateKey(requested: String?): String {
        val today = _todayDateKey.value
        val candidate = requested?.takeIf { it.isNotBlank() } ?: today
        return if (candidate <= today) candidate else today
    }

    private fun mapAnalysisErrorMessage(e: Exception, fallback: String): String =
        formatFoodAnalysisErrorMessage(e = e, fallback = fallback)

    fun retryLastAnalysis() {
        val bitmap = lastAnalyzedBitmap
        if (bitmap != null) {
            analyzePhoto(bitmap, targetDateKey = lastTargetDateKey)
            return
        }
        val textInput = lastAnalyzedTextInput ?: return
        analyzeFoodText(textInput, targetDateKey = lastTargetDateKey)
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        analysisJob = null
        _uiState.value = ScannerUiState.Idle
    }

    fun selectPresetMultiplier(multiplier: Double) {
        val current = _uiState.value as? ScannerUiState.Success ?: return
        _uiState.value = current.copy(
            adjustment = current.adjustment.withPresetMultiplier(current.result, multiplier)
        )
    }

    fun updateMealWeight(weightOrVolume: Int) {
        val current = _uiState.value as? ScannerUiState.Success ?: return
        _uiState.value = current.copy(
            adjustment = current.adjustment.withWeight(current.result, weightOrVolume)
        )
    }

    fun updateMealCalories(caloriesKcal: Int) {
        val current = _uiState.value as? ScannerUiState.Success ?: return
        _uiState.value = current.copy(
            adjustment = current.adjustment.withCalories(current.result, caloriesKcal)
        )
    }

    fun resetMealAdjustment() {
        val current = _uiState.value as? ScannerUiState.Success ?: return
        _uiState.value = current.copy(
            adjustment = MealPortionAdjustment.fromResult(current.result)
        )
    }

    fun addCurrentScanToDiary() {
        val current = _uiState.value as? ScannerUiState.Success ?: return
        refreshTodayIfNeeded()
        viewModelScope.launch {
            val snapshot = LoggedMealSnapshot(
                weightOrVolume = current.adjustment.weightOrVolume,
                caloriesKcal = current.adjustment.caloriesKcal,
                nutrition = current.adjustment.effectiveNutrition(current.result)
            )
            val existingId = current.loggedEntryId
            if (existingId != null) {
                repository.updateLoggedMeal(
                    entryId = existingId,
                    result = current.result,
                    adjustment = current.adjustment
                )
                _uiState.value = current.copy(loggedSnapshot = snapshot)
            } else {
                val targetDate = resolveTargetDateKey(current.targetDateKey)
                val newId = repository.addFoodToLog(
                    result = current.result,
                    adjustment = current.adjustment,
                    dateKey = targetDate
                )
                _selectedDateKey.value = targetDate
                _displayedWeekStartKey.value = DateUtils.weekStartDateKey(targetDate)
                _uiState.value = current.copy(
                    targetDateKey = targetDate,
                    loggedEntryId = newId,
                    loggedSnapshot = snapshot
                )
            }
        }
    }

    fun removeCurrentScanFromDiary() {
        val current = _uiState.value as? ScannerUiState.Success ?: return
        val entryId = current.loggedEntryId ?: return
        viewModelScope.launch {
            repository.removeEntry(entryId)
            _uiState.value = current.copy(
                loggedEntryId = null,
                loggedSnapshot = null
            )
        }
    }

    fun updateDiaryEntry(entry: FoodLogEntry, draft: DiaryEntryEditDraft) {
        viewModelScope.launch {
            repository.updateDiaryEntry(entry, draft)
            val current = _uiState.value
            if (current is ScannerUiState.Success && current.loggedEntryId == entry.id) {
                val updatedWeight = draft.weightOrVolume ?: current.adjustment.weightOrVolume
                val updatedAdjustment = current.adjustment
                    .withWeight(current.result, updatedWeight)
                    .withCalories(current.result, draft.caloriesKcal)
                _uiState.value = current.copy(
                    adjustment = updatedAdjustment,
                    loggedSnapshot = LoggedMealSnapshot(
                        weightOrVolume = updatedAdjustment.weightOrVolume,
                        caloriesKcal = updatedAdjustment.caloriesKcal,
                        nutrition = updatedAdjustment.effectiveNutrition(current.result)
                    )
                )
            }
        }
    }

    fun copyDiaryEntryToToday(entry: FoodLogEntry) {
        refreshTodayIfNeeded()
        val today = _todayDateKey.value
        viewModelScope.launch {
            repository.copyEntryToDate(entry = entry, targetDateKey = today)
        }
    }

    fun removeDiaryEntry(entryId: Long) {
        viewModelScope.launch {
            repository.removeEntry(entryId)
            val current = _uiState.value
            if (current is ScannerUiState.Success && current.loggedEntryId == entryId) {
                _uiState.value = current.copy(loggedEntryId = null, loggedSnapshot = null)
            }
        }
    }

    fun openRecentScan(result: FoodAnalysisResult) {
        refreshTodayIfNeeded()
        val today = _todayDateKey.value
        lastAnalyzedBitmap = result.photo
        lastAnalyzedTextInput = null
        lastTargetDateKey = today
        _analysisTargetDateKey.value = today
        _uiState.value = ScannerUiState.Success(
            result = result,
            adjustment = MealPortionAdjustment.fromResult(result),
            targetDateKey = today,
            loggedEntryId = null,
            loggedSnapshot = null
        )
    }

    fun removeRecentScan(id: String) {
        _recentScans.update { list -> list.filterNot { it.id == id } }
    }

    fun returnToScanner() {
        analysisJob?.cancel()
        analysisJob = null
        _uiState.value = ScannerUiState.Idle
    }

    private fun List<FoodLogEntry>.sumTotals(): DailyTotals = DailyTotals(
        caloriesKcal = sumOf { it.caloriesKcal },
        proteinGrams = sumOf { it.proteinGrams },
        carbsGrams = sumOf { it.carbsGrams },
        fatGrams = sumOf { it.fatGrams }
    )

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = NutriScattoDatabase.getInstance(appContext)
                    val repo = NutritionLogRepository(appContext, db.nutritionDao())
                    return ScannerViewModel(
                        appContext = appContext,
                        repository = repo
                    ) as T
                }
            }
        }
    }
}

private const val GENERIC_FIREBASE_UNKNOWN_MESSAGE = "something unexpected happened"

internal fun formatFoodAnalysisErrorMessage(e: Exception, fallback: String): String {
    val chain = mutableListOf<Throwable>()
    val seen = mutableSetOf<Throwable>()
    var current: Throwable? = e
    while (current != null && chain.size < 8 && seen.add(current)) {
        chain.add(current)
        current = current.cause
    }

    val messages = chain.flatMap { t ->
        listOfNotNull(t.message, t.localizedMessage)
    }.map { it.trim() }.filter { it.isNotEmpty() }

    if (messages.any { it.contains("app check", ignoreCase = true) }) {
        return "Verifica di sicurezza dell'app non riuscita (App Check). Controlla connessione e data/ora automatiche del dispositivo, poi riprova."
    }

    if (chain.any { it is RequestTimeoutException || it is SocketTimeoutException || it is TimeoutCancellationException } ||
        messages.any { it.contains("deadline exceeded", ignoreCase = true) || it.contains("timed out", ignoreCase = true) }
    ) {
        return "L'analisi ha richiesto troppo tempo. Controlla la connessione e riprova."
    }

    if (chain.any { it is SSLException }) {
        return "Connessione sicura non riuscita. Controlla la rete e che data/ora del dispositivo siano automatiche, poi riprova."
    }

    if (chain.any { it is UnknownHostException || it is ConnectException || it is NoRouteToHostException || it is SocketException }) {
        return "Problema di connessione durante l'analisi. Controlla la rete Internet e riprova."
    }

    if (chain.any { it is InvalidAPIKeyException }) {
        return "Configurazione del servizio IA non valida (chiave API)."
    }

    if (chain.any { it is ServiceDisabledException }) {
        return "Servizio di analisi IA disabilitato per questo progetto."
    }

    if (chain.any { it is UnsupportedUserLocationException }) {
        return "Servizio di analisi IA non disponibile nella tua area geografica."
    }

    if (chain.any { it is QuotaExceededException }) {
        return "Limite temporaneo di richieste raggiunto. Attendi qualche minuto e riprova."
    }

    val isGenericUnknown = e is UnknownException ||
        e.localizedMessage.orEmpty().trim().trimEnd('.').equals(GENERIC_FIREBASE_UNKNOWN_MESSAGE, ignoreCase = true)

    if (isGenericUnknown) {
        val cause = chain.drop(1).firstOrNull()
        if (cause != null) {
            val causeMessage = cause.localizedMessage
                ?.takeIf { it.isNotBlank() && !it.trim().trimEnd('.').equals(GENERIC_FIREBASE_UNKNOWN_MESSAGE, ignoreCase = true) }
            val detail = if (causeMessage != null) {
                "${cause::class.java.simpleName}: $causeMessage"
            } else {
                cause::class.java.simpleName
            }
            return "$fallback\nDettaglio: $detail"
        }
        return fallback
    }

    val directMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
    return directMessage ?: fallback
}
