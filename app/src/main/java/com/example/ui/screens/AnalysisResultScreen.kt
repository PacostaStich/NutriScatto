package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DailyGoal
import com.example.model.DailyTotals
import com.example.model.FoodAnalysisResult
import com.example.model.GoalImpactEvaluator
import com.example.model.NutritionValues
import com.example.ui.components.GoalImpactBanner
import com.example.ui.components.HealthScoreGauge
import com.example.ui.components.MacroDistributionBar
import com.example.ui.components.NutriGradeStrip
import com.example.ui.components.formatGrams
import com.example.ui.components.gradeColor
import com.example.ui.components.verticalScrollEdgeFade
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

private val PORTION_MULTIPLIERS = listOf(0.5, 1.0, 1.5, 2.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisResultScreen(
    result: FoodAnalysisResult,
    portionMultiplier: Double,
    loggedEntryId: Long?,
    loggedMultiplier: Double?,
    dailyGoal: DailyGoal,
    todayTotals: DailyTotals,
    onPortionMultiplierChange: (Double) -> Unit,
    onAddToDiaryClick: () -> Unit,
    onRemoveFromDiaryClick: () -> Unit,
    onLeaveOutClick: () -> Unit,
    onBackClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit
) {
    BackHandler(onBack = onBackClick)

    val scaledNutrition = remember(result, portionMultiplier) {
        result.nutrition.scaled(portionMultiplier)
    }
    val scaledWeight = remember(result, portionMultiplier) {
        (result.servingWeightOrVolume * portionMultiplier).roundToInt().coerceAtLeast(1)
    }

    val isLogged = loggedEntryId != null
    val isLoggedAtCurrentPortion = isLogged && loggedMultiplier == portionMultiplier

    val baselineTotals = remember(todayTotals, isLogged, loggedMultiplier, result) {
        if (isLogged && loggedMultiplier != null) {
            val prev = result.nutrition.scaled(loggedMultiplier)
            DailyTotals(
                caloriesKcal = (todayTotals.caloriesKcal - prev.caloriesKcal).coerceAtLeast(0),
                proteinGrams = (todayTotals.proteinGrams - prev.proteinGrams).coerceAtLeast(0.0),
                carbsGrams = (todayTotals.carbsGrams - prev.carbsGrams).coerceAtLeast(0.0),
                fatGrams = (todayTotals.fatGrams - prev.fatGrams).coerceAtLeast(0.0)
            )
        } else {
            todayTotals
        }
    }

    val goalImpact = remember(baselineTotals, scaledNutrition, dailyGoal) {
        GoalImpactEvaluator.evaluate(
            todayTotals = baselineTotals,
            addedNutrition = scaledNutrition,
            goal = dailyGoal
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = result.category,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("result_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_icon)
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(end = 14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.confidence_label, result.confidenceLevel),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            ResultBottomActionBar(
                scaledCalories = scaledNutrition.caloriesKcal,
                isLogged = isLogged,
                isLoggedAtCurrentPortion = isLoggedAtCurrentPortion,
                onAddToDiaryClick = onAddToDiaryClick,
                onRemoveFromDiaryClick = onRemoveFromDiaryClick,
                onLeaveOutClick = onLeaveOutClick,
                onTakePhotoClick = onTakePhotoClick,
                onPickGalleryClick = onPickGalleryClick
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWide = maxWidth >= 700.dp

            if (isWide) {
                val leftListState = rememberLazyListState()
                val rightListState = rememberLazyListState()
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    LazyColumn(
                        state = leftListState,
                        modifier = Modifier
                            .weight(1f)
                            .verticalScrollEdgeFade(
                                listState = leftListState,
                                topFadeHeight = 28.dp,
                                bottomFadeHeight = 32.dp
                            ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "photo_header") {
                            PhotoFoodHeaderCard(
                                result = result,
                                scaledWeight = scaledWeight,
                                portionMultiplier = portionMultiplier
                            )
                        }
                        item(key = "portion_bar") {
                            PortionMultiplierCard(
                                portionMultiplier = portionMultiplier,
                                onSelect = onPortionMultiplierChange
                            )
                        }
                        item(key = "goal_impact") {
                            GoalImpactBanner(
                                impact = goalImpact,
                                isLoggedAtCurrentPortion = isLoggedAtCurrentPortion,
                                onRemoveFromDiaryClick = onRemoveFromDiaryClick
                            )
                        }
                        item(key = "calorie_card") {
                            CaloriesSummaryCard(nutrition = scaledNutrition)
                        }
                        item(key = "health_card") {
                            HealthEvaluationCard(result = result)
                        }
                    }

                    LazyColumn(
                        state = rightListState,
                        modifier = Modifier
                            .weight(1.1f)
                            .verticalScrollEdgeFade(
                                listState = rightListState,
                                topFadeHeight = 28.dp,
                                bottomFadeHeight = 32.dp
                            ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "macros_card") {
                            MacrosCard(nutrition = scaledNutrition)
                        }
                        item(key = "details_card") {
                            DetailedNutritionCard(
                                nutrition = scaledNutrition,
                                micronutrients = result.keyMicronutrients
                            )
                        }
                        item(key = "pros_cons") {
                            ProsAndConsSection(pros = result.pros, cons = result.cons)
                        }
                        item(key = "advice") {
                            AdviceAndAlternativeSection(
                                advice = result.nutritionAdvice,
                                alternative = result.healthierAlternative
                            )
                        }
                        item(key = "ingredients_allergens") {
                            IngredientsAndAllergensCard(
                                ingredients = result.ingredients,
                                allergens = result.allergens
                            )
                        }
                        item(key = "disclaimer") {
                            DisclaimerFooter()
                        }
                    }
                }
            } else {
                val compactListState = rememberLazyListState()
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = compactListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                            .verticalScrollEdgeFade(
                                listState = compactListState,
                                topFadeHeight = 28.dp,
                                bottomFadeHeight = 32.dp
                            ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "photo_header") {
                            PhotoFoodHeaderCard(
                                result = result,
                                scaledWeight = scaledWeight,
                                portionMultiplier = portionMultiplier
                            )
                        }
                        item(key = "portion_bar") {
                            PortionMultiplierCard(
                                portionMultiplier = portionMultiplier,
                                onSelect = onPortionMultiplierChange
                            )
                        }
                        item(key = "goal_impact") {
                            GoalImpactBanner(
                                impact = goalImpact,
                                isLoggedAtCurrentPortion = isLoggedAtCurrentPortion,
                                onRemoveFromDiaryClick = onRemoveFromDiaryClick
                            )
                        }
                        item(key = "calorie_card") {
                            CaloriesSummaryCard(nutrition = scaledNutrition)
                        }
                        item(key = "health_card") {
                            HealthEvaluationCard(result = result)
                        }
                        item(key = "macros_card") {
                            MacrosCard(nutrition = scaledNutrition)
                        }
                        item(key = "details_card") {
                            DetailedNutritionCard(
                                nutrition = scaledNutrition,
                                micronutrients = result.keyMicronutrients
                            )
                        }
                        item(key = "pros_cons") {
                            ProsAndConsSection(pros = result.pros, cons = result.cons)
                        }
                        item(key = "advice") {
                            AdviceAndAlternativeSection(
                                advice = result.nutritionAdvice,
                                alternative = result.healthierAlternative
                            )
                        }
                        item(key = "ingredients_allergens") {
                            IngredientsAndAllergensCard(
                                ingredients = result.ingredients,
                                allergens = result.allergens
                            )
                        }
                        item(key = "disclaimer") {
                            DisclaimerFooter()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoFoodHeaderCard(
    result: FoodAnalysisResult,
    scaledWeight: Int,
    portionMultiplier: Double
) {
    val imageBitmap = remember(result.id) { result.photo.asImageBitmap() }
    val semantic = LocalNutriSemanticColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(28.dp))
    ) {
        Image(
            bitmap = imageBitmap,
            contentDescription = stringResource(R.string.cd_captured_food),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            semantic.heroScrimStart
                        ),
                        startY = 120f
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = result.foodName,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val servingLine = if (portionMultiplier == 1.0) {
                result.servingDescription
            } else {
                "~$scaledWeight ${result.servingUnit} (${formatMultiplier(portionMultiplier)})"
            }
            Text(
                text = stringResource(R.string.estimated_serving, servingLine),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun PortionMultiplierCard(
    portionMultiplier: Double,
    onSelect: (Double) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.portion_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PORTION_MULTIPLIERS.forEach { mult ->
                    val selected = mult == portionMultiplier
                    FilterChip(
                        selected = selected,
                        onClick = { onSelect(mult) },
                        label = {
                            Text(
                                text = formatMultiplier(mult),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = MonoFontFamily
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("portion_chip_${mult.toString().replace('.', '_')}")
                    )
                }
            }
        }
    }
}

@Composable
private fun CaloriesSummaryCard(nutrition: NutritionValues) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Energia stimata",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(
                                R.string.daily_value_label,
                                nutrition.dailyCaloriePercent
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = nutrition.caloriesKcal.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 38.sp
                        ),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.testTag("calories_value_text")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.calories_unit),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (nutrition.dailyCaloriePercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun HealthEvaluationCard(result: FoodAnalysisResult) {
    val accent = gradeColor(result.nutriGrade)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HealthScoreGauge(
                    score = result.healthScore,
                    grade = result.nutriGrade
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.health_score_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = result.healthVerdict,
                        style = MaterialTheme.typography.headlineSmall,
                        color = accent,
                        modifier = Modifier.testTag("health_verdict_text")
                    )
                    if (result.healthSummary.isNotBlank()) {
                        Text(
                            text = result.healthSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.nutri_grade_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NutriGradeStrip(activeGrade = result.nutriGrade)
            }
        }
    }
}

@Composable
private fun MacrosCard(nutrition: NutritionValues) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.macros_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            MacroDistributionBar(
                proteinGrams = nutrition.proteinGrams,
                carbsGrams = nutrition.carbsGrams,
                fatGrams = nutrition.fatGrams
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailedNutritionCard(
    nutrition: NutritionValues,
    micronutrients: List<String>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.nutrition_details_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            NutrientFactRow(
                label = stringResource(R.string.nutrient_sugars),
                value = formatGrams(nutrition.sugarsGrams)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            NutrientFactRow(
                label = stringResource(R.string.nutrient_saturated_fat),
                value = formatGrams(nutrition.saturatedFatGrams)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            NutrientFactRow(
                label = stringResource(R.string.nutrient_fiber),
                value = formatGrams(nutrition.fiberGrams)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            NutrientFactRow(
                label = stringResource(R.string.nutrient_sodium),
                value = "${nutrition.sodiumMg} mg"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            NutrientFactRow(
                label = stringResource(R.string.nutrient_cholesterol),
                value = "${nutrition.cholesterolMg} mg"
            )

            if (micronutrients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.micronutrients_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    micronutrients.forEach { micro ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = micro,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutrientFactRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ProsAndConsSection(
    pros: List<String>,
    cons: List<String>
) {
    val semantic = LocalNutriSemanticColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (pros.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = semantic.positiveSurface
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = semantic.gradeA,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.pros_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = semantic.onPositiveSurface
                        )
                    }
                    pros.forEach { point ->
                        Text(
                            text = "• $point",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.onPositiveSurface
                        )
                    }
                }
            }
        }

        if (cons.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = semantic.cautionSurface
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = semantic.gradeD,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.cons_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = semantic.onCautionSurface
                        )
                    }
                    cons.forEach { point ->
                        Text(
                            text = "• $point",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.onCautionSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdviceAndAlternativeSection(
    advice: String,
    alternative: String
) {
    if (advice.isBlank() && alternative.isBlank()) return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (advice.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.advice_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = advice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (advice.isNotBlank() && alternative.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }

            if (alternative.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.alternative_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = alternative,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IngredientsAndAllergensCard(
    ingredients: List<String>,
    allergens: List<String>
) {
    if (ingredients.isEmpty() && allergens.isEmpty()) return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (ingredients.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.ingredients_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ingredients.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (allergens.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.allergens_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allergens.forEach { allergen ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = allergen,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DisclaimerFooter() {
    Text(
        text = stringResource(R.string.disclaimer_text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
    )
}

@Composable
private fun ResultBottomActionBar(
    scaledCalories: Int,
    isLogged: Boolean,
    isLoggedAtCurrentPortion: Boolean,
    onAddToDiaryClick: () -> Unit,
    onRemoveFromDiaryClick: () -> Unit,
    onLeaveOutClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp
    ) {
        if (!isLoggedAtCurrentPortion) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = if (isLogged) onRemoveFromDiaryClick else onLeaveOutClick,
                    modifier = Modifier
                        .weight(0.85f)
                        .heightIn(min = 52.dp)
                        .testTag("leave_out_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isLogged) {
                            stringResource(R.string.action_remove_from_diary)
                        } else {
                            stringResource(R.string.action_leave_out)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onAddToDiaryClick,
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 52.dp)
                        .testTag("add_to_diary_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isLogged) {
                            stringResource(R.string.action_update_in_diary, scaledCalories)
                        } else {
                            stringResource(R.string.action_add_to_diary, scaledCalories)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onTakePhotoClick,
                    modifier = Modifier
                        .weight(1.1f)
                        .heightIn(min = 50.dp)
                        .testTag("result_new_scan_camera"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = stringResource(R.string.cd_camera_icon),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_take_photo),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                FilledTonalButton(
                    onClick = onPickGalleryClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("result_new_scan_gallery"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_gallery_icon),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_pick_gallery),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

private fun formatMultiplier(value: Double): String {
    return if (value % 1.0 == 0.0) "${value.toInt()}x" else "${value}x"
}
