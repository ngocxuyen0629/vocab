package com.uit.vocabbuilder.ui.theme

import com.uit.vocabbuilder.domain.settings.ThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val LightColorScheme = lightColorScheme(
    primary = BluePrimary,
    onPrimary = Color.White,
    primaryContainer = BlueSoft,
    onPrimaryContainer = BlueDark,
    secondary = Heart,
    onSecondary = Color.White,
    secondaryContainer = BlueSoft,
    onSecondaryContainer = BlueDark,
    tertiary = GreenDeep,
    onTertiary = Color.White,
    tertiaryContainer = GreenSoft,
    onTertiaryContainer = GreenDeep,
    background = LightBackground,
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
    outline = Color(0xFFC5CED8),
    outlineVariant = Line,
    error = Red,
    onError = Color.White,
    errorContainer = RedSoft,
    onErrorContainer = Red,
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF5DB8F0),
    onPrimary = InkDark,
    primaryContainer = BlueSoftDark,
    onPrimaryContainer = Color(0xFFCDE9FA),
    secondary = Color(0xFFF07AA2),
    onSecondary = InkDark,
    secondaryContainer = BlueSoftDark,
    onSecondaryContainer = Color(0xFFCDE9FA),
    tertiary = Color(0xFF6FD3A0),
    onTertiary = InkDark,
    tertiaryContainer = GreenSoftDark,
    onTertiaryContainer = Color(0xFFA9EECB),
    background = InkDark,
    onBackground = Color(0xFFE8EEF4),
    surface = SurfaceDark,
    onSurface = Color(0xFFE8EEF4),
    surfaceVariant = CardTintDark,
    onSurfaceVariant = Color(0xFFA3B1BF),
    surfaceContainerLowest = SurfaceDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceDark,
    surfaceContainerHighest = CardTintDark,
    outline = Color(0xFF3D4D5E),
    outlineVariant = Color(0xFF2C3A48),
    error = Color(0xFFFF8A8D),
    errorContainer = Color(0xFF5C2326),
    onErrorContainer = Color(0xFFFFC9CA),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/** Nền của toàn app và màu thanh đầu (xem [com.uit.vocabbuilder.ui.common.AppBackground], [com.uit.vocabbuilder.ui.common.KitHeader]). */
val LocalBackgroundColor = staticCompositionLocalOf { LightBackground }
val LocalHeaderColor = staticCompositionLocalOf { Blue }

/** Có dùng bản tối không, theo lựa chọn ở màn Cài đặt. */
@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Theme của app: bảng màu xanh đặc cố định (không lấy màu hệ thống) để app giống thiết kế trên
 * mọi máy, font Nunito, góc bo vừa phải.
 */
@Composable
fun VocabBuilderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalBackgroundColor provides if (darkTheme) InkDark else LightBackground,
        LocalHeaderColor provides if (darkTheme) HeaderDark else Blue,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
