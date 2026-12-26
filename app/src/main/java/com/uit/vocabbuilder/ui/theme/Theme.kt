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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.domain.settings.ThemeMode

internal val LightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = BrandSoft,
    onPrimaryContainer = BrandDark,
    secondary = Heart,
    onSecondary = Color.White,
    secondaryContainer = BrandSoft,
    onSecondaryContainer = BrandDark,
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
    outline = Color(0xFFBDCDB0),
    outlineVariant = Line,
    error = Red,
    onError = Color.White,
    errorContainer = RedSoft,
    onErrorContainer = Red,
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF80D45A),
    onPrimary = InkDark,
    primaryContainer = BrandSoftDark,
    onPrimaryContainer = Color(0xFFD6F5C4),
    secondary = Color(0xFFF07AA2),
    onSecondary = InkDark,
    secondaryContainer = BrandSoftDark,
    onSecondaryContainer = Color(0xFFD6F5C4),
    tertiary = Color(0xFF6FD3A0),
    onTertiary = InkDark,
    tertiaryContainer = GreenSoftDark,
    onTertiaryContainer = Color(0xFFA9EECB),
    background = InkDark,
    onBackground = Color(0xFFEAF2E5),
    surface = SurfaceDark,
    onSurface = Color(0xFFEAF2E5),
    surfaceVariant = CardTintDark,
    onSurfaceVariant = Color(0xFFAABAA1),
    surfaceContainerLowest = SurfaceDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceDark,
    surfaceContainerHighest = CardTintDark,
    outline = Color(0xFF45593B),
    outlineVariant = Color(0xFF30422A),
    error = Color(0xFFFF8A8D),
    errorContainer = Color(0xFF5C2326),
    onErrorContainer = Color(0xFFFFC9CA),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Nền của toàn app và màu thanh đầu (xem [com.uit.vocabbuilder.ui.common.AppBackground], [com.uit.vocabbuilder.ui.common.KitHeader]). */
val LocalBackgroundColor = staticCompositionLocalOf { LightBackground }
val LocalHeaderColor = staticCompositionLocalOf { Sky }

/** Có dùng bản tối không, theo lựa chọn ở màn Cài đặt. */
@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Theme của app: bảng màu xanh lá cố định (không lấy màu hệ thống) để app giống thiết kế trên
 * mọi máy, font Nunito, góc bo tròn lớn.
 */
@Composable
fun VocabBuilderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalBackgroundColor provides if (darkTheme) InkDark else LightBackground,
        LocalHeaderColor provides if (darkTheme) HeaderDark else Sky,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
