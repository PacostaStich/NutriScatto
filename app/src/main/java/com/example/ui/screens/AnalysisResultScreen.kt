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
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.model.LoggedMealSnapshot
import com.example.model.MealPortionAdjustment
import com.example.model.NutritionValues
import com.example.ui.components.GoalImpactBanner
import com.example.ui.components.HealthScoreGauge
import com.example.ui.components.MacroDistributionBar
import com.example.ui.components.MealAdjustmentCard
import com.example.ui.components.NutriGradeStrip
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatGrams
import com.example.ui.components.gradeColor
import com.example.ui.components.verticalScrollEdgeFade
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisResultScreen(
    result: FoodAnalysisResult,
    adjustment: MealPortionAdjustment,
    targetDateKey: String,
    loggedEntryId: Long?,
    loggedSnapshot: LoggedMealSnapshot?,
    dailyGoal: DailyGoal,
    targetDayTotals: DailyTotals,
    onPresetMultiplierSelect: (Double) -> Unit,
    onWeightChange: (Int) -> Unit,
    onCaloriesChange: (Int) -> Unit,
    onResetAdjustment: () -> Unit,
    onAddToDiaryClick: () -> Unit,
    onRemoveFromDiaryClick: () -> Unit,
    onLeaveOutClick: () -> Unit,
    onBackClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onWriteMealClick: () -> Unit
) {
    BackHandler(onBack = onBackClick)

    val targetDayLabel = when {
        targetDateKey.isBlank() || DateUtils.isToday(targetDateKey) -> null
        DateUtils.isYesterday(targetDateKey) -> stringResource(R.string.day_yesterday)
        else -> DateUtils.formatShortItalianDate(targetDateKey)
    }

    val scaledNutrition = remember(result, adjustment) {
        adjustment.effectiveNutrition(result)
    }

    val isLogged = loggedEntryId != null
    val isLoggedAtCurrentValues = isLogged &&
        loggedSnapshot?.weightOrVolume == adjustment.weightOrVolume &&
        loggedSnapshot.caloriesKcal == adjustment.caloriesKcal

    val baselineTotals = remember(targetDayTotals, isLogged, loggedSnapshot) {
        if (isLogged && loggedSnapshot != null) {
            val prev = loggedSnapshot.nutrition
            DailyTotals(
                caloriesKcal = (targetDayTotals.caloriesKcal - prev.caloriesKcal).coerceAtLeast(0),
                proteinGrams = (targetDayTotals.proteinGrams - prev.proteinGrams).coerceAtLeast(0.0),
                carbsGrams = (targetDayTotals.carbsGrams - prev.carbsGrams).coerceAtLeast(0.0),
                fatGrams = (targetDayTotals.fatGrams - prev.fatGrams).coerceAtLeast(0.0)
            )
        } else {
            targetDayTotals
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
                targetDayLabel = targetDayLabel,
                isLogged = isLogged,
                isLoggedAtCurrentPortion = isLoggedAtCurrentValues,
                onAddToDiaryClick = onAddToDiaryClick,
                onRemoveFromDiaryClick = onRemoveFromDiaryClick,
                onLeaveOutClick = onLeaveOutClick,
                onTakePhotoClick = onTakePhotoClick,
                onPickGalleryClick = onPickGalleryClick,
                onWriteMealClick = onWriteMealClick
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
                            FoodHeaderCard(
                                result = result,
                                adjustment = adjustment,
                                targetDayLabel = targetDayLabel
                            )
                        }
                        item(key = "portion_bar") {
                            MealAdjustmentCard(
                                result = result,
                                adjustment = adjustment,
                                onPresetMultiplierSelect = onPresetMultiplierSelect,
                                onWeightChange = onWeightChange,
                                onCaloriesChange = onCaloriesChange,
                                onReset = onResetAdjustment
                            )
                        }
                        item(key = "goal_impact") {
                            GoalImpactBanner(
                                impact = goalImpact,
                                isLoggedAtCurrentPortion = isLoggedAtCurrentValues,
                                onRemoveFromDiaryClick = onRemoveFromDiaryClick,
                                targetDayLabel = targetDayLabel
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
                            DisclaimerFooter(isTextAnalysis = result.isTextAnalysis)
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
                            FoodHeaderCard(
                                result = result,
                                adjustment = adjustment,
                                targetDayLabel = targetDayLabel
                            )
                        }
                        item(key = "portion_bar") {
                            MealAdjustmentCard(
                                result = result,
                                adjustment = adjustment,
                                onPresetMultiplierSelect = onPresetMultiplierSelect,
                                onWeightChange = onWeightChange,
                                onCaloriesChange = onCaloriesChange,
                                onReset = onResetAdjustment
                            )
                        }
                        item(key = "goal_impact") {
                            GoalImpactBanner(
                                impact = goalImpact,
                                isLoggedAtCurrentPortion = isLoggedAtCurrentValues,
                                onRemoveFromDiaryClick = onRemoveFromDiaryClick,
                                targetDayLabel = targetDayLabel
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
                            DisclaimerFooter(isTextAnalysis = result.isTextAnalysis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodHeaderCard(
    result: FoodAnalysisResult,
    adjustment: MealPortionAdjustment,
    targetDayLabel: String?
) {
    val photo = result.photo
    if (photo != null) {
        PhotoFoodHeaderCard(
            photo = photo,
            result = result,
            adjustment = adjustment,
            targetDayLabel = targetDayLabel
        )
    } else {
        TextFoodHeaderCard(
            result = result,
            adjustment = adjustment,
            targetDayLabel = targetDayLabel
        )
    }
}

@Composable
private fun PhotoFoodHeaderCard(
    photo: android.graphics.Bitmap,
    result: FoodAnalysisResult,
    adjustment: MealPortionAdjustment,
    targetDayLabel: String?
) {
    val imageBitmap = remember(result.id) { photo.asImageBitmap() }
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
        if (!targetDayLabel.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.text_meal_sheet_target_day, targetDayLabel),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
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
            val servingLine = adjustment.formatServingLabel(result)
            val isCustomizedWithoutPreset = adjustment.isCustomized(result) &&
                adjustment.activePresetMultiplier(result) == null
            Text(
                text = if (isCustomizedWithoutPreset) {
                    stringResource(R.string.custom_serving_label, servingLine)
                } else {
                    stringResource(R.string.estimated_serving, servingLine)
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun TextFoodHeaderCard(
    result: FoodAnalysisResult,
    adjustment: MealPortionAdjustment,
    targetDayLabel: String?
) {
    val semantic = LocalNutriSemanticColors.current
    val servingLine = adjustment.formatServingLabel(result)
    val isCustomizedWithoutPreset = adjustment.isCustomized(result) &&
        adjustment.activePresetMultiplier(result) == null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        semantic.heroCanopyStart,
                        semantic.heroCanopyEnd
                    )
                )
            )
            .drawBehind {
                val orbCenter = Offset(size.width * 0.88f, size.height * 0.24f)
                drawCircle(
                    color = semantic.heroAccentPrimary.copy(alpha = 0.12f),
                    radius = size.minDimension * 0.64f,
                    center = orbCenter
                )
                drawCircle(
                    color = semantic.heroAccentWarm.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.34f,
                    center = orbCenter
                )
                drawCircle(
                    color = semantic.heroAccentPrimary.copy(alpha = 0.18f),
                    radius = size.minDimension * 0.48f,
                    center = orbCenter,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
            .padding(20.dp)
            .testTag("text_food_header_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.text_meal_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }

                    if (!targetDayLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = stringResource(R.string.text_meal_sheet_target_day, targetDayLabel),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = categoryIcon(result.category),
                            contentDescription = result.category,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = result.foodName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isCustomizedWithoutPreset) {
                        stringResource(R.string.custom_serving_label, servingLine)
                    } else {
                        stringResource(R.string.estimated_serving, servingLine)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }

            if (!result.inputDescription.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "“${result.inputDescription}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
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
                            text = stringResource(R.string.estimated_energy_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.daily_value_label,
                                nutrition.dailyCaloriePercent
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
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
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("calories_value_text")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.calories_unit),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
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
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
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
private fun DisclaimerFooter(isTextAnalysis: Boolean) {
    Text(
        text = stringResource(
            if (isTextAnalysis) R.string.disclaimer_text_description else R.string.disclaimer_text
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
    )
}

@Composable
private fun ResultBottomActionBar(
    scaledCalories: Int,
    targetDayLabel: String?,
    isLogged: Boolean,
    isLoggedAtCurrentPortion: Boolean,
    onAddToDiaryClick: () -> Unit,
    onRemoveFromDiaryClick: () -> Unit,
    onLeaveOutClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onWriteMealClick: () -> Unit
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
                        text = when {
                            isLogged -> stringResource(R.string.action_update_in_diary, scaledCalories)
                            !targetDayLabel.isNullOrBlank() -> stringResource(
                                R.string.action_add_to_diary_day,
                                targetDayLabel,
                                scaledCalories
                            )
                            else -> stringResource(R.string.action_add_to_diary, scaledCalories)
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTakePhotoClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("result_new_scan_camera"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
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
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_take_photo_short),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onPickGalleryClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("result_new_scan_gallery"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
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
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_pick_gallery_short),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onWriteMealClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("result_new_scan_text"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = stringResource(R.string.cd_write_meal_icon),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_write_meal_short),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
