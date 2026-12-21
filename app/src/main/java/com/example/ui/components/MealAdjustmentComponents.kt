package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DEFAULT_PORTION_MULTIPLIERS
import com.example.model.DiaryEntryEditDraft
import com.example.model.FoodAnalysisResult
import com.example.model.FoodLogEntry
import com.example.model.MAX_MEAL_CALORIES
import com.example.model.MAX_MEAL_WEIGHT
import com.example.model.MEAL_CALORIES_STEP
import com.example.model.MEAL_WEIGHT_STEP
import com.example.model.MIN_MEAL_CALORIES
import com.example.model.MIN_MEAL_WEIGHT
import com.example.model.MealPortionAdjustment
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.example.util.ImageUtils

@Composable
fun MealAdjustmentCard(
    result: FoodAnalysisResult,
    adjustment: MealPortionAdjustment,
    onPresetMultiplierSelect: (Double) -> Unit,
    onWeightChange: (Int) -> Unit,
    onCaloriesChange: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unit = result.servingUnit.ifBlank { "g" }
    val activePreset = remember(result, adjustment) {
        adjustment.activePresetMultiplier(result, DEFAULT_PORTION_MULTIPLIERS)
    }
    val isCustomized = remember(result, adjustment) {
        adjustment.isCustomized(result)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.portion_and_values_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isCustomized) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("reset_meal_adjustment_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_reset_estimate),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DEFAULT_PORTION_MULTIPLIERS.forEach { mult ->
                    val selected = mult == activePreset
                    FilterChip(
                        selected = selected,
                        onClick = { onPresetMultiplierSelect(mult) },
                        label = {
                            Text(
                                text = MealPortionAdjustment.formatPortionMultiplierLabel(mult),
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            NumericStepperInputRow(
                label = stringResource(R.string.meal_weight_label, unit),
                value = adjustment.weightOrVolume,
                unitSuffix = unit,
                step = MEAL_WEIGHT_STEP,
                minValue = MIN_MEAL_WEIGHT,
                maxValue = MAX_MEAL_WEIGHT,
                decreaseContentDescription = stringResource(R.string.cd_decrease_weight),
                increaseContentDescription = stringResource(R.string.cd_increase_weight),
                inputTestTag = "meal_weight_input",
                decreaseTestTag = "meal_weight_decrease",
                increaseTestTag = "meal_weight_increase",
                onValueChange = onWeightChange
            )

            NumericStepperInputRow(
                label = stringResource(R.string.meal_calories_label),
                value = adjustment.caloriesKcal,
                unitSuffix = stringResource(R.string.calories_unit),
                step = MEAL_CALORIES_STEP,
                minValue = MIN_MEAL_CALORIES,
                maxValue = MAX_MEAL_CALORIES,
                decreaseContentDescription = stringResource(R.string.cd_decrease_calories),
                increaseContentDescription = stringResource(R.string.cd_increase_calories),
                inputTestTag = "meal_calories_input",
                decreaseTestTag = "meal_calories_decrease",
                increaseTestTag = "meal_calories_increase",
                onValueChange = onCaloriesChange
            )

            Text(
                text = stringResource(R.string.meal_edit_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun NumericStepperInputRow(
    label: String,
    value: Int?,
    unitSuffix: String,
    step: Int,
    minValue: Int,
    maxValue: Int,
    decreaseContentDescription: String,
    increaseContentDescription: String,
    inputTestTag: String,
    decreaseTestTag: String,
    increaseTestTag: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    defaultOnFirstStep: Int = 100,
    placeholder: String = "—"
) {
    val focusManager = LocalFocusManager.current
    var text by remember { mutableStateOf(value?.toString().orEmpty()) }
    var lastEmittedValue by remember { mutableStateOf(value) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        if (value != lastEmittedValue) {
            text = value?.toString().orEmpty()
            lastEmittedValue = value
        }
    }

    val canDecrease = value == null || value > minValue
    val canIncrease = value == null || value < maxValue

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = {
                    val base = value ?: defaultOnFirstStep
                    val next = (base - step).coerceIn(minValue, maxValue)
                    text = next.toString()
                    lastEmittedValue = next
                    onValueChange(next)
                    if (isFocused) focusManager.clearFocus()
                },
                enabled = canDecrease,
                shape = RoundedCornerShape(14.dp),
                color = if (canDecrease) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag(decreaseTestTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = decreaseContentDescription,
                        tint = if (canDecrease) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(5)
                    text = filtered
                    val parsed = filtered.toIntOrNull()
                    if (parsed != null && parsed >= minValue) {
                        val clamped = parsed.coerceIn(minValue, maxValue)
                        lastEmittedValue = clamped
                        onValueChange(clamped)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag(inputTestTag)
                    .onFocusChanged { state ->
                        if (isFocused && !state.isFocused) {
                            val parsed = text.toIntOrNull()
                            val resolved = when {
                                parsed != null -> parsed.coerceIn(minValue, maxValue)
                                else -> value
                            }
                            if (resolved != null && resolved != value) {
                                lastEmittedValue = resolved
                                onValueChange(resolved)
                            }
                            text = resolved?.toString().orEmpty()
                        }
                        isFocused = state.isFocused
                    },
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                suffix = {
                    Text(
                        text = unitSuffix,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )

            Surface(
                onClick = {
                    val base = value ?: defaultOnFirstStep
                    val next = (base + step).coerceIn(minValue, maxValue)
                    text = next.toString()
                    lastEmittedValue = next
                    onValueChange(next)
                    if (isFocused) focusManager.clearFocus()
                },
                enabled = canIncrease,
                shape = RoundedCornerShape(14.dp),
                color = if (canIncrease) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag(increaseTestTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = increaseContentDescription,
                        tint = if (canIncrease) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDiaryMealSheet(
    entry: FoodLogEntry,
    onSave: (DiaryEntryEditDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        EditDiaryMealSheetContent(
            entry = entry,
            onSave = onSave,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun EditDiaryMealSheetContent(
    entry: FoodLogEntry,
    onSave: (DiaryEntryEditDraft) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNutriSemanticColors.current
    var draft by remember(entry.id) { mutableStateOf(DiaryEntryEditDraft.fromEntry(entry)) }
    val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = entry.thumbnailPath) {
        value = ImageUtils.loadThumbnail(entry.thumbnailPath)
    }
    val imageBitmap = remember(thumbBitmap) { thumbBitmap?.asImageBitmap() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = entry.foodName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.edit_meal_sheet_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.foodName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        NumericStepperInputRow(
            label = stringResource(R.string.meal_weight_label, draft.unit),
            value = draft.weightOrVolume,
            unitSuffix = draft.unit,
            step = MEAL_WEIGHT_STEP,
            minValue = MIN_MEAL_WEIGHT,
            maxValue = MAX_MEAL_WEIGHT,
            decreaseContentDescription = stringResource(R.string.cd_decrease_weight),
            increaseContentDescription = stringResource(R.string.cd_increase_weight),
            inputTestTag = "sheet_meal_weight_input",
            decreaseTestTag = "sheet_meal_weight_decrease",
            increaseTestTag = "sheet_meal_weight_increase",
            onValueChange = { draft = draft.withWeight(it) }
        )

        NumericStepperInputRow(
            label = stringResource(R.string.meal_calories_label),
            value = draft.caloriesKcal,
            unitSuffix = stringResource(R.string.calories_unit),
            step = MEAL_CALORIES_STEP,
            minValue = MIN_MEAL_CALORIES,
            maxValue = MAX_MEAL_CALORIES,
            decreaseContentDescription = stringResource(R.string.cd_decrease_calories),
            increaseContentDescription = stringResource(R.string.cd_increase_calories),
            inputTestTag = "sheet_meal_calories_input",
            decreaseTestTag = "sheet_meal_calories_decrease",
            increaseTestTag = "sheet_meal_calories_increase",
            onValueChange = { draft = draft.withCalories(it) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MacroPreviewPill(
                label = stringResource(R.string.macro_protein),
                grams = draft.proteinGrams,
                accent = semantic.protein,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sheet_macro_protein")
            )
            MacroPreviewPill(
                label = stringResource(R.string.macro_carbs),
                grams = draft.carbsGrams,
                accent = semantic.carbs,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sheet_macro_carbs")
            )
            MacroPreviewPill(
                label = stringResource(R.string.macro_fat),
                grams = draft.fatGrams,
                accent = semantic.fat,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sheet_macro_fat")
            )
        }

        Text(
            text = stringResource(R.string.meal_edit_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(0.85f)
                    .heightIn(min = 50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = { onSave(draft) },
                modifier = Modifier
                    .weight(1.25f)
                    .heightIn(min = 50.dp)
                    .testTag("save_diary_meal_edit_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.action_save_changes),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun MacroPreviewPill(
    label: String,
    grams: Double,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatGrams(grams),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                maxLines = 1
            )
        }
    }
}
