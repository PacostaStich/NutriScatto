package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.screens.NutriTab
import com.example.ui.theme.NutriScattoTheme
import com.example.ui.theme.rememberReducedMotion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Total bottom clearance required by scrollable content so items clear the
 * 64dp floating pill, its 12dp bottom margin, and 12dp breathing room above it.
 */
val NUTRI_FLOATING_PILL_CLEARANCE = 88.dp

private val PillHeight = 64.dp
private val PillOuterHorizontalPadding = 24.dp
private val PillOuterVerticalPadding = 12.dp
private val PillInnerPadding = 6.dp

private data class NutriPillTabSpec(
    val tab: NutriTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NutriPillTabs = listOf(
    NutriPillTabSpec(
        tab = NutriTab.HOME,
        labelRes = R.string.tab_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    NutriPillTabSpec(
        tab = NutriTab.DIARY,
        labelRes = R.string.tab_diary,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_diary"
    ),
    NutriPillTabSpec(
        tab = NutriTab.GOALS,
        labelRes = R.string.tab_goals,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_goals"
    )
)

@Composable
fun NutriFrostedPillBottomBar(
    selectedTab: NutriTab,
    onSelectTab: (NutriTab) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val view = LocalView.current
    val reducedMotion = rememberReducedMotion()

    val glassStyle = remember(isDark, colorScheme.surfaceContainerLowest, colorScheme.surfaceContainerLow, colorScheme.background) {
        if (isDark) {
            HazeStyle(
                backgroundColor = colorScheme.surfaceContainerLow,
                blurRadius = 18.dp,
                noiseFactor = 0.04f,
                tints = listOf(
                    HazeTint(colorScheme.surfaceContainerLow.copy(alpha = 0.28f)),
                    HazeTint(Color.White.copy(alpha = 0.06f))
                ),
                fallbackTint = HazeTint(colorScheme.surfaceContainerLow.copy(alpha = 0.72f))
            )
        } else {
            HazeStyle(
                backgroundColor = colorScheme.surfaceContainerLowest,
                blurRadius = 18.dp,
                noiseFactor = 0.04f,
                tints = listOf(
                    HazeTint(colorScheme.background.copy(alpha = 0.26f)),
                    HazeTint(Color.White.copy(alpha = 0.12f))
                ),
                fallbackTint = HazeTint(colorScheme.background.copy(alpha = 0.74f))
            )
        }
    }

    val specularBorderBrush = remember(isDark, colorScheme.outlineVariant) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.12f),
                    Color.White.copy(alpha = 0.18f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    Color.White.copy(alpha = 0.48f),
                    colorScheme.outlineVariant.copy(alpha = 0.42f)
                )
            )
        }
    }

    val activeCapsuleColor = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.48f else 0.52f)
    val draggingCapsuleColor = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.64f else 0.68f)
    val activeCapsuleBorderBrush = remember(isDark, colorScheme.primary) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.26f else 0.72f),
                colorScheme.primary.copy(alpha = 0.22f)
            )
        )
    }
    val draggingCapsuleBorderBrush = remember(isDark, colorScheme.primary) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.54f else 0.96f),
                Color.White.copy(alpha = if (isDark) 0.20f else 0.45f),
                colorScheme.primary.copy(alpha = 0.36f)
            )
        )
    }

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(
                horizontal = PillOuterHorizontalPadding,
                vertical = PillOuterVerticalPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 264.dp, max = 324.dp)
                .fillMaxWidth()
                .height(PillHeight)
                .shadow(
                    elevation = if (isDark) 12.dp else 10.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.42f else 0.11f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.13f),
                    clip = false
                )
                .clip(CircleShape)
                .hazeEffect(state = hazeState, style = glassStyle)
                .border(
                    width = 1.25.dp,
                    brush = specularBorderBrush,
                    shape = CircleShape
                )
                .padding(PillInnerPadding)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("nav_pill_track")
            ) {
                val tabs = NutriPillTabs
                val density = LocalDensity.current
                val coroutineScope = rememberCoroutineScope()
                val slotWidth = maxWidth / tabs.size
                val slotWidthPx = with(density) { slotWidth.toPx() }
                val maxOffsetPx = slotWidthPx * (tabs.size - 1)
                val selectedIndex = tabs.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
                val currentSelectedIndex by rememberUpdatedState(selectedIndex)
                val currentOnSelectTab by rememberUpdatedState(onSelectTab)

                var isDragging by remember { mutableStateOf(false) }
                var hoveredIndex by remember { mutableIntStateOf(selectedIndex) }
                var hasInitializedOffset by remember { mutableStateOf(false) }
                val indicatorOffsetPx = remember { Animatable(0f) }

                LaunchedEffect(selectedIndex, slotWidthPx, reducedMotion) {
                    if (!isDragging && slotWidthPx > 0f) {
                        val target = slotWidthPx * selectedIndex
                        hoveredIndex = selectedIndex
                        if (!hasInitializedOffset || reducedMotion) {
                            indicatorOffsetPx.snapTo(target)
                            hasInitializedOffset = true
                        } else {
                            indicatorOffsetPx.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                }

                val capsuleScaleX by animateFloatAsState(
                    targetValue = if (isDragging) 1.06f else 1f,
                    animationSpec = if (reducedMotion) {
                        snap()
                    } else {
                        spring(
                            dampingRatio = 0.62f,
                            stiffness = Spring.StiffnessMedium
                        )
                    },
                    label = "pill_capsule_scale_x"
                )
                val capsuleScaleY by animateFloatAsState(
                    targetValue = if (isDragging) 1.08f else 1f,
                    animationSpec = if (reducedMotion) {
                        snap()
                    } else {
                        spring(
                            dampingRatio = 0.62f,
                            stiffness = Spring.StiffnessMedium
                        )
                    },
                    label = "pill_capsule_scale_y"
                )
                val capsuleFillColor by animateColorAsState(
                    targetValue = if (isDragging) draggingCapsuleColor else activeCapsuleColor,
                    animationSpec = if (reducedMotion) snap() else tween(durationMillis = 150),
                    label = "pill_capsule_fill"
                )

                val visualActiveIndex = if (isDragging) hoveredIndex else selectedIndex

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(slotWidthPx, tabs.size) {
                            if (slotWidthPx <= 0f) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downIndex = (down.position.x / slotWidthPx)
                                    .toInt()
                                    .coerceIn(0, tabs.lastIndex)

                                // Only start liquid-glass scrubbing when touching the currently active tab
                                if (downIndex != currentSelectedIndex) return@awaitEachGesture

                                var rawOffset = currentSelectedIndex * slotWidthPx
                                val dragStart = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                                    change.consume()
                                    rawOffset += over
                                } ?: return@awaitEachGesture

                                isDragging = true
                                hoveredIndex = currentSelectedIndex
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)

                                fun applyOffset(offset: Float) {
                                    val rubberBanded = when {
                                        offset < 0f -> offset * 0.22f
                                        offset > maxOffsetPx -> maxOffsetPx + (offset - maxOffsetPx) * 0.22f
                                        else -> offset
                                    }
                                    coroutineScope.launch {
                                        indicatorOffsetPx.snapTo(rubberBanded)
                                    }
                                    val nextHover = ((offset + slotWidthPx / 2f) / slotWidthPx)
                                        .toInt()
                                        .coerceIn(0, tabs.lastIndex)
                                    if (nextHover != hoveredIndex) {
                                        hoveredIndex = nextHover
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                }

                                applyOffset(rawOffset)

                                val finishedNormally = horizontalDrag(dragStart.id) { change ->
                                    val deltaX = change.positionChange().x
                                    change.consume()
                                    rawOffset += deltaX
                                    applyOffset(rawOffset)
                                }

                                val targetIndex = if (finishedNormally) hoveredIndex else currentSelectedIndex
                                isDragging = false

                                if (finishedNormally && targetIndex != currentSelectedIndex) {
                                    currentOnSelectTab(tabs[targetIndex].tab)
                                }

                                coroutineScope.launch {
                                    if (reducedMotion) {
                                        indicatorOffsetPx.snapTo(targetIndex * slotWidthPx)
                                    } else {
                                        indicatorOffsetPx.animateTo(
                                            targetValue = targetIndex * slotWidthPx,
                                            animationSpec = spring(
                                                dampingRatio = 0.72f,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                }
                            }
                        }
                ) {
                    // Sliding liquid-glass active tab capsule
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(indicatorOffsetPx.value.roundToInt(), 0) }
                            .width(slotWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = capsuleScaleX
                                scaleY = capsuleScaleY
                            }
                            .clip(CircleShape)
                            .background(capsuleFillColor)
                            .border(
                                width = if (isDragging) 1.15.dp else 0.85.dp,
                                brush = if (isDragging) draggingCapsuleBorderBrush else activeCapsuleBorderBrush,
                                shape = CircleShape
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .selectableGroup()
                    ) {
                        tabs.forEachIndexed { index, spec ->
                            val isSelected = spec.tab == selectedTab
                            val isVisuallyActive = index == visualActiveIndex
                            val interactionSource = remember { MutableInteractionSource() }
                            val iconScale by animateFloatAsState(
                                targetValue = when {
                                    isDragging && isVisuallyActive -> 1.14f
                                    isVisuallyActive -> 1.08f
                                    else -> 1f
                                },
                                animationSpec = if (reducedMotion) {
                                    snap()
                                } else {
                                    spring(
                                        dampingRatio = 0.72f,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                },
                                label = "pill_icon_scale_${spec.tab.name}"
                            )
                            val contentColor by animateColorAsState(
                                targetValue = if (isVisuallyActive) {
                                    colorScheme.onPrimaryContainer
                                } else {
                                    colorScheme.onSurface.copy(alpha = if (isDark) 0.80f else 0.74f)
                                },
                                animationSpec = if (reducedMotion) snap() else tween(durationMillis = 160),
                                label = "pill_content_color_${spec.tab.name}"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .selectable(
                                        selected = isSelected,
                                        onClick = {
                                            if (!isSelected) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                onSelectTab(spec.tab)
                                            }
                                        },
                                        role = Role.Tab,
                                        interactionSource = interactionSource,
                                        indication = null
                                    )
                                    .testTag(spec.testTag),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isVisuallyActive) spec.selectedIcon else spec.unselectedIcon,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                    Text(
                                        text = stringResource(spec.labelRes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isVisuallyActive) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = contentColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Frosted Pill - Light", showBackground = true)
@Composable
private fun NutriFrostedPillBottomBarLightPreview() {
    NutriScattoTheme(darkTheme = false) {
        val hazeState = remember { HazeState() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(100.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {}
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(100.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondary
                ) {}
            }
            NutriFrostedPillBottomBar(
                selectedTab = NutriTab.HOME,
                onSelectTab = {},
                hazeState = hazeState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Preview(name = "Frosted Pill - Dark", showBackground = true)
@Composable
private fun NutriFrostedPillBottomBarDarkPreview() {
    NutriScattoTheme(darkTheme = true) {
        val hazeState = remember { HazeState() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(100.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {}
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(100.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {}
            }
            NutriFrostedPillBottomBar(
                selectedTab = NutriTab.DIARY,
                onSelectTab = {},
                hazeState = hazeState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
