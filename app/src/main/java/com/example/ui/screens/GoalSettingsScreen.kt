package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import com.example.R
import com.example.model.ActivityLevel
import com.example.model.BiologicalSex
import com.example.model.DailyGoal
import com.example.model.GoalCalculator
import com.example.model.HydrationReminderInterval
import com.example.model.MAX_WATER_GLASSES_TARGET
import com.example.model.MIN_WATER_GLASSES_TARGET
import com.example.model.WeightGoal
import com.example.ui.components.formatWaterLitersItalian
import com.example.ui.components.hydrationIntervalLabel
import com.example.ui.components.verticalScrollEdgeFade
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.rememberReducedMotion
import com.example.util.HydrationReminderManager

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalsTabContent(
    currentGoal: DailyGoal,
    topInset: Dp,
    bottomInset: Dp,
    onSaveGoal: (DailyGoal) -> Unit
) {
    var sex by remember(currentGoal) { mutableStateOf(currentGoal.sex) }
    var ageText by remember(currentGoal) { mutableStateOf(currentGoal.ageYears.toString()) }
    var weightText by remember(currentGoal) {
        mutableStateOf(
            if (currentGoal.weightKg % 1.0 == 0.0) {
                currentGoal.weightKg.toInt().toString()
            } else {
                currentGoal.weightKg.toString()
            }
        )
    }
    var heightText by remember(currentGoal) { mutableStateOf(currentGoal.heightCm.toString()) }
    var activityLevel by remember(currentGoal) { mutableStateOf(currentGoal.activityLevel) }
    var weightGoal by remember(currentGoal) { mutableStateOf(currentGoal.weightGoal) }

    val context = LocalContext.current
    val semantic = LocalNutriSemanticColors.current
    val reducedMotion = rememberReducedMotion()

    var caloriesText by remember(currentGoal) { mutableStateOf(currentGoal.caloriesTarget.toString()) }
    var proteinText by remember(currentGoal) { mutableStateOf(currentGoal.proteinTargetGrams.toString()) }
    var carbsText by remember(currentGoal) { mutableStateOf(currentGoal.carbsTargetGrams.toString()) }
    var fatText by remember(currentGoal) { mutableStateOf(currentGoal.fatTargetGrams.toString()) }

    var waterGlassesTarget by remember(currentGoal) {
        mutableIntStateOf(
            currentGoal.waterGlassesTarget.coerceIn(
                MIN_WATER_GLASSES_TARGET,
                MAX_WATER_GLASSES_TARGET
            )
        )
    }
    var hydrationReminderEnabled by remember(currentGoal) {
        mutableStateOf(
            currentGoal.hydrationReminderEnabled &&
                HydrationReminderManager.hasNotificationPermission(context)
        )
    }
    var hydrationReminderIntervalMinutes by remember(currentGoal) {
        mutableIntStateOf(currentGoal.hydrationReminderIntervalMinutes)
    }
    var notificationPermissionDenied by remember { mutableStateOf(false) }

    var guidedError by remember { mutableStateOf(false) }
    var manualError by remember { mutableStateOf(false) }
    var showSavedConfirmation by remember { mutableStateOf(false) }
    var pendingMinorGoalSave by remember { mutableStateOf<DailyGoal?>(null) }

    val parsedAge = ageText.trim().toIntOrNull()
    val showMinorWeightLossWarning = GoalCalculator.requiresMinorWeightLossWarning(
        ageYears = parsedAge,
        weightGoal = weightGoal
    )

    LaunchedEffect(showSavedConfirmation) {
        if (showSavedConfirmation) {
            delay(2500L)
            showSavedConfirmation = false
        }
    }

    val listState = rememberLazyListState()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScrollEdgeFade(
                    listState = listState,
                    topFadeHeight = 36.dp,
                    bottomFadeHeight = 20.dp,
                    topInsetPadding = topInset,
                    bottomInsetPadding = 0.dp
                ),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = topInset + 16.dp,
                bottom = bottomInset + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "goals_tab_header") {
                Text(
                    text = stringResource(R.string.goals_tab_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
                item(key = "guided_calculator") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.goal_guided_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.goal_guided_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.goal_sex_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FilterChip(
                                        selected = sex == BiologicalSex.FEMALE,
                                        onClick = { sex = BiologicalSex.FEMALE },
                                        label = { Text(stringResource(R.string.goal_sex_female)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.testTag("sex_female_chip")
                                    )
                                    FilterChip(
                                        selected = sex == BiologicalSex.MALE,
                                        onClick = { sex = BiologicalSex.MALE },
                                        label = { Text(stringResource(R.string.goal_sex_male)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.testTag("sex_male_chip")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NumericGoalField(
                                    value = ageText,
                                    onValueChange = {
                                        ageText = it.filter(Char::isDigit).take(3)
                                        guidedError = false
                                    },
                                    label = stringResource(R.string.goal_age_label),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("age_input")
                                )
                                NumericGoalField(
                                    value = weightText,
                                    onValueChange = {
                                        weightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5)
                                        guidedError = false
                                    },
                                    label = stringResource(R.string.goal_weight_label),
                                    decimal = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("weight_input")
                                )
                                NumericGoalField(
                                    value = heightText,
                                    onValueChange = {
                                        heightText = it.filter(Char::isDigit).take(3)
                                        guidedError = false
                                    },
                                    label = stringResource(R.string.goal_height_label),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("height_input")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.goal_activity_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ActivityLevel.entries.forEach { level ->
                                        val label = when (level) {
                                            ActivityLevel.SEDENTARY -> stringResource(R.string.goal_activity_sedentary)
                                            ActivityLevel.LIGHT -> stringResource(R.string.goal_activity_light)
                                            ActivityLevel.MODERATE -> stringResource(R.string.goal_activity_moderate)
                                            ActivityLevel.ACTIVE -> stringResource(R.string.goal_activity_active)
                                        }
                                        FilterChip(
                                            selected = activityLevel == level,
                                            onClick = { activityLevel = level },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier.testTag("activity_${level.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.goal_target_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    WeightGoal.entries.forEach { target ->
                                        val label = when (target) {
                                            WeightGoal.LOSE -> stringResource(R.string.goal_target_lose)
                                            WeightGoal.MAINTAIN -> stringResource(R.string.goal_target_maintain)
                                            WeightGoal.GAIN -> stringResource(R.string.goal_target_gain)
                                        }
                                        FilterChip(
                                            selected = weightGoal == target,
                                            onClick = { weightGoal = target },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ),
                                            modifier = Modifier.testTag("weight_goal_${target.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showMinorWeightLossWarning) {
                                MinorWeightLossWarningBanner()
                            }

                            if (guidedError) {
                                Text(
                                    text = stringResource(R.string.goal_guided_validation_error),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            FilledTonalButton(
                                onClick = {
                                    val age = ageText.toIntOrNull()
                                    val weight = weightText.replace(',', '.').toDoubleOrNull()
                                    val height = heightText.toIntOrNull()
                                    if (age == null || age !in 14..100 ||
                                        weight == null || weight !in 30.0..250.0 ||
                                        height == null || height !in 120..230
                                    ) {
                                        guidedError = true
                                        return@FilledTonalButton
                                    }
                                    guidedError = false
                                    manualError = false
                                    val calculated = GoalCalculator.calculate(
                                        sex = sex,
                                        ageYears = age,
                                        weightKg = weight,
                                        heightCm = height,
                                        activityLevel = activityLevel,
                                        weightGoal = weightGoal
                                    )
                                    caloriesText = calculated.caloriesTarget.toString()
                                    proteinText = calculated.proteinTargetGrams.toString()
                                    carbsText = calculated.carbsTargetGrams.toString()
                                    fatText = calculated.fatTargetGrams.toString()
                                    waterGlassesTarget = calculated.waterGlassesTarget
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("calculate_goals_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_calculate_recommended),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                item(key = "manual_override") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.goal_manual_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.goal_manual_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NumericGoalField(
                                    value = caloriesText,
                                    onValueChange = {
                                        caloriesText = it.filter(Char::isDigit).take(4)
                                        manualError = false
                                    },
                                    label = stringResource(R.string.goal_calories_input),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_calories_input")
                                )
                                NumericGoalField(
                                    value = proteinText,
                                    onValueChange = {
                                        proteinText = it.filter(Char::isDigit).take(3)
                                        manualError = false
                                    },
                                    label = stringResource(R.string.goal_protein_input),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_protein_input")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NumericGoalField(
                                    value = carbsText,
                                    onValueChange = {
                                        carbsText = it.filter(Char::isDigit).take(3)
                                        manualError = false
                                    },
                                    label = stringResource(R.string.goal_carbs_input),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_carbs_input")
                                )
                                NumericGoalField(
                                    value = fatText,
                                    onValueChange = {
                                        fatText = it.filter(Char::isDigit).take(3)
                                        manualError = false
                                    },
                                    label = stringResource(R.string.goal_fat_input),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_fat_input")
                                )
                            }

                            if (manualError) {
                                Text(
                                    text = stringResource(R.string.goal_validation_error),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                item(key = "hydration_settings") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hydration_settings_card"),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = semantic.waterSurface
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.WaterDrop,
                                            contentDescription = null,
                                            tint = semantic.water,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hydration_settings_title),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.hydration_settings_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.hydration_target_label),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = stringResource(R.string.hydration_glass_unit_note),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = {
                                                if (waterGlassesTarget > MIN_WATER_GLASSES_TARGET) {
                                                    waterGlassesTarget -= 1
                                                }
                                            },
                                            enabled = waterGlassesTarget > MIN_WATER_GLASSES_TARGET,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("water_target_decrease_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Remove,
                                                    contentDescription = stringResource(R.string.cd_decrease_water_target),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = if (waterGlassesTarget == 1) {
                                                    stringResource(R.string.hydration_target_single)
                                                } else {
                                                    stringResource(
                                                        R.string.hydration_target_value,
                                                        waterGlassesTarget
                                                    )
                                                },
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = semantic.water,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                modifier = Modifier.testTag("water_target_value_text")
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.hydration_target_liters_daily,
                                                    formatWaterLitersItalian(waterGlassesTarget)
                                                ),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = MonoFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }

                                        Surface(
                                            onClick = {
                                                if (waterGlassesTarget < MAX_WATER_GLASSES_TARGET) {
                                                    waterGlassesTarget += 1
                                                }
                                            },
                                            enabled = waterGlassesTarget < MAX_WATER_GLASSES_TARGET,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("water_target_increase_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            color = semantic.waterSurface,
                                            contentColor = semantic.onWaterSurface
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = stringResource(R.string.cd_increase_water_target),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = if (hydrationReminderEnabled) {
                                            semantic.water
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(R.string.hydration_reminder_toggle_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.hydration_reminder_toggle_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Switch(
                                    checked = hydrationReminderEnabled,
                                    onCheckedChange = { shouldEnable ->
                                        if (!shouldEnable) {
                                            hydrationReminderEnabled = false
                                            notificationPermissionDenied = false
                                        } else if (HydrationReminderManager.hasNotificationPermission(context)) {
                                            hydrationReminderEnabled = true
                                            notificationPermissionDenied = false
                                        } else {
                                            hydrationReminderEnabled = false
                                            notificationPermissionDenied = true
                                        }
                                    },
                                    modifier = Modifier.testTag("hydration_reminder_switch")
                                )
                            }

                            if (notificationPermissionDenied) {
                                Text(
                                    text = stringResource(R.string.hydration_permission_denied),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            AnimatedVisibility(visible = hydrationReminderEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = stringResource(R.string.hydration_reminder_interval_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        HydrationReminderInterval.entries.forEach { option ->
                                            FilterChip(
                                                selected = hydrationReminderIntervalMinutes == option.minutes,
                                                onClick = { hydrationReminderIntervalMinutes = option.minutes },
                                                label = { Text(hydrationIntervalLabel(option.minutes)) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = semantic.waterSurface,
                                                    selectedLabelColor = semantic.onWaterSurface
                                                ),
                                                modifier = Modifier.testTag("hydration_interval_${option.minutes}")
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.hydration_reminder_quiet_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "save_goals_button_item") {
                    Button(
                        onClick = {
                            val kcal = caloriesText.toIntOrNull()
                            val p = proteinText.toIntOrNull()
                            val c = carbsText.toIntOrNull()
                            val f = fatText.toIntOrNull()
                            if (kcal == null || kcal !in 800..8000 ||
                                p == null || p !in 10..600 ||
                                c == null || c !in 10..1000 ||
                                f == null || f !in 10..400
                            ) {
                                manualError = true
                                return@Button
                            }
                            manualError = false
                            val safeAge = ageText.toIntOrNull()?.coerceIn(14, 100) ?: currentGoal.ageYears
                            val safeWeight = weightText.replace(',', '.').toDoubleOrNull()
                                ?.coerceIn(30.0, 250.0) ?: currentGoal.weightKg
                            val safeHeight = heightText.toIntOrNull()?.coerceIn(120, 230) ?: currentGoal.heightCm

                            val candidateGoal = DailyGoal(
                                caloriesTarget = kcal,
                                proteinTargetGrams = p,
                                carbsTargetGrams = c,
                                fatTargetGrams = f,
                                waterGlassesTarget = waterGlassesTarget.coerceIn(
                                    MIN_WATER_GLASSES_TARGET,
                                    MAX_WATER_GLASSES_TARGET
                                ),
                                hydrationReminderEnabled = hydrationReminderEnabled,
                                hydrationReminderIntervalMinutes = hydrationReminderIntervalMinutes,
                                isCustomized = true,
                                sex = sex,
                                ageYears = safeAge,
                                weightKg = safeWeight,
                                heightCm = safeHeight,
                                activityLevel = activityLevel,
                                weightGoal = weightGoal
                            )
                            val ageForSafetyCheck = ageText.trim().toIntOrNull() ?: currentGoal.ageYears
                            if (GoalCalculator.requiresMinorWeightLossWarning(ageForSafetyCheck, weightGoal)) {
                                pendingMinorGoalSave = candidateGoal
                            } else {
                                onSaveGoal(candidateGoal)
                                showSavedConfirmation = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("save_goals_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_save_goals),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                item(key = "info_divider") {
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        Text(
                            text = stringResource(R.string.goals_info_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item(key = "how_it_works") {
                    HowItWorksSection()
                }

                item(key = "credits") {
                    CreditsSection()
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

        AnimatedVisibility(
            visible = showSavedConfirmation,
            enter = if (reducedMotion) EnterTransition.None else fadeIn() + slideInVertically { it / 2 },
            exit = if (reducedMotion) ExitTransition.None else fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = bottomInset + 8.dp)
                .widthIn(max = 560.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goals_saved_banner"),
                shape = RoundedCornerShape(16.dp),
                color = semantic.positiveSurface,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = semantic.gradeA,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.goals_saved_confirmation),
                        style = MaterialTheme.typography.labelLarge,
                        color = semantic.onPositiveSurface
                    )
                }
            }
        }
    }

    pendingMinorGoalSave?.let { goalToConfirm ->
        MinorWeightLossWarningDialog(
            onSwitchToMaintain = {
                weightGoal = WeightGoal.MAINTAIN
                val age = ageText.toIntOrNull()
                val weight = weightText.replace(',', '.').toDoubleOrNull()
                val height = heightText.toIntOrNull()
                if (age != null && age in 14..100 &&
                    weight != null && weight in 30.0..250.0 &&
                    height != null && height in 120..230
                ) {
                    val calculated = GoalCalculator.calculate(
                        sex = sex,
                        ageYears = age,
                        weightKg = weight,
                        heightCm = height,
                        activityLevel = activityLevel,
                        weightGoal = WeightGoal.MAINTAIN
                    )
                    caloriesText = calculated.caloriesTarget.toString()
                    proteinText = calculated.proteinTargetGrams.toString()
                    carbsText = calculated.carbsTargetGrams.toString()
                    fatText = calculated.fatTargetGrams.toString()
                    waterGlassesTarget = calculated.waterGlassesTarget
                }
                pendingMinorGoalSave = null
            },
            onConfirmSave = {
                onSaveGoal(goalToConfirm)
                showSavedConfirmation = true
                pendingMinorGoalSave = null
            },
            onDismiss = {
                pendingMinorGoalSave = null
            }
        )
    }
}

@Composable
private fun MinorWeightLossWarningBanner() {
    val semantic = LocalNutriSemanticColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("minor_weight_loss_warning_banner"),
        shape = RoundedCornerShape(16.dp),
        color = semantic.cautionSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = semantic.gradeD,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.goal_minor_weight_loss_warning_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = semantic.onCautionSurface
                )
                Text(
                    text = stringResource(R.string.goal_minor_weight_loss_warning_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.onCautionSurface
                )
            }
        }
    }
}

@Composable
private fun MinorWeightLossWarningDialog(
    onSwitchToMaintain: () -> Unit,
    onConfirmSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalNutriSemanticColors.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("minor_weight_loss_warning_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.cautionSurface
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = semantic.gradeD,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.goal_minor_weight_loss_dialog_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.goal_minor_weight_loss_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onSwitchToMaintain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("minor_warning_switch_maintain_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.goal_minor_weight_loss_action_maintain),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onConfirmSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("minor_warning_confirm_save_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.goal_minor_weight_loss_action_continue),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("minor_warning_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HowItWorksSection() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) snap() else spring(),
        label = "how_it_works_chevron"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("how_it_works_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.how_it_works_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) {
                        stringResource(R.string.cd_collapse_how_it_works)
                    } else {
                        stringResource(R.string.cd_expand_how_it_works)
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    StepGuideRow(
                        icon = Icons.Rounded.RestaurantMenu,
                        title = stringResource(R.string.step_one_title),
                        description = stringResource(R.string.step_one_desc),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    StepGuideRow(
                        icon = Icons.Rounded.LocalFireDepartment,
                        title = stringResource(R.string.step_two_title),
                        description = stringResource(R.string.step_two_desc),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    StepGuideRow(
                        icon = Icons.Rounded.HealthAndSafety,
                        title = stringResource(R.string.step_three_title),
                        description = stringResource(R.string.step_three_desc),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun StepGuideRow(
    icon: ImageVector,
    title: String,
    description: String,
    containerColor: Color,
    contentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = containerColor
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CreditsSection() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) snap() else spring(),
        label = "credits_chevron"
    )
    val uriHandler = LocalUriHandler.current
    val githubUrl = stringResource(R.string.credits_github_url)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("credits_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.credits_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) {
                        stringResource(R.string.cd_collapse_credits)
                    } else {
                        stringResource(R.string.cd_expand_credits)
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.credits_owner_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.credits_license_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            runCatching { uriHandler.openUri(githubUrl) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("credits_github_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.credits_github_cta),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NumericGoalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    decimal: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
        },
        textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number
        )
    )
}
