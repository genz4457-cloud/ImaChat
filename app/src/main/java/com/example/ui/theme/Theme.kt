package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.model.FontScaleOption
import com.example.core.model.ThemeMode
import com.example.core.util.SpecialDayResolver

val LocalIsNewYearSnowTheme = staticCompositionLocalOf { false }

private val ImaChatLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueContainer,
    onPrimaryContainer = DeepNavy,
    secondary = Turquoise,
    onSecondary = DeepNavy,
    secondaryContainer = TurquoiseContainer,
    onSecondaryContainer = DeepNavy,
    tertiary = PurpleAccent,
    onTertiary = Color.White,
    tertiaryContainer = PurpleContainer,
    onTertiaryContainer = DeepNavy,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color(0xFFF5F7FA),
    surfaceContainerLow = Color(0xFFEDF1F6),
    surfaceContainer = Color(0xFFE5EAF2),
    surfaceContainerHigh = Color(0xFFDDE3EC),
    surfaceContainerHighest = Color(0xFFD5DCE7),
    outline = Color(0xFFC4CFDE),
    outlineVariant = Color(0xFFD4DDE9),
    error = ErrorRed,
    onError = Color(0xFFF7F9FC)
)

private val ImaChatDarkColorScheme = darkColorScheme(
    primary = PrimaryBlueDarkMode,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueContainerDark,
    onPrimaryContainer = Color(0xFFDCEBFF),
    secondary = TurquoiseDarkMode,
    onSecondary = DarkBackground,
    secondaryContainer = TurquoiseContainerDark,
    onSecondaryContainer = Color(0xFFD6FAF8),
    tertiary = PurpleAccentDarkMode,
    onTertiary = Color.White,
    tertiaryContainer = PurpleContainerDark,
    onTertiaryContainer = Color(0xFFECE4FF),
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = Color(0xFF161D28),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = Color(0xFF38475E),
    outlineVariant = Color(0xFF283446),
    error = ErrorRedDark,
    onError = DarkBackground
)

private val ImaChatNewYearSnowLightColorScheme = lightColorScheme(
    primary = SnowIcePrimaryLight,
    onPrimary = Color.White,
    primaryContainer = SnowIceContainerLight,
    onPrimaryContainer = Color(0xFF0B2545),
    secondary = SnowFrostCyanLight,
    onSecondary = Color.White,
    secondaryContainer = SnowFrostContainerLight,
    onSecondaryContainer = Color(0xFF0B2E4E),
    tertiary = PrimaryBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEAF6FF),
    onTertiaryContainer = Color(0xFF0F2C4C),
    background = SnowMistLight,
    onBackground = Color(0xFF0F2238),
    surface = SnowSurfaceLight,
    onSurface = Color(0xFF0F2238),
    surfaceVariant = SnowSurfaceVariantLight,
    onSurfaceVariant = Color(0xFF47607A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F9FE),
    surfaceContainer = Color(0xFFEBF4FC),
    surfaceContainerHigh = Color(0xFFE1EDF9),
    surfaceContainerHighest = Color(0xFFD7E6F5),
    outline = Color(0xFFBBD2E8),
    outlineVariant = Color(0xFFD3E4F3),
    error = ErrorRed,
    onError = Color(0xFFF7F9FC)
)

private val ImaChatNewYearSnowDarkColorScheme = darkColorScheme(
    primary = SnowIcePrimaryDark,
    onPrimary = Color(0xFF071E36),
    primaryContainer = SnowIceContainerDark,
    onPrimaryContainer = Color(0xFFDDF1FF),
    secondary = SnowFrostCyanDark,
    onSecondary = Color(0xFF06232D),
    secondaryContainer = SnowFrostContainerDark,
    onSecondaryContainer = Color(0xFFD5FAFF),
    tertiary = Color(0xFFBAE6FD),
    onTertiary = Color(0xFF082238),
    tertiaryContainer = Color(0xFF1D3E5E),
    onTertiaryContainer = Color(0xFFE4F4FF),
    background = SnowNightDark,
    onBackground = Color(0xFFF0F7FF),
    surface = SnowNightSurfaceDark,
    onSurface = Color(0xFFF0F7FF),
    surfaceVariant = SnowNightSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFB5CDE6),
    surfaceContainerLowest = Color(0xFF08101C),
    surfaceContainerLow = Color(0xFF0F1B2C),
    surfaceContainer = SnowNightSurfaceDark,
    surfaceContainerHigh = SnowNightSurfaceElevatedDark,
    surfaceContainerHighest = SnowNightSurfaceHighestDark,
    outline = Color(0xFF36547A),
    outlineVariant = Color(0xFF253C59),
    error = ErrorRedDark,
    onError = SnowNightDark
)

val ImaChatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ImaChatTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    fontScaleOption: FontScaleOption = FontScaleOption.MEDIUM,
    isNewYearSnowTheme: Boolean = remember(SpecialDayResolver.todayKey()) {
        SpecialDayResolver.isTodayNewYearSnowTheme()
    },
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val scaleMultiplier = when (fontScaleOption) {
        FontScaleOption.SMALL -> 0.90f
        FontScaleOption.MEDIUM -> 1.0f
        FontScaleOption.LARGE -> 1.14f
    }

    val colorScheme = when {
        isNewYearSnowTheme && darkTheme -> ImaChatNewYearSnowDarkColorScheme
        isNewYearSnowTheme -> ImaChatNewYearSnowLightColorScheme
        darkTheme -> ImaChatDarkColorScheme
        else -> ImaChatLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalIsNewYearSnowTheme provides isNewYearSnowTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildImaChatTypography(scaleMultiplier),
            shapes = ImaChatShapes,
            content = content
        )
    }
}
