package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivityLevel
import com.example.model.BiologicalSex
import com.example.model.DailyGoal
import com.example.model.GoalCalculator
import com.example.model.WeightGoal
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalSettingsScreen(
    currentGoal: DailyGoal,
    onSaveGoal: (DailyGoal) -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler(onBack = onBackClick)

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

    var caloriesText by remember(currentGoal) { mutableStateOf(currentGoal.caloriesTarget.toString()) }
    var proteinText by remember(currentGoal) { mutableStateOf(currentGoal.proteinTargetGrams.toString()) }
    var carbsText by remember(currentGoal) { mutableStateOf(currentGoal.carbsTargetGrams.toString()) }
    var fatText by remember(currentGoal) { mutableStateOf(currentGoal.fatTargetGrams.toString()) }

    var guidedError by remember { mutableStateOf(false) }
    var manualError by remember { mutableStateOf(false) }

    val parsedProtein = proteinText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val parsedCarbs = carbsText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val parsedFat = fatText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val macroTotalKcal = (parsedProtein * 4 + parsedCarbs * 4 + parsedFat * 9).coerceAtLeast(0)
    val pPercent = if (macroTotalKcal > 0) ((parsedProtein * 400.0) / macroTotalKcal).roundToInt() else 0
    val cPercent = if (macroTotalKcal > 0) ((parsedCarbs * 400.0) / macroTotalKcal).roundToInt() else 0
    val fPercent = if (macroTotalKcal > 0) (100 - pPercent - cPercent).coerceAtLeast(0) else 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.goal_settings_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("goal_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_icon)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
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

                            onSaveGoal(
                                DailyGoal(
                                    caloriesTarget = kcal,
                                    proteinTargetGrams = p,
                                    carbsTargetGrams = c,
                                    fatTargetGrams = f,
                                    isCustomized = true,
                                    sex = sex,
                                    ageYears = safeAge,
                                    weightKg = safeWeight,
                                    heightCm = safeHeight,
                                    activityLevel = activityLevel,
                                    weightGoal = weightGoal
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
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
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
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

                            NumericGoalField(
                                value = caloriesText,
                                onValueChange = {
                                    caloriesText = it.filter(Char::isDigit).take(4)
                                    manualError = false
                                },
                                label = stringResource(R.string.goal_calories_input),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_calories_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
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

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.goal_macro_kcal_hint,
                                        macroTotalKcal,
                                        pPercent,
                                        cPercent,
                                        fPercent
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = MonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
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

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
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
