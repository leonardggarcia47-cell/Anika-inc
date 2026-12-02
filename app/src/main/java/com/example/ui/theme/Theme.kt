package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AnikaBrandColors(
    val emerald: Color,
    val onEmerald: Color,
    val emeraldContainer: Color,
    val cyan: Color,
    val onCyan: Color,
    val cyanContainer: Color,
    val violet: Color,
    val onViolet: Color,
    val violetContainer: Color,
    val amber: Color,
    val onAmber: Color,
    val amberContainer: Color,
    val cardBorder: Color,
    val heroScrimTop: Color,
    val heroScrimBottom: Color,
)

private val DarkBrandColors = AnikaBrandColors(
    emerald = ActiveEmerald,
    onEmerald = Color(0xFF022C22),
    emeraldContainer = ActiveEmeraldContainer,
    cyan = ResonanceCyan,
    onCyan = Color(0xFF042030),
    cyanContainer = ResonanceCyanContainer,
    violet = HarmonicViolet,
    onViolet = Color(0xFF2E1065),
    violetContainer = HarmonicVioletContainer,
    amber = GoldAmber,
    onAmber = Color(0xFF2E1A04),
    amberContainer = GoldAmberContainer,
    cardBorder = SubtleBorderDark,
    heroScrimTop = Color(0x66050811),
    heroScrimBottom = Color(0xF80C1222),
)

private val LightBrandColors = AnikaBrandColors(
    emerald = ActiveEmeraldLight,
    onEmerald = Color.White,
    emeraldContainer = ActiveEmeraldContainerLight,
    cyan = ResonanceTealLight,
    onCyan = Color.White,
    cyanContainer = ResonanceTealContainerLight,
    violet = HarmonicVioletLight,
    onViolet = Color.White,
    violetContainer = HarmonicVioletContainerLight,
    amber = GoldAmberLight,
    onAmber = Color.White,
    amberContainer = GoldAmberContainerLight,
    cardBorder = SubtleBorderLight,
    heroScrimTop = Color(0x330F172A),
    heroScrimBottom = Color(0xF5FFFFFF),
)

val LocalAnikaBrandColors = staticCompositionLocalOf { DarkBrandColors }

private val AnikaDarkColorScheme = darkColorScheme(
    primary = BaseCobalt,
    onPrimary = Color.White,
    primaryContainer = BaseCobaltContainer,
    onPrimaryContainer = Color(0xFFEFF6FF),
    secondary = ResonanceCyan,
    onSecondary = Color(0xFF042030),
    secondaryContainer = ResonanceCyanContainer,
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = HarmonicViolet,
    onTertiary = Color(0xFF2E1065),
    tertiaryContainer = HarmonicVioletContainer,
    onTertiaryContainer = Color(0xFFF5F3FF),
    background = VoidObsidian,
    onBackground = TextPrimaryDark,
    surface = DeepSlate,
    onSurface = TextPrimaryDark,
    surfaceVariant = ElevatedCardDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = DeepSlate,
    surfaceContainer = ElevatedCardDark,
    surfaceContainerHigh = HighestSurfaceDark,
    surfaceContainerHighest = Color(0xFF29385E),
    outline = SubtleBorderDark,
    outlineVariant = Color(0xFF334269),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
)

private val AnikaLightColorScheme = lightColorScheme(
    primary = BaseCobaltLight,
    onPrimary = Color.White,
    primaryContainer = BaseCobaltContainerLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = ResonanceTealLight,
    onSecondary = Color.White,
    secondaryContainer = ResonanceTealContainerLight,
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = HarmonicVioletLight,
    onTertiary = Color.White,
    tertiaryContainer = HarmonicVioletContainerLight,
    onTertiaryContainer = Color(0xFF4C1D95),
    background = StudioAlabaster,
    onBackground = TextPrimaryLight,
    surface = CrispSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SoftSlateLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = CrispSurfaceLight,
    surfaceContainerLow = StudioAlabaster,
    surfaceContainer = CrispSurfaceLight,
    surfaceContainerHigh = SoftSlateLight,
    surfaceContainerHighest = ElevatedLight,
    outline = SubtleBorderLight,
    outlineVariant = Color(0xFFCBD5E1),
    error = CrimsonRoseLight,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

val AnikaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AnikaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) AnikaDarkColorScheme else AnikaLightColorScheme
    val brandColors = if (darkTheme) DarkBrandColors else LightBrandColors

    CompositionLocalProvider(LocalAnikaBrandColors provides brandColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AnikaTypography,
            shapes = AnikaShapes,
            content = content,
        )
    }
}
