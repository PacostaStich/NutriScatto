package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.FoodAnalysisOutcome
import com.example.model.FoodAnalysisResult
import com.example.model.NutriGrade
import com.example.model.NutritionValues
import com.example.model.TextMealInput
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SerializationException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "FoodNutritionAnalyzer"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class FoodNutritionAnalyzer {

    private val nutritionResponseSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "isFoodOrDrink" to Schema.boolean(
                    description = "True if the photo or text description clearly refers to a food, meal, snack, ingredient, or beverage. False otherwise."
                ),
                "notFoodReason" to Schema.string(
                    description = "If isFoodOrDrink is false, brief polite explanation in Italian of what was seen or described instead.",
                    nullable = true
                ),
                "foodName" to Schema.string(
                    description = "Clear Italian name of the dish, food, or beverage (e.g., 'Pasta al pomodoro e basilico', 'Cappuccino', 'Insalata con salmone e avocado')."
                ),
                "category" to Schema.enumeration(
                    values = listOf("Cibo", "Piatto unico", "Bevanda", "Snack", "Dolce", "Frutta e Verdura"),
                    description = "Category in Italian."
                ),
                "servingDescription" to Schema.string(
                    description = "Estimated visible serving description in Italian (e.g., '1 piatto medio (~280 g)' or '1 bicchiere (~250 ml)')."
                ),
                "servingWeightOrVolume" to Schema.integer(
                    description = "Estimated numeric weight in grams or volume in ml for the visible portion."
                ),
                "servingUnit" to Schema.enumeration(
                    values = listOf("g", "ml"),
                    description = "Unit for servingWeightOrVolume."
                ),
                "caloriesKcal" to Schema.integer(
                    description = "Estimated total calories in kcal for the visible portion."
                ),
                "proteinGrams" to Schema.double(
                    description = "Estimated protein in grams."
                ),
                "carbsGrams" to Schema.double(
                    description = "Estimated total carbohydrates in grams."
                ),
                "fatGrams" to Schema.double(
                    description = "Estimated total fat in grams."
                ),
                "sugarsGrams" to Schema.double(
                    description = "Estimated sugars in grams."
                ),
                "saturatedFatGrams" to Schema.double(
                    description = "Estimated saturated fat in grams."
                ),
                "fiberGrams" to Schema.double(
                    description = "Estimated dietary fiber in grams."
                ),
                "sodiumMg" to Schema.integer(
                    description = "Estimated sodium in milligrams."
                ),
                "cholesterolMg" to Schema.integer(
                    description = "Estimated cholesterol in milligrams."
                ),
                "healthScore" to Schema.integer(
                    description = "Overall healthiness score from 0 (very unhealthy) to 100 (very healthy) based on nutrient density, processing level, added sugars, saturated fat, sodium, fiber, and balance."
                ),
                "nutriGrade" to Schema.enumeration(
                    values = listOf("A", "B", "C", "D", "E"),
                    description = "Nutri-Score style letter grade from A (most healthy) to E (least healthy), consistent with healthScore."
                ),
                "healthVerdict" to Schema.string(
                    description = "Short Italian verdict label (2-4 words, e.g., 'Scelta eccellente', 'Equilibrato e nutriente', 'Consumo moderato', 'Consumo occasionale', 'Poco salutare')."
                ),
                "healthSummary" to Schema.string(
                    description = "Clear 2-sentence Italian evaluation explaining why this food or drink received its health score."
                ),
                "pros" to Schema.array(
                    items = Schema.string(),
                    description = "2 to 4 concise nutritional strengths in Italian."
                ),
                "cons" to Schema.array(
                    items = Schema.string(),
                    description = "1 to 4 concise nutritional cautions or drawbacks in Italian (empty if none)."
                ),
                "keyMicronutrients" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 5 notable vitamins or minerals present in Italian (e.g., 'Vitamina C', 'Potassio', 'Omega-3', 'Calcio')."
                ),
                "ingredients" to Schema.array(
                    items = Schema.string(),
                    description = "Visible or likely primary ingredients in Italian."
                ),
                "allergens" to Schema.array(
                    items = Schema.string(),
                    description = "Potential common allergens in Italian (e.g., 'Glutine', 'Lattosio', 'Pesce', 'Frutta a guscio', 'Uova', 'Soia'), or empty if none."
                ),
                "nutritionAdvice" to Schema.string(
                    description = "One practical, actionable Italian nutritionist tip for enjoying or balancing this food/drink."
                ),
                "healthierAlternative" to Schema.string(
                    description = "A realistic healthier swap or improvement in Italian (if already very healthy, suggest an ideal pairing)."
                ),
                "confidenceLevel" to Schema.enumeration(
                    values = listOf("Alta", "Media", "Bassa"),
                    description = "Estimation confidence level in Italian."
                )
            ),
            optionalProperties = listOf("notFoodReason")
        )
    }

    private val systemPrompt = content {
        text(
            """
            Sei un nutrizionista clinico esperto in analisi nutrizionale di alimenti e bevande, sia da foto sia da descrizione testuale.
            Analizza con precisione scientifica l'immagine o la descrizione fornita (cibo, piatto cucinato, pasto composto, snack, frutta, dolce o bevanda, inclusi prodotti confezionati o etichette visibili).
            Regole fondamentali:
            1. Se l'immagine o il testo NON riguarda cibo o bevande (es. oggetti, testi casuali o incomprensibili), imposta isFoodOrDrink = false e spiega brevemente in italiano in notFoodReason il motivo.
            2. Se riguarda cibo o bevande, stima realisticamente la porzione (peso in g o volume in ml) e calcola calorie (kcal) e valori nutrizionali coerenti tra loro (proteine ~4 kcal/g, carboidrati ~4 kcal/g, grassi ~9 kcal/g, alcol ~7 kcal/g se presente).
            3. Se l'utente specifica un peso in g o un volume in ml esatto, rispettalo rigorosamente in servingWeightOrVolume e servingUnit e calcola tutti i valori nutrizionali esattamente per quella quantità.
            4. Se l'utente descrive più alimenti o bevande insieme nella stessa frase (pasto completo), aggregali in un'unica voce con nome chiaro, peso/volume complessivo, somma coerente di calorie e macro, tutti gli ingredienti principali in ingredients e valutazione complessiva.
            5. Valuta la salubrità con obiettività (healthScore 0-100 e nutriGrade A-E):
               - A (80-100): alimenti freschi, minimamente processati, ricchi di fibre/micronutrienti, equilibrati.
               - B (65-79): buone scelte quotidiane con lievi eccessi o densità moderata.
               - C (45-64): consumo moderato, bilanciamento intermedio o porzione calorica.
               - D (25-44): consumo occasionale, ricchi di zuccheri, grassi saturi, sodio o ultra-processati.
               - E (0-24): poco salutare, elevato carico di zuccheri aggiunti, grassi trans/saturi, alcol o ultra-processati.
            6. Rispondi SEMPRE interamente in italiano chiaro, conciso, utile e non giudicante.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = nutritionResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildConfig(level),
            systemInstruction = systemPrompt
        )

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL returns HTTP 400).
        createModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    internal fun throwableChain(error: Throwable, maxDepth: Int = 8): List<Throwable> {
        val chain = mutableListOf<Throwable>()
        val seen = mutableSetOf<Throwable>()
        var current: Throwable? = error
        while (current != null && chain.size < maxDepth && seen.add(current)) {
            chain.add(current)
            current = current.cause
        }
        return chain
    }

    internal fun isTransientAiFailure(e: Exception): Boolean {
        val chain = throwableChain(e)
        val combinedMessages = chain.mapNotNull { it.message?.lowercase() }
        val isNonTransient = combinedMessages.any { message ->
            "app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)
        }
        if (isNonTransient) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is UnknownException || e is SerializationException) {
            return true
        }
        if (e is ServerException) {
            return combinedMessages.any { message ->
                TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                    TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
            }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            val causeSummary = throwableChain(e).joinToString(" -> ") { t ->
                val msg = t.message?.takeIf { it.isNotBlank() }
                if (msg != null) "${t::class.java.simpleName}: $msg" else t::class.java.simpleName
            }
            Log.w(TAG, "Primary model failed ($causeSummary); falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeFoodImage(
        bitmap: Bitmap
    ): FoodAnalysisOutcome {
        val promptContent = content {
            image(bitmap)
            text("Analizza questo alimento o bevanda, stima porzione, calorie, valori nutrizionali e indice di salubrità.")
        }

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Il modello ha restituito una risposta vuota.")
        }

        return parseResponse(rawJson, bitmap = bitmap, textInput = null)
    }

    suspend fun analyzeFoodText(
        input: TextMealInput
    ): FoodAnalysisOutcome {
        val promptContent = content {
            text(input.buildPromptText())
        }

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Il modello ha restituito una risposta vuota.")
        }

        return parseResponse(rawJson, bitmap = null, textInput = input)
    }

    internal fun parseResponse(
        jsonString: String,
        bitmap: Bitmap? = null,
        textInput: TextMealInput? = null
    ): FoodAnalysisOutcome {
        val json = JSONObject(jsonString)
        val isFoodOrDrink = json.optBoolean("isFoodOrDrink", true)
        if (!isFoodOrDrink) {
            val defaultReason = if (textInput != null) {
                "La descrizione inserita non sembra riferirsi a un alimento o a una bevanda. Prova a indicare un piatto, uno snack o una bevanda."
            } else {
                "L'immagine non sembra ritrarre un alimento o una bevanda. Prova a scattare una foto più chiara del piatto o del bicchiere."
            }
            val reason = json.optString("notFoodReason", defaultReason).ifBlank { defaultReason }
            return FoodAnalysisOutcome.NotFoodOrDrink(reason)
        }

        val nutrition = NutritionValues(
            caloriesKcal = json.optInt("caloriesKcal", 0).coerceAtLeast(0),
            proteinGrams = json.optDouble("proteinGrams", 0.0).coerceAtLeast(0.0),
            carbsGrams = json.optDouble("carbsGrams", 0.0).coerceAtLeast(0.0),
            fatGrams = json.optDouble("fatGrams", 0.0).coerceAtLeast(0.0),
            sugarsGrams = json.optDouble("sugarsGrams", 0.0).coerceAtLeast(0.0),
            saturatedFatGrams = json.optDouble("saturatedFatGrams", 0.0).coerceAtLeast(0.0),
            fiberGrams = json.optDouble("fiberGrams", 0.0).coerceAtLeast(0.0),
            sodiumMg = json.optInt("sodiumMg", 0).coerceAtLeast(0),
            cholesterolMg = json.optInt("cholesterolMg", 0).coerceAtLeast(0)
        )

        val result = FoodAnalysisResult(
            id = UUID.randomUUID().toString(),
            timestampMs = System.currentTimeMillis(),
            photo = bitmap,
            inputDescription = textInput?.formatSummaryLabel(),
            foodName = json.optString("foodName", "Alimento rilevato"),
            category = json.optString("category", "Cibo"),
            servingDescription = json.optString("servingDescription", "1 porzione"),
            servingWeightOrVolume = json.optInt("servingWeightOrVolume", 100).coerceAtLeast(1),
            servingUnit = json.optString("servingUnit", "g"),
            nutrition = nutrition,
            healthScore = json.optInt("healthScore", 50).coerceIn(0, 100),
            nutriGrade = NutriGrade.fromString(json.optString("nutriGrade", "C")),
            healthVerdict = json.optString("healthVerdict", "Consumo moderato"),
            healthSummary = json.optString("healthSummary", ""),
            pros = json.optJSONArray("pros").toCleanStringList(),
            cons = json.optJSONArray("cons").toCleanStringList(),
            keyMicronutrients = json.optJSONArray("keyMicronutrients").toCleanStringList(),
            ingredients = json.optJSONArray("ingredients").toCleanStringList(),
            allergens = json.optJSONArray("allergens").toCleanStringList(),
            nutritionAdvice = json.optString("nutritionAdvice", ""),
            healthierAlternative = json.optString("healthierAlternative", ""),
            confidenceLevel = json.optString("confidenceLevel", "Media")
        )

        return FoodAnalysisOutcome.ValidFood(result)
    }

    private fun JSONArray?.toCleanStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val item = optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }
}
