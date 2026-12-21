package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyGoal
import com.example.model.DailyTotals
import com.example.model.FoodAnalysisResult
import com.example.model.FoodLogEntry
import com.example.model.WeeklyCalendarState
import com.example.ui.components.DailyGoalDashboardCard
import com.example.ui.components.gradeColor
import com.example.ui.components.verticalScrollEdgeFade
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.MonoFontFamily

enum class NutriTab {
    HOME,
    DIARY,
    GOALS
}

@Composable
fun ScannerHomeScreen(
    selectedTab: NutriTab,
    onSelectTab: (NutriTab) -> Unit,
    dailyGoal: DailyGoal,
    todayTotals: DailyTotals,
    todayWaterGlasses: Int,
    weeklyCalendarState: WeeklyCalendarState,
    selectedDateKey: String,
    selectedDateTotals: DailyTotals,
    selectedDateWaterGlasses: Int,
    diaryEntries: List<FoodLogEntry>,
    recentScans: List<FoodAnalysisResult>,
    bannerMessage: String?,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onSaveGoal: (DailyGoal) -> Unit,
    onAddWaterGlass: () -> Unit,
    onRemoveWaterGlass: () -> Unit,
    onSelectDate: (String) -> Unit,
    onPrevWeekClick: () -> Unit,
    onNextWeekClick: () -> Unit,
    onJumpToTodayClick: () -> Unit,
    onRemoveDiaryEntry: (Long) -> Unit,
    onOpenRecentScan: (FoodAnalysisResult) -> Unit,
    onRemoveRecentScan: (String) -> Unit,
    onDismissBanner: () -> Unit
) {
    val layoutDirection = LocalLayoutDirection.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NutriBottomNavigationBar(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab
            )
        }
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection)
                )
        ) {
            Crossfade(
                targetState = selectedTab,
                label = "nutri_tab_transition"
            ) { tab ->
                when (tab) {
                    NutriTab.HOME -> {
                        HomeTabContent(
                            dailyGoal = dailyGoal,
                            todayTotals = todayTotals,
                            todayWaterGlasses = todayWaterGlasses,
                            recentScans = recentScans,
                            bannerMessage = bannerMessage,
                            topInset = topInset,
                            bottomInset = bottomInset,
                            onTakePhotoClick = onTakePhotoClick,
                            onPickGalleryClick = onPickGalleryClick,
                            onEditGoalClick = { onSelectTab(NutriTab.GOALS) },
                            onOpenRecentScan = onOpenRecentScan,
                            onRemoveRecentScan = onRemoveRecentScan,
                            onDismissBanner = onDismissBanner
                        )
                    }

                    NutriTab.DIARY -> {
                        DiaryTabContent(
                            dailyGoal = dailyGoal,
                            weeklyCalendarState = weeklyCalendarState,
                            selectedDateKey = selectedDateKey,
                            selectedDateTotals = selectedDateTotals,
                            waterGlasses = selectedDateWaterGlasses,
                            diaryEntries = diaryEntries,
                            topInset = topInset,
                            bottomInset = bottomInset,
                            onEditGoalClick = { onSelectTab(NutriTab.GOALS) },
                            onAddWaterGlass = onAddWaterGlass,
                            onRemoveWaterGlass = onRemoveWaterGlass,
                            onSelectDate = onSelectDate,
                            onPrevWeekClick = onPrevWeekClick,
                            onNextWeekClick = onNextWeekClick,
                            onJumpToTodayClick = onJumpToTodayClick,
                            onRemoveDiaryEntry = onRemoveDiaryEntry
                        )
                    }

                    NutriTab.GOALS -> {
                        GoalsTabContent(
                            currentGoal = dailyGoal,
                            topInset = topInset,
                            bottomInset = bottomInset,
                            onSaveGoal = onSaveGoal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NutriBottomNavigationBar(
    selectedTab: NutriTab,
    onSelectTab: (NutriTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp
        ) {
            val itemColors = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )

            NavigationBarItem(
                selected = selectedTab == NutriTab.HOME,
                onClick = { onSelectTab(NutriTab.HOME) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == NutriTab.HOME) {
                            Icons.Rounded.Home
                        } else {
                            Icons.Outlined.Home
                        },
                        contentDescription = stringResource(R.string.tab_home)
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.tab_home),
                        maxLines = 1
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_home")
            )

            NavigationBarItem(
                selected = selectedTab == NutriTab.DIARY,
                onClick = { onSelectTab(NutriTab.DIARY) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == NutriTab.DIARY) {
                            Icons.Rounded.CalendarMonth
                        } else {
                            Icons.Outlined.CalendarMonth
                        },
                        contentDescription = stringResource(R.string.tab_diary)
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.tab_diary),
                        maxLines = 1
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_diary")
            )

            NavigationBarItem(
                selected = selectedTab == NutriTab.GOALS,
                onClick = { onSelectTab(NutriTab.GOALS) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == NutriTab.GOALS) {
                            Icons.Rounded.Tune
                        } else {
                            Icons.Outlined.Tune
                        },
                        contentDescription = stringResource(R.string.tab_goals)
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.tab_goals),
                        maxLines = 1
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("nav_tab_goals")
            )
        }
    }
}

@Composable
private fun HomeTabContent(
    dailyGoal: DailyGoal,
    todayTotals: DailyTotals,
    todayWaterGlasses: Int,
    recentScans: List<FoodAnalysisResult>,
    bannerMessage: String?,
    topInset: Dp,
    bottomInset: Dp,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onEditGoalClick: () -> Unit,
    onOpenRecentScan: (FoodAnalysisResult) -> Unit,
    onRemoveRecentScan: (String) -> Unit,
    onDismissBanner: () -> Unit
) {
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
                    bottomFadeHeight = 44.dp,
                    topInsetPadding = topInset,
                    bottomInsetPadding = bottomInset
                ),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = topInset + 16.dp,
                bottom = bottomInset + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "header") {
                BrandHeader()
            }

            if (!bannerMessage.isNullOrBlank()) {
                item(key = "banner") {
                    AnimatedVisibility(visible = true) {
                        InfoBannerCard(
                            message = bannerMessage,
                            onDismiss = onDismissBanner
                        )
                    }
                }
            }

            item(key = "hero") {
                HeroScannerCard(
                    onTakePhotoClick = onTakePhotoClick,
                    onPickGalleryClick = onPickGalleryClick
                )
            }

            item(key = "daily_goal_dashboard") {
                DailyGoalDashboardCard(
                    goal = dailyGoal,
                    totals = todayTotals,
                    waterGlasses = todayWaterGlasses,
                    isToday = true,
                    onEditGoalClick = onEditGoalClick
                )
            }

            if (recentScans.isNotEmpty()) {
                item(key = "recent_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.recent_scans_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.recent_scans_count, recentScans.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                items(recentScans, key = { "recent_${it.id}" }) { scan ->
                    RecentScanCard(
                        scan = scan,
                        onClick = { onOpenRecentScan(scan) },
                        onDelete = { onRemoveRecentScan(scan.id) }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Eco,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun InfoBannerCard(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_banner_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroScannerCard(
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit
) {
    val semantic = LocalNutriSemanticColors.current

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                semantic.heroCanopyStart,
                                semantic.heroCanopyEnd
                            )
                        )
                    )
                    .drawBehind {
                        // Soft ambient botanical gradient rings (no raster image, no reticle)
                        val orbCenter = Offset(size.width * 0.88f, size.height * 0.22f)
                        drawCircle(
                            color = semantic.heroAccentPrimary.copy(alpha = 0.10f),
                            radius = size.minDimension * 0.62f,
                            center = orbCenter
                        )
                        drawCircle(
                            color = semantic.heroAccentWarm.copy(alpha = 0.12f),
                            radius = size.minDimension * 0.34f,
                            center = orbCenter
                        )
                        drawCircle(
                            color = semantic.heroAccentPrimary.copy(alpha = 0.16f),
                            radius = size.minDimension * 0.48f,
                            center = orbCenter,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                    .padding(horizontal = 22.dp, vertical = 24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hero_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onTakePhotoClick,
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 52.dp)
                        .testTag("take_photo_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = stringResource(R.string.cd_camera_icon),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_take_photo),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                FilledTonalButton(
                    onClick = onPickGalleryClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("pick_gallery_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_gallery_icon),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_pick_gallery),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentScanCard(
    scan: FoodAnalysisResult,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbBitmap = remember(scan.id) { scan.photo.asImageBitmap() }
    val badgeColor = gradeColor(scan.nutriGrade)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("recent_scan_${scan.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                bitmap = thumbBitmap,
                contentDescription = scan.foodName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = scan.foodName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${scan.nutrition.caloriesKcal} kcal",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = scan.healthVerdict,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier.size(36.dp),
                shape = RoundedCornerShape(12.dp),
                color = badgeColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = scan.nutriGrade.letter,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_scan_${scan.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_scan),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
