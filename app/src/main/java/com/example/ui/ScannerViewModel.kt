package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FoodNutritionAnalyzer
import com.example.model.FoodAnalysisOutcome
import com.example.model.FoodAnalysisResult
import com.example.model.ScannerUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ScannerViewModel"
private const val MAX_RECENT_SCANS = 15

class ScannerViewModel(
    private val analyzer: FoodNutritionAnalyzer = FoodNutritionAnalyzer()
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private val _recentScans = MutableStateFlow<List<FoodAnalysisResult>>(emptyList())
    val recentScans: StateFlow<List<FoodAnalysisResult>> = _recentScans.asStateFlow()

    private val _userNote = MutableStateFlow("")
    val userNote: StateFlow<String> = _userNote.asStateFlow()

    private val _selectedQuickTags = MutableStateFlow<Set<String>>(emptySet())
    val selectedQuickTags: StateFlow<Set<String>> = _selectedQuickTags.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private var lastAnalyzedBitmap: Bitmap? = null
    private var analysisJob: Job? = null

    fun updateUserNote(note: String) {
        _userNote.value = note
    }

    fun toggleQuickTag(tag: String) {
        _selectedQuickTags.update { current ->
            if (tag in current) current - tag else current + tag
        }
    }

    fun showBannerMessage(message: String) {
        _bannerMessage.value = message
    }

    fun dismissBannerMessage() {
        _bannerMessage.value = null
    }

    fun analyzePhoto(bitmap: Bitmap) {
        analysisJob?.cancel()
        lastAnalyzedBitmap = bitmap
        _bannerMessage.value = null
        _uiState.value = ScannerUiState.Analyzing(previewBitmap = bitmap)

        val combinedNote = buildCombinedNote()

        analysisJob = viewModelScope.launch {
            try {
                when (val outcome = analyzer.analyzeFoodImage(bitmap, combinedNote)) {
                    is FoodAnalysisOutcome.ValidFood -> {
                        val result = outcome.result
                        _recentScans.update { current ->
                            (listOf(result) + current).take(MAX_RECENT_SCANS)
                        }
                        _uiState.value = ScannerUiState.Success(
                            result = result,
                            portionMultiplier = 1.0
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
                    message = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Si è verificato un errore durante l'analisi della foto."
                )
            }
        }
    }

    fun retryLastAnalysis() {
        val bitmap = lastAnalyzedBitmap ?: return
        analyzePhoto(bitmap)
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        analysisJob = null
        _uiState.value = ScannerUiState.Idle
    }

    fun setPortionMultiplier(multiplier: Double) {
        val current = _uiState.value
        if (current is ScannerUiState.Success) {
            _uiState.value = current.copy(portionMultiplier = multiplier)
        }
    }

    fun openRecentScan(result: FoodAnalysisResult) {
        lastAnalyzedBitmap = result.photo
        _uiState.value = ScannerUiState.Success(
            result = result,
            portionMultiplier = 1.0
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

    private fun buildCombinedNote(): String {
        val parts = buildList {
            _selectedQuickTags.value.forEach { add(it) }
            val typed = _userNote.value.trim()
            if (typed.isNotEmpty()) add(typed)
        }
        return parts.joinToString(", ")
    }
}
