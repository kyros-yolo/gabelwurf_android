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
    primary = AquaCyan,
    onPrimary = AquaOnAccent,
    primaryContainer = AquaContainerDark,
    onPrimaryContainer = AquaOnContainerDark,
    secondary = AquaMint,
    onSecondary = AquaOnAccent,
    secondaryContainer = Color(0xFF1B3633),
    onSecondaryContainer = Color(0xFFA7F7E1),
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
    primary = AquaDeepTeal,
    onPrimary = Color.White,
    primaryContainer = AquaContainerLight,
    onPrimaryContainer = AquaOnContainerLight,
    secondary = AquaDeepMint,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F7F2),
    onSecondaryContainer = Color(0xFF044D40),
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
