package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Softly fades/feathers the top and bottom visible edges of a vertically scrollable LazyColumn
 * while scrolling, avoiding harsh clipping lines at viewport boundaries.
 */
fun Modifier.verticalScrollEdgeFade(
    listState: LazyListState,
    topFadeHeight: Dp = 36.dp,
    bottomFadeHeight: Dp = 40.dp,
    topInsetPadding: Dp = 0.dp,
    bottomInsetPadding: Dp = 0.dp
): Modifier = composed {
    val canScrollUp by remember(listState) {
        derivedStateOf { listState.canScrollBackward }
    }
    val canScrollDown by remember(listState) {
        derivedStateOf { listState.canScrollForward }
    }

    val topAlpha by animateFloatAsState(
        targetValue = if (canScrollUp) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "scroll_top_edge_fade"
    )
    val bottomAlpha by animateFloatAsState(
        targetValue = if (canScrollDown) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "scroll_bottom_edge_fade"
    )

    this
        .graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
        .drawWithContent {
            drawContent()

            val topInsetPx = topInsetPadding.toPx().coerceAtLeast(0f)
            val topFadePx = topFadeHeight.toPx().coerceAtLeast(1f)
            val totalTopPx = (topInsetPx + topFadePx).coerceAtMost(size.height * 0.45f)

            if (topAlpha > 0.005f && totalTopPx > 0f) {
                val insetStop = (topInsetPx / totalTopPx).coerceIn(0f, 0.75f)
                val fadeSpan = (1f - insetStop).coerceAtLeast(0.01f)
                val maskAt0 = 1f - topAlpha
                val maskAt30 = 1f - topAlpha * 0.76f
                val maskAt65 = 1f - topAlpha * 0.34f
                val maskAt88 = 1f - topAlpha * 0.10f

                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = maskAt0),
                            insetStop to Color.Black.copy(alpha = maskAt0),
                            (insetStop + fadeSpan * 0.30f) to Color.Black.copy(alpha = maskAt30),
                            (insetStop + fadeSpan * 0.65f) to Color.Black.copy(alpha = maskAt65),
                            (insetStop + fadeSpan * 0.88f) to Color.Black.copy(alpha = maskAt88),
                            1f to Color.Black
                        ),
                        startY = 0f,
                        endY = totalTopPx
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, totalTopPx),
                    blendMode = BlendMode.DstIn
                )
            }

            val bottomInsetPx = bottomInsetPadding.toPx().coerceAtLeast(0f)
            val bottomFadePx = bottomFadeHeight.toPx().coerceAtLeast(1f)
            val totalBottomPx = (bottomInsetPx + bottomFadePx).coerceAtMost(size.height * 0.45f)

            if (bottomAlpha > 0.005f && totalBottomPx > 0f) {
                val startY = size.height - totalBottomPx
                val fadeEndStop = ((totalBottomPx - bottomInsetPx) / totalBottomPx).coerceIn(0.25f, 1f)
                val maskAt12 = 1f - bottomAlpha * 0.10f
                val maskAt35 = 1f - bottomAlpha * 0.34f
                val maskAt70 = 1f - bottomAlpha * 0.76f
                val maskAt100 = 1f - bottomAlpha

                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black,
                            (fadeEndStop * 0.12f) to Color.Black.copy(alpha = maskAt12),
                            (fadeEndStop * 0.35f) to Color.Black.copy(alpha = maskAt35),
                            (fadeEndStop * 0.70f) to Color.Black.copy(alpha = maskAt70),
                            fadeEndStop to Color.Black.copy(alpha = maskAt100),
                            1f to Color.Black.copy(alpha = maskAt100)
                        ),
                        startY = startY,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, startY),
                    size = Size(size.width, totalBottomPx),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}
