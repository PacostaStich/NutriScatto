package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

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

    val glassStyle = remember(isDark, colorScheme.surfaceContainerLowest, colorScheme.surfaceContainerLow) {
        if (isDark) {
            HazeStyle(
                backgroundColor = colorScheme.surfaceContainerLow,
                blurRadius = 18.dp,
                noiseFactor = 0.04f,
                tints = listOf(
                    HazeTint(Color(0xFF171E1A).copy(alpha = 0.28f)),
                    HazeTint(Color.White.copy(alpha = 0.06f))
                ),
                fallbackTint = HazeTint(Color(0xFF171E1A).copy(alpha = 0.72f))
            )
        } else {
            HazeStyle(
                backgroundColor = colorScheme.surfaceContainerLowest,
                blurRadius = 18.dp,
                noiseFactor = 0.04f,
                tints = listOf(
                    HazeTint(Color(0xFFFAF8F4).copy(alpha = 0.26f)),
                    HazeTint(Color.White.copy(alpha = 0.12f))
                ),
                fallbackTint = HazeTint(Color(0xFFFAF8F4).copy(alpha = 0.74f))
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
    val activeCapsuleBorderBrush = remember(isDark, colorScheme.primary) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.26f else 0.72f),
                colorScheme.primary.copy(alpha = 0.22f)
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
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabs = NutriPillTabs
                val slotWidth = maxWidth / tabs.size
                val selectedIndex = tabs.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "pill_indicator_offset"
                )

                // Sliding active tab capsule
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(activeCapsuleColor)
                        .border(
                            width = 0.85.dp,
                            brush = activeCapsuleBorderBrush,
                            shape = CircleShape
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .selectableGroup()
                ) {
                    tabs.forEach { spec ->
                        val isSelected = spec.tab == selectedTab
                        val interactionSource = remember { MutableInteractionSource() }
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 1f,
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "pill_icon_scale_${spec.tab.name}"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                colorScheme.onPrimaryContainer
                            } else {
                                colorScheme.onSurface.copy(alpha = if (isDark) 0.80f else 0.74f)
                            },
                            animationSpec = tween(durationMillis = 200),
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
                                    imageVector = if (isSelected) spec.selectedIcon else spec.unselectedIcon,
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
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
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
