package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class NutriSemanticColors(
    val gradeA: Color,
    val gradeB: Color,
    val gradeC: Color,
    val gradeD: Color,
    val gradeE: Color,
    val onGradeA: Color,
    val onGradeB: Color,
    val onGradeC: Color,
    val onGradeD: Color,
    val onGradeE: Color,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val water: Color,
    val onWater: Color,
    val waterSurface: Color,
    val onWaterSurface: Color,
    val positiveSurface: Color,
    val onPositiveSurface: Color,
    val cautionSurface: Color,
    val onCautionSurface: Color,
    val heroScrimStart: Color,
    val heroScrimEnd: Color,
    val heroCanopyStart: Color,
    val heroCanopyEnd: Color,
    val heroAccentPrimary: Color,
    val heroAccentWarm: Color
)

private val LightSemanticColors = NutriSemanticColors(
    gradeA = GradeAGreen,
    gradeB = GradeBLime,
    gradeC = GradeCAmber,
    gradeD = GradeDOrange,
    gradeE = GradeERed,
    onGradeA = OnGradeALight,
    onGradeB = OnGradeBLight,
    onGradeC = OnGradeCLight,
    onGradeD = OnGradeDLight,
    onGradeE = OnGradeELight,
    protein = ProteinTealLight,
    carbs = CarbsAmberLight,
    fat = FatRoseLight,
    water = WaterBlueLight,
    onWater = OnWaterLight,
    waterSurface = WaterSurfaceLight,
    onWaterSurface = OnWaterSurfaceLight,
    positiveSurface = Color(0xFFE3F2EA),
    onPositiveSurface = Color(0xFF0E3D26),
    cautionSurface = Color(0xFFFFEFE3),
    onCautionSurface = Color(0xFF5A2506),
    heroScrimStart = Color(0xCC122B21),
    heroScrimEnd = Color(0x33122B21),
    heroCanopyStart = HeroCanopyStartLight,
    heroCanopyEnd = HeroCanopyEndLight,
    heroAccentPrimary = HeroHighlightMint,
    heroAccentWarm = HeroHighlightApricot
)

private val DarkSemanticColors = NutriSemanticColors(
    gradeA = GradeAGreenDark,
    gradeB = GradeBLimeDark,
    gradeC = GradeCAmberDark,
    gradeD = GradeDOrangeDark,
    gradeE = GradeERedDark,
    onGradeA = OnGradeADark,
    onGradeB = OnGradeBDark,
    onGradeC = OnGradeCDark,
    onGradeD = OnGradeDDark,
    onGradeE = OnGradeEDark,
    protein = ProteinTealDark,
    carbs = CarbsAmberDark,
    fat = FatRoseDark,
    water = WaterBlueDark,
    onWater = OnWaterDark,
    waterSurface = WaterSurfaceDark,
    onWaterSurface = OnWaterSurfaceDark,
    positiveSurface = Color(0xFF143525),
    onPositiveSurface = Color(0xFFBDECD2),
    cautionSurface = Color(0xFF3E2212),
    onCautionSurface = Color(0xFFFFD8BD),
    heroScrimStart = Color(0xDD0B1712),
    heroScrimEnd = Color(0x4D0B1712),
    heroCanopyStart = HeroCanopyStartDark,
    heroCanopyEnd = HeroCanopyEndDark,
    heroAccentPrimary = HeroHighlightMint,
    heroAccentWarm = HeroHighlightApricot
)

val LocalNutriSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = OnForestPrimary,
    primaryContainer = SagePrimaryContainer,
    onPrimaryContainer = OnSagePrimaryContainer,
    secondary = TerracottaSecondary,
    onSecondary = OnTerracottaSecondary,
    secondaryContainer = ApricotSecondaryContainer,
    onSecondaryContainer = OnApricotSecondaryContainer,
    tertiary = OliveTertiary,
    onTertiary = OnOliveTertiary,
    tertiaryContainer = OliveTertiaryContainer,
    onTertiaryContainer = OnOliveTertiaryContainer,
    background = AlabasterBackground,
    onBackground = CharcoalOnBackground,
    surface = WarmSurface,
    onSurface = CharcoalOnBackground,
    surfaceVariant = WarmSurfaceContainer,
    onSurfaceVariant = OnSurfaceMuted,
    surfaceContainerLowest = WarmSurfaceContainerLowest,
    surfaceContainerLow = WarmSurfaceContainerLow,
    surfaceContainer = WarmSurfaceContainer,
    surfaceContainerHigh = WarmSurfaceContainerHigh,
    surfaceContainerHighest = WarmSurfaceContainerHighest,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = OnMintPrimaryDark,
    primaryContainer = ForestPrimaryContainerDark,
    onPrimaryContainer = OnForestPrimaryContainerDark,
    secondary = PeachSecondaryDark,
    onSecondary = OnPeachSecondaryDark,
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = OnTerracottaContainerDark,
    tertiary = MossTertiaryDark,
    onTertiary = OnMossTertiaryDark,
    tertiaryContainer = MossContainerDark,
    onTertiaryContainer = OnMossContainerDark,
    background = SlateDarkBackground,
    onBackground = CreamOnDarkBackground,
    surface = SlateDarkBackground,
    onSurface = CreamOnDarkBackground,
    surfaceVariant = SlateDarkSurfaceContainer,
    onSurfaceVariant = OnSurfaceMutedDark,
    surfaceContainerLowest = SlateDarkSurfaceContainerLowest,
    surfaceContainerLow = SlateDarkSurfaceContainerLow,
    surfaceContainer = SlateDarkSurfaceContainer,
    surfaceContainerHigh = SlateDarkSurfaceContainerHigh,
    surfaceContainerHighest = SlateDarkSurfaceContainerHighest,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val NutriScattoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun NutriScattoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalNutriSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NutriScattoTypography,
            shapes = NutriScattoShapes,
            content = content
        )
    }
}
