package com.uit.vocabbuilder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = Purple,
    onPrimary = Color.White,
    primaryContainer = PurpleSoft,
    onPrimaryContainer = Purple,
    secondary = Pink,
    onSecondary = Color.White,
    secondaryContainer = PinkSoft,
    onSecondaryContainer = PinkDeep,
    tertiary = GreenDeep,
    onTertiary = Color.White,
    tertiaryContainer = GreenSoft,
    onTertiaryContainer = GreenDeep,
    background = Color(0xFFF1EAFF),
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = CardTint,
    onSurfaceVariant = Muted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = CardTint,
    outline = Color(0xFFD9D1EE),
    outlineVariant = Line,
    error = Red,
    onError = Color.White,
    errorContainer = RedSoft,
    onErrorContainer = Red,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFB4A2FF),
    onPrimary = InkDark,
    primaryContainer = PurpleSoftDark,
    onPrimaryContainer = Color(0xFFDCD3FF),
    secondary = Pink,
    onSecondary = InkDark,
    secondaryContainer = PinkSoftDark,
    onSecondaryContainer = Color(0xFFFFC7DF),
    tertiary = Color(0xFF6FD8A4),
    onTertiary = InkDark,
    tertiaryContainer = GreenSoftDark,
    onTertiaryContainer = Color(0xFFA9EECB),
    background = InkDark,
    onBackground = Color(0xFFF1EEFF),
    surface = SurfaceDark,
    onSurface = Color(0xFFF1EEFF),
    surfaceVariant = CardTintDark,
    onSurfaceVariant = Color(0xFFAFA8CC),
    surfaceContainerLowest = SurfaceDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceDark,
    surfaceContainerHighest = CardTintDark,
    outline = Color(0xFF4A4370),
    outlineVariant = Color(0xFF353055),
    error = Color(0xFFFF8A8D),
    errorContainer = Color(0xFF5C2326),
    onErrorContainer = Color(0xFFFFC9CA),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Nền gradient của toàn app (xem [com.uit.vocabbuilder.ui.common.GradientBackground]). */
val LocalBackgroundBrush = staticCompositionLocalOf { LightBackground }

/**
 * Theme của app: bảng màu pastel tím - hồng cố định (không lấy màu hệ thống) để app giống
 * thiết kế trên mọi máy, font Nunito, góc bo lớn.
 */
@Composable
fun VocabBuilderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val background: Brush = if (darkTheme) DarkBackground else LightBackground
    CompositionLocalProvider(LocalBackgroundBrush provides background) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
