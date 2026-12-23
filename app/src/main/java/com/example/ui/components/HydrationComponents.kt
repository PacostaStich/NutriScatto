package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.HydrationReminderInterval
import com.example.model.MAX_DAILY_WATER_GLASSES
import com.example.model.WATER_GLASS_ML
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.rememberReducedMotion
import java.util.Locale

fun formatWaterLitersItalian(glasses: Int): String {
    val liters = (glasses.coerceAtLeast(0) * WATER_GLASS_ML) / 1000.0
    return String.format(Locale.ITALIAN, "%.2f", liters).trimEnd('0').trimEnd(',')
        .let { formatted ->
            if (formatted.contains(',')) formatted else "$formatted,0"
        }
}

@Composable
fun hydrationIntervalLabel(intervalMinutes: Int): String {
    return when (HydrationReminderInterval.fromMinutes(intervalMinutes)) {
        HydrationReminderInterval.TWO_HOURS -> stringResource(R.string.hydration_interval_2h)
        HydrationReminderInterval.THREE_HOURS -> stringResource(R.string.hydration_interval_3h)
        HydrationReminderInterval.FOUR_HOURS -> stringResource(R.string.hydration_interval_4h)
        HydrationReminderInterval.SIX_HOURS -> stringResource(R.string.hydration_interval_6h)
    }
}

@Composable
fun HydrationDashboardMiniStrip(
    waterGlasses: Int,
    targetGlasses: Int,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNutriSemanticColors.current
    val reducedMotion = rememberReducedMotion()
    val safeTarget = targetGlasses.coerceAtLeast(1)
    val animatedRatio by animateFloatAsState(
        targetValue = (waterGlasses.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "dashboard_water_progress"
    )
    val reached = waterGlasses >= safeTarget
    val barColor = if (reached) semantic.gradeA else semantic.water

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_hydration_strip"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = barColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.hydration_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hydration_glasses_of, waterGlasses, safeTarget),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (reached) semantic.gradeA else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.hydration_liters_plain,
                            formatWaterLitersItalian(waterGlasses)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            LinearProgressIndicator(
                progress = { animatedRatio },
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
fun HydrationCounterCard(
    glassesCount: Int,
    targetGlasses: Int,
    reminderEnabled: Boolean,
    reminderIntervalMinutes: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNutriSemanticColors.current
    val reducedMotion = rememberReducedMotion()
    val safeTarget = targetGlasses.coerceAtLeast(1)
    val goalReached = glassesCount >= safeTarget
    val accentColor = if (goalReached) semantic.gradeA else semantic.water
    val onAccentColor = if (goalReached) semantic.onGradeA else semantic.onWater
    val accentSurface = if (goalReached) semantic.positiveSurface else semantic.waterSurface
    val onAccentSurface = if (goalReached) semantic.onPositiveSurface else semantic.onWaterSurface
    val reminderBadgeCd = stringResource(R.string.cd_hydration_reminder_badge)

    val animatedProgress by animateFloatAsState(
        targetValue = (glassesCount.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "diary_water_bar"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("diary_hydration_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = accentSurface
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.hydration_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (reminderEnabled) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(semantic.waterSurface)
                            .clickable(
                                role = Role.Button,
                                onClick = onOpenSettings
                            )
                            .semantics { contentDescription = reminderBadgeCd }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("hydration_reminder_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = semantic.water,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.hydration_reminder_active_short,
                                    hydrationIntervalLabel(reminderIntervalMinutes)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.onWaterSurface
                            )
                        }
                    }
                }
            }

            // Segmented glass tracker (up to 12) or smooth bar for larger targets
            if (safeTarget <= 12) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(safeTarget) { index ->
                        val isFilled = index < glassesCount
                        val segmentColor by animateColorAsState(
                            targetValue = if (isFilled) {
                                accentColor
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            animationSpec = if (reducedMotion) snap() else spring(),
                            label = "water_segment_$index"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(segmentColor)
                        )
                    }
                }
            } else {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            }

            // Tactile stepper controls with clean centered metrics and 48dp touch targets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onDecrement,
                    enabled = glassesCount > 0,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hydration_decrement_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (glassesCount > 0) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    contentColor = if (glassesCount > 0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.hydration_remove_glass),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hydration_glasses_of, glassesCount, safeTarget),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("hydration_glasses_count")
                    )
                    Text(
                        text = stringResource(
                            R.string.hydration_liters_of,
                            formatWaterLitersItalian(glassesCount),
                            formatWaterLitersItalian(safeTarget)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    AnimatedVisibility(visible = goalReached) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = semantic.gradeA,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.hydration_goal_reached),
                                style = MaterialTheme.typography.labelSmall,
                                color = onAccentSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Surface(
                    onClick = onIncrement,
                    enabled = glassesCount < MAX_DAILY_WATER_GLASSES,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hydration_increment_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (glassesCount < MAX_DAILY_WATER_GLASSES) {
                        accentColor
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    contentColor = if (glassesCount < MAX_DAILY_WATER_GLASSES) {
                        onAccentColor
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.hydration_add_glass),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
