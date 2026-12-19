package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldVibrantDark,
    onPrimary = Color(0xFF042611),
    primaryContainer = Color(0xFF123821),
    onPrimaryContainer = Color(0xFF86EFAC),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF042333),
    secondaryContainer = Color(0xFF1E2B38),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = CheerCoral,
    onTertiary = Color(0xFF2D0D02),
    background = IosGroupedBgDark,
    onBackground = IosTextPrimaryDark,
    surface = IosCardDark,
    onSurface = IosTextPrimaryDark,
    surfaceVariant = IosFillDark,
    onSurfaceVariant = IosTextSecondaryDark,
    outline = IosSeparatorDark,
    error = CalorieOver,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = AlpineEmerald,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F5EE),
    onPrimaryContainer = AlpineEmeraldDark,
    secondary = Color(0xFF0A84FF),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5F1FF),
    onSecondaryContainer = Color(0xFF003B73),
    tertiary = CheerCoral,
    onTertiary = Color.White,
    background = IosGroupedBgLight,
    onBackground = IosTextPrimaryLight,
    surface = IosCardLight,
    onSurface = IosTextPrimaryLight,
    surfaceVariant = IosFillLight,
    onSurfaceVariant = IosTextSecondaryLight,
    outline = IosSeparatorLight,
    error = CalorieOver,
    onError = Color.White
)

val GabelwurfShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun GabelwurfTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = GabelwurfShapes,
        content = content
    )
}
