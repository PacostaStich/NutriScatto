package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.DiaryEntryEditDraft
import com.example.model.FoodAnalysisResult
import com.example.model.FoodLogEntry
import com.example.model.WeeklyCalendarState
import com.example.ui.components.CategoryPlaceholderBadge
import com.example.ui.components.NUTRI_FLOATING_PILL_CLEARANCE
import com.example.ui.components.NutriFrostedPillBottomBar
import com.example.ui.components.gradeColor
import com.example.ui.components.onGradeColor
import com.example.ui.components.verticalScrollEdgeFade
import com.example.ui.theme.MonoFontFamily
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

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
    weeklyCalendarState: WeeklyCalendarState,
    selectedDateKey: String,
    selectedDateTotals: DailyTotals,
    selectedDateWaterGlasses: Int,
    diaryEntries: List<FoodLogEntry>,
    recentScans: List<FoodAnalysisResult>,
    bannerMessage: String?,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onWriteMealClick: () -> Unit,
    onWriteDiaryMealClick: () -> Unit,
    onSaveGoal: (DailyGoal) -> Unit,
    onAddWaterGlass: () -> Unit,
    onRemoveWaterGlass: () -> Unit,
    onSelectDate: (String) -> Unit,
    onPrevWeekClick: () -> Unit,
    onNextWeekClick: () -> Unit,
    onJumpToTodayClick: () -> Unit,
    onUpdateDiaryEntry: (FoodLogEntry, DiaryEntryEditDraft) -> Unit,
    onRemoveDiaryEntry: (Long) -> Unit,
    onCopyDiaryEntryToToday: (FoodLogEntry) -> Unit = {},
    onOpenRecentScan: (FoodAnalysisResult) -> Unit,
    onRemoveRecentScan: (String) -> Unit,
    onDismissBanner: () -> Unit
) {
    val layoutDirection = LocalLayoutDirection.current
    val hazeState = remember { HazeState() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val contentBottomInset = innerPadding.calculateBottomPadding() + NUTRI_FLOATING_PILL_CLEARANCE

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .hazeSource(state = hazeState)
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
                                recentScans = recentScans,
                                bannerMessage = bannerMessage,
                                topInset = topInset,
                                bottomInset = contentBottomInset,
                                onTakePhotoClick = onTakePhotoClick,
                                onPickGalleryClick = onPickGalleryClick,
                                onWriteMealClick = onWriteMealClick,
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
                                bottomInset = contentBottomInset,
                                onEditGoalClick = { onSelectTab(NutriTab.GOALS) },
                                onAddWaterGlass = onAddWaterGlass,
                                onRemoveWaterGlass = onRemoveWaterGlass,
                                onSelectDate = onSelectDate,
                                onPrevWeekClick = onPrevWeekClick,
                                onNextWeekClick = onNextWeekClick,
                                onJumpToTodayClick = onJumpToTodayClick,
                                onWriteMealClick = onWriteDiaryMealClick,
                                onUpdateDiaryEntry = onUpdateDiaryEntry,
                                onRemoveDiaryEntry = onRemoveDiaryEntry,
                                onCopyDiaryEntryToToday = onCopyDiaryEntryToToday
                            )
                        }

                        NutriTab.GOALS -> {
                            GoalsTabContent(
                                currentGoal = dailyGoal,
                                topInset = topInset,
                                bottomInset = contentBottomInset,
                                onSaveGoal = onSaveGoal
                            )
                        }
                    }
                }
            }

            NutriFrostedPillBottomBar(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                hazeState = hazeState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun HomeTabContent(
    recentScans: List<FoodAnalysisResult>,
    bannerMessage: String?,
    topInset: Dp,
    bottomInset: Dp,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onWriteMealClick: () -> Unit,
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

            item(key = "actions") {
                HomeCaptureActions(
                    onTakePhotoClick = onTakePhotoClick,
                    onPickGalleryClick = onPickGalleryClick,
                    onWriteMealClick = onWriteMealClick
                )
            }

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
                    if (recentScans.isNotEmpty()) {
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
            }

            if (recentScans.isNotEmpty()) {
                items(recentScans, key = { "recent_${it.id}" }) { scan ->
                    RecentScanCard(
                        scan = scan,
                        onClick = { onOpenRecentScan(scan) },
                        onDelete = { onRemoveRecentScan(scan.id) }
                    )
                }
            } else {
                item(key = "recent_empty") {
                    EmptyRecentScansCard()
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
    Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxWidth()
    )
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
private fun HomeCaptureActions(
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onWriteMealClick: () -> Unit
) {
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onTakePhotoClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .testTag("take_photo_button"),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, primary.copy(alpha = 0.14f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                primaryContainer,
                                secondaryContainer.copy(alpha = 0.65f)
                            )
                        )
                    )
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    secondary.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.92f, size.height * 0.15f),
                                radius = size.width * 0.55f
                            ),
                            radius = size.width * 0.55f,
                            center = Offset(size.width * 0.92f, size.height * 0.15f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primary.copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.12f, size.height * 0.95f),
                                radius = size.width * 0.45f
                            ),
                            radius = size.width * 0.45f,
                            center = Offset(size.width * 0.12f, size.height * 0.95f)
                        )
                    }
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = stringResource(R.string.cd_camera_icon),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_take_photo),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.action_take_photo_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SecondaryCaptureTile(
                icon = Icons.Rounded.PhotoLibrary,
                iconContentDescription = stringResource(R.string.cd_gallery_icon),
                label = stringResource(R.string.action_pick_gallery_short),
                badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onPickGalleryClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pick_gallery_button")
            )
            SecondaryCaptureTile(
                icon = Icons.Rounded.EditNote,
                iconContentDescription = stringResource(R.string.cd_write_meal_icon),
                label = stringResource(R.string.action_write_meal_diary),
                badgeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onWriteMealClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("write_meal_button")
            )
        }
    }
}

@Composable
private fun SecondaryCaptureTile(
    icon: ImageVector,
    iconContentDescription: String,
    label: String,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 104.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = badgeContainerColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = iconContentDescription,
                        tint = badgeContentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyRecentScansCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_scans_empty_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.recent_scans_empty_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.recent_scans_empty_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
    val thumbBitmap = remember(scan.id) { scan.photo?.asImageBitmap() }
    val badgeColor = gradeColor(scan.nutriGrade)
    val onBadgeColor = onGradeColor(scan.nutriGrade)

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
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap,
                    contentDescription = scan.foodName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                CategoryPlaceholderBadge(
                    category = scan.category,
                    size = 64.dp,
                    cornerRadius = 16.dp
                )
            }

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
                Text(
                    text = "${scan.nutrition.caloriesKcal} kcal",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1
                )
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
                        color = onBadgeColor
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
