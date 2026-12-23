package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.model.FoodLogEntry
import com.example.model.GoalAlertLevel
import com.example.model.GoalImpactAssessment
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.rememberReducedMotion
import com.example.util.ImageUtils
import kotlin.math.roundToInt

@Composable
fun DailyGoalDashboardCard(
    goal: DailyGoal,
    totals: DailyTotals,
    isToday: Boolean,
    onEditGoalClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedDayLabel: String? = null
) {
    val semantic = LocalNutriSemanticColors.current
    val reducedMotion = rememberReducedMotion()
    val targetKcal = goal.caloriesTarget.coerceAtLeast(1)
    val rawRatio = totals.caloriesKcal.toFloat() / targetKcal.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = rawRatio.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "daily_kcal_ring"
    )

    val isExceeded = totals.caloriesKcal > targetKcal
    val isReached = totals.caloriesKcal == targetKcal
    val isApproaching = !isExceeded && !isReached && rawRatio >= 0.85f

    val ringColor = when {
        isExceeded -> MaterialTheme.colorScheme.error
        isReached || isApproaching -> semantic.gradeD
        else -> MaterialTheme.colorScheme.primary
    }
    val statusContainerColor = when {
        isExceeded -> MaterialTheme.colorScheme.errorContainer
        isReached || isApproaching -> semantic.cautionSurface
        else -> semantic.positiveSurface
    }
    val statusContentColor = when {
        isExceeded -> MaterialTheme.colorScheme.onErrorContainer
        isReached || isApproaching -> semantic.onCautionSurface
        else -> semantic.onPositiveSurface
    }
    val statusLabel = when {
        isExceeded -> stringResource(R.string.daily_goal_exceeded, totals.caloriesKcal - targetKcal)
        isReached -> stringResource(R.string.daily_goal_reached)
        else -> stringResource(R.string.daily_goal_remaining, (targetKcal - totals.caloriesKcal).coerceAtLeast(0))
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_goal_dashboard_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isToday -> stringResource(R.string.daily_goal_card_title)
                        !selectedDayLabel.isNullOrBlank() -> stringResource(
                            R.string.daily_goal_day_title_dated,
                            selectedDayLabel
                        )
                        else -> stringResource(R.string.daily_goal_day_title)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    onClick = onEditGoalClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("edit_goal_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.daily_goal_customize_cta),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 10.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(rawRatio * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ringColor
                        )
                        Text(
                            text = stringResource(R.string.calories_unit),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.daily_goal_consumed_of,
                            totals.caloriesKcal,
                            targetKcal
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusContainerColor
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusContentColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MacroGoalMiniBar(
                    label = stringResource(R.string.macro_protein),
                    consumedGrams = totals.proteinGrams,
                    targetGrams = goal.proteinTargetGrams,
                    accentColor = semantic.protein,
                    modifier = Modifier.weight(1f)
                )
                MacroGoalMiniBar(
                    label = stringResource(R.string.macro_carbs),
                    consumedGrams = totals.carbsGrams,
                    targetGrams = goal.carbsTargetGrams,
                    accentColor = semantic.carbs,
                    modifier = Modifier.weight(1f)
                )
                MacroGoalMiniBar(
                    label = stringResource(R.string.macro_fat),
                    consumedGrams = totals.fatGrams,
                    targetGrams = goal.fatTargetGrams,
                    accentColor = semantic.fat,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!goal.isCustomized) {
                Text(
                    text = stringResource(R.string.daily_goal_default_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MacroGoalMiniBar(
    label: String,
    consumedGrams: Double,
    targetGrams: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val safeTarget = targetGrams.coerceAtLeast(1)
    val ratio = (consumedGrams / safeTarget.toDouble()).toFloat()
    val exceeded = consumedGrams > safeTarget
    val barColor = if (exceeded) MaterialTheme.colorScheme.error else accentColor

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${consumedGrams.roundToInt()}/${safeTarget}g",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (exceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
        }
    }
}

@Composable
fun GoalImpactBanner(
    impact: GoalImpactAssessment,
    isLoggedAtCurrentPortion: Boolean,
    onRemoveFromDiaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    targetDayLabel: String? = null
) {
    val semantic = LocalNutriSemanticColors.current
    val customDayLabel = targetDayLabel?.takeIf { it.isNotBlank() }

    if (isLoggedAtCurrentPortion) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("goal_impact_logged_banner"),
            shape = RoundedCornerShape(22.dp),
            color = semantic.positiveSurface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = semantic.gradeA,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (customDayLabel != null) {
                            stringResource(
                                R.string.impact_logged_confirmation_day,
                                customDayLabel,
                                impact.addedCalories
                            )
                        } else {
                            stringResource(R.string.impact_logged_confirmation, impact.addedCalories)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = semantic.onPositiveSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.daily_goal_consumed_of,
                            impact.projectedCalories,
                            impact.targetCalories
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = semantic.onPositiveSurface.copy(alpha = 0.85f)
                    )
                }
                TextButton(
                    onClick = onRemoveFromDiaryClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("undo_log_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_remove_from_diary),
                        style = MaterialTheme.typography.labelLarge,
                        color = semantic.onPositiveSurface
                    )
                }
            }
        }
        return
    }

    AnimatedContent(
        targetState = impact,
        label = "goal_impact_transition",
        modifier = modifier
    ) { state ->
        val containerColor = when (state.alertLevel) {
            GoalAlertLevel.ALREADY_REACHED -> MaterialTheme.colorScheme.errorContainer
            GoalAlertLevel.WILL_EXCEED -> semantic.cautionSurface
            GoalAlertLevel.APPROACHING -> semantic.cautionSurface
            GoalAlertLevel.SAFE -> semantic.positiveSurface
        }
        val contentColor = when (state.alertLevel) {
            GoalAlertLevel.ALREADY_REACHED -> MaterialTheme.colorScheme.onErrorContainer
            GoalAlertLevel.WILL_EXCEED -> semantic.onCautionSurface
            GoalAlertLevel.APPROACHING -> semantic.onCautionSurface
            GoalAlertLevel.SAFE -> semantic.onPositiveSurface
        }
        val accentColor = when (state.alertLevel) {
            GoalAlertLevel.ALREADY_REACHED -> MaterialTheme.colorScheme.error
            GoalAlertLevel.WILL_EXCEED -> semantic.gradeD
            GoalAlertLevel.APPROACHING -> semantic.gradeC
            GoalAlertLevel.SAFE -> semantic.gradeA
        }
        val icon = when (state.alertLevel) {
            GoalAlertLevel.ALREADY_REACHED -> Icons.Rounded.ErrorOutline
            GoalAlertLevel.WILL_EXCEED -> Icons.Rounded.WarningAmber
            GoalAlertLevel.APPROACHING -> Icons.Rounded.Info
            GoalAlertLevel.SAFE -> Icons.Rounded.CheckCircle
        }
        val title = when (state.alertLevel) {
            GoalAlertLevel.ALREADY_REACHED -> stringResource(R.string.impact_already_reached_title)
            GoalAlertLevel.WILL_EXCEED -> stringResource(R.string.impact_will_exceed_title)
            GoalAlertLevel.APPROACHING -> stringResource(R.string.impact_approaching_title)
            GoalAlertLevel.SAFE -> if (customDayLabel != null) {
                stringResource(R.string.impact_safe_title_day, customDayLabel)
            } else {
                stringResource(R.string.impact_safe_title)
            }
        }

        val trackColor = contentColor.copy(alpha = 0.14f)
        val existingBarColor = contentColor.copy(alpha = 0.52f)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_impact_banner_${state.alertLevel.name.lowercase()}"),
            shape = RoundedCornerShape(22.dp),
            color = containerColor
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor
                    )
                }

                Text(
                    text = if (customDayLabel != null) {
                        stringResource(
                            R.string.impact_preview_line_day,
                            customDayLabel,
                            state.currentCalories,
                            state.addedCalories,
                            state.projectedCalories,
                            state.targetCalories
                        )
                    } else {
                        stringResource(
                            R.string.impact_preview_line,
                            state.currentCalories,
                            state.addedCalories,
                            state.projectedCalories,
                            state.targetCalories
                        )
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor
                )

                // Dual-segment projection bar (existing today + this food)
                val targetFloat = state.targetCalories.coerceAtLeast(1).toFloat()
                val existingFraction = (state.currentCalories / targetFloat).coerceIn(0f, 1f)
                val projectedFraction = (state.projectedCalories / targetFloat).coerceIn(0f, 1f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                ) {
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                    if (projectedFraction > 0f) {
                        drawRoundRect(
                            color = accentColor,
                            size = Size(size.width * projectedFraction, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                    if (existingFraction > 0f) {
                        drawRoundRect(
                            color = existingBarColor,
                            size = Size(size.width * existingFraction, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }

                val deltaText = if (state.overByCalories > 0) {
                    stringResource(R.string.impact_over_delta, state.overByCalories)
                } else {
                    stringResource(R.string.impact_remaining_delta, state.remainingAfterCalories)
                }
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor
                )

                if (state.exceededMacroNames.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.impact_macro_warning_prefix,
                                state.exceededMacroNames.joinToString(", ")
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FoodLogEntryCard(
    entry: FoodLogEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onCopyToToday: (() -> Unit)? = null
) {
    val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = entry.thumbnailPath) {
        value = ImageUtils.loadThumbnail(entry.thumbnailPath)
    }
    val imageBitmap = remember(thumbBitmap) { thumbBitmap?.asImageBitmap() }
    val badgeColor = gradeColor(entry.nutriGrade)
    val onBadgeColor = onGradeColor(entry.nutriGrade)

    Surface(
        onClick = onEdit,
        modifier = modifier
            .fillMaxWidth()
            .testTag("diary_entry_${entry.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = entry.foodName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    CategoryPlaceholderBadge(
                        category = entry.category,
                        size = 58.dp,
                        cornerRadius = 14.dp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = entry.foodName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${entry.caloriesKcal} kcal",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1
                    )
                }

                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = badgeColor
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = entry.nutriGrade.letter,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = onBadgeColor
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_diary_entry_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_remove_from_diary),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            if (onCopyToToday != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    FilledTonalButton(
                        onClick = onCopyToToday,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("copy_diary_entry_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_meal_to_today),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_copy_to_today),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
