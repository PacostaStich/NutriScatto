package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.NutriGrade
import com.example.model.TextMealInput
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.rememberReducedMotion
import kotlin.math.roundToInt

@Composable
fun gradeColor(grade: NutriGrade): Color {
    val semantic = LocalNutriSemanticColors.current
    return when (grade) {
        NutriGrade.A -> semantic.gradeA
        NutriGrade.B -> semantic.gradeB
        NutriGrade.C -> semantic.gradeC
        NutriGrade.D -> semantic.gradeD
        NutriGrade.E -> semantic.gradeE
    }
}

@Composable
fun onGradeColor(grade: NutriGrade): Color {
    val semantic = LocalNutriSemanticColors.current
    return when (grade) {
        NutriGrade.A -> semantic.onGradeA
        NutriGrade.B -> semantic.onGradeB
        NutriGrade.C -> semantic.onGradeC
        NutriGrade.D -> semantic.onGradeD
        NutriGrade.E -> semantic.onGradeE
    }
}

@Composable
fun HealthScoreGauge(
    score: Int,
    grade: NutriGrade,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    var revealed by remember(score) { mutableStateOf(reducedMotion) }
    LaunchedEffect(score, reducedMotion) { revealed = true }

    val animatedFraction by animateFloatAsState(
        targetValue = if (revealed) (score.coerceIn(0, 100) / 100f) else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        },
        label = "health_score_arc"
    )

    val activeColor = gradeColor(grade)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Box(
        modifier = modifier.size(132.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 12.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = 140f,
                sweepAngle = 260f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp
                ),
                color = activeColor
            )
            Text(
                text = stringResource(R.string.health_score_out_of),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun NutriGradeStrip(
    activeGrade: NutriGrade,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NutriGrade.entries.forEach { grade ->
            val isActive = grade == activeGrade
            val color = gradeColor(grade)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(if (isActive) 44.dp else 32.dp),
                shape = RoundedCornerShape(if (isActive) 14.dp else 10.dp),
                color = if (isActive) color else color.copy(alpha = 0.22f),
                tonalElevation = if (isActive) 4.dp else 0.dp,
                shadowElevation = if (isActive) 3.dp else 0.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = grade.letter,
                        style = if (isActive) {
                            MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        color = if (isActive) onGradeColor(grade) else color
                    )
                }
            }
        }
    }
}

@Composable
fun MacroDistributionBar(
    proteinGrams: Double,
    carbsGrams: Double,
    fatGrams: Double,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNutriSemanticColors.current
    val proteinKcal = (proteinGrams * 4.0).coerceAtLeast(0.0)
    val carbsKcal = (carbsGrams * 4.0).coerceAtLeast(0.0)
    val fatKcal = (fatGrams * 9.0).coerceAtLeast(0.0)
    val totalMacroKcal = (proteinKcal + carbsKcal + fatKcal).coerceAtLeast(1.0)

    val pRatio = (proteinKcal / totalMacroKcal).toFloat().coerceIn(0f, 1f)
    val cRatio = (carbsKcal / totalMacroKcal).toFloat().coerceIn(0f, 1f)
    val fRatio = (1f - pRatio - cRatio).coerceIn(0f, 1f)

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(999.dp))
        ) {
            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            val gap = 3.dp.toPx()
            val pWidth = (size.width * pRatio - gap / 2f).coerceAtLeast(0f)
            val cStart = size.width * pRatio + gap / 2f
            val cWidth = (size.width * cRatio - gap).coerceAtLeast(0f)
            val fStart = size.width * (pRatio + cRatio) + gap / 2f
            val fWidth = (size.width * fRatio - gap / 2f).coerceAtLeast(0f)

            if (pWidth > 0f) {
                drawRect(
                    color = semantic.protein,
                    topLeft = Offset(0f, 0f),
                    size = Size(pWidth, size.height)
                )
            }
            if (cWidth > 0f) {
                drawRect(
                    color = semantic.carbs,
                    topLeft = Offset(cStart, 0f),
                    size = Size(cWidth, size.height)
                )
            }
            if (fWidth > 0f) {
                drawRect(
                    color = semantic.fat,
                    topLeft = Offset(fStart, 0f),
                    size = Size(fWidth, size.height)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MacroStatTile(
                label = stringResource(R.string.macro_protein),
                grams = proteinGrams,
                percent = (pRatio * 100f).roundToInt(),
                accentColor = semantic.protein,
                modifier = Modifier.weight(1f)
            )
            MacroStatTile(
                label = stringResource(R.string.macro_carbs),
                grams = carbsGrams,
                percent = (cRatio * 100f).roundToInt(),
                accentColor = semantic.carbs,
                modifier = Modifier.weight(1f)
            )
            MacroStatTile(
                label = stringResource(R.string.macro_fat),
                grams = fatGrams,
                percent = (fRatio * 100f).roundToInt(),
                accentColor = semantic.fat,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MacroStatTile(
    label: String,
    grams: Double,
    percent: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = formatGrams(grams),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$percent% kcal",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily
                ),
                color = accentColor
            )
        }
    }
}

@Composable
fun ScanningPhotoPreview(
    bitmap: Bitmap,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val reducedMotion = rememberReducedMotion()
    val sweepProgress: Float
    val glowAlpha: Float
    if (reducedMotion) {
        sweepProgress = 0.5f
        glowAlpha = 0.75f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "scan_sweep")
        val animatedSweep by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scan_line_y"
        )
        val animatedGlow by infiniteTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scan_glow"
        )
        sweepProgress = animatedSweep
        glowAlpha = animatedGlow
    }
    val accentColor = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.primaryContainer

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(28.dp))
    ) {
        Image(
            bitmap = imageBitmap,
            contentDescription = stringResource(R.string.cd_captured_food),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineY = size.height * (0.08f + 0.84f * sweepProgress)
            val bandHeight = size.height * 0.18f

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentColor.copy(alpha = 0.38f * glowAlpha),
                        secondaryAccent.copy(alpha = 0.6f * glowAlpha),
                        Color.Transparent
                    ),
                    startY = (lineY - bandHeight / 2f).coerceAtLeast(0f),
                    endY = (lineY + bandHeight / 2f).coerceAtMost(size.height)
                )
            )
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = Offset(0f, lineY),
                end = Offset(size.width, lineY),
                strokeWidth = 3.dp.toPx()
            )
        }
    }
}

fun categoryIcon(category: String): ImageVector = when (category.trim().lowercase()) {
    "bevanda" -> Icons.Rounded.LocalCafe
    "dolce" -> Icons.Rounded.Cake
    "frutta e verdura" -> Icons.Rounded.Eco
    "snack" -> Icons.Rounded.BakeryDining
    else -> Icons.Rounded.Restaurant
}

@Composable
fun CategoryPlaceholderBadge(
    category: String,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    val iconSize = (size.value * 0.44f).dp
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = category,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun AnalyzingTextMealPreview(
    textInput: TextMealInput,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNutriSemanticColors.current
    val reducedMotion = rememberReducedMotion()
    val ringAlpha: Float
    if (reducedMotion) {
        ringAlpha = 0.14f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "text_meal_pulse")
        val animatedRingAlpha by infiniteTransition.animateFloat(
            initialValue = 0.08f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "text_meal_ring_alpha"
        )
        ringAlpha = animatedRingAlpha
    }

    Box(
        modifier = modifier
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
                    color = semantic.heroAccentPrimary.copy(alpha = ringAlpha),
                    radius = size.minDimension * 0.65f,
                    center = orbCenter
                )
                drawCircle(
                    color = semantic.heroAccentWarm.copy(alpha = ringAlpha * 0.85f),
                    radius = size.minDimension * 0.36f,
                    center = orbCenter
                )
                drawCircle(
                    color = semantic.heroAccentPrimary.copy(alpha = ringAlpha + 0.08f),
                    radius = size.minDimension * 0.50f,
                    center = orbCenter,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            .padding(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
                        text = stringResource(R.string.text_meal_analyzing_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }

            Text(
                text = "“${textInput.trimmedDescription}”",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            textInput.formatQuantityLabel()?.let { quantity ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = quantity,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

fun formatGrams(value: Double): String {
    return if (value >= 10.0) {
        "${value.roundToInt()} g"
    } else {
        val rounded = (value * 10.0).roundToInt() / 10.0
        if (rounded % 1.0 == 0.0) "${rounded.toInt()} g" else "$rounded g"
    }
}
