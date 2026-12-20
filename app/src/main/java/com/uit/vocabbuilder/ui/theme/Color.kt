package com.uit.vocabbuilder.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Bảng màu theo thiết kế Figma (pastel tím - hồng - cam).
val Purple = Color(0xFF7C5CFC)
val Pink = Color(0xFFF472B6)
val Orange = Color(0xFFFB923C)
val Ink = Color(0xFF231F3D)
val Muted = Color(0xFF8A84A8)
val Line = Color(0xFFECE6F7)
val CardTint = Color(0xFFF7F4FF)
val Red = Color(0xFFE5484D)
val RedSoft = Color(0xFFFFE5E6)

// Ô pastel (nền / chữ).
val PurpleSoft = Color(0xFFEDE7FF)
val PinkSoft = Color(0xFFFFE4EF)
val PinkDeep = Color(0xFFE84A92)
val YellowSoft = Color(0xFFFFF3C4)
val YellowDeep = Color(0xFFD99A00)
val GreenSoft = Color(0xFFDDF7E8)
val GreenDeep = Color(0xFF22A06B)

// Bản tối: giữ màu nhấn, hạ độ sáng nền.
val InkDark = Color(0xFF15122A)
val SurfaceDark = Color(0xFF221D3A)
val CardTintDark = Color(0xFF2C2648)
val PurpleSoftDark = Color(0xFF3A2F73)
val PinkSoftDark = Color(0xFF5A2A45)
val GreenSoftDark = Color(0xFF1D4A36)

/** Nút / điểm nhấn chính: tím -> hồng. */
val BrandGradient = Brush.linearGradient(listOf(Purple, Pink))

/** Nút phụ ấm: hồng -> cam. */
val WarmGradient = Brush.linearGradient(listOf(Pink, Orange))

internal val LightBackground = Brush.verticalGradient(
    0f to Color(0xFFF1EAFF),
    0.55f to Color(0xFFFFF0F7),
    1f to Color(0xFFFFF4EA),
)

internal val DarkBackground = Brush.verticalGradient(
    0f to Color(0xFF1A1533),
    0.55f to Color(0xFF1E1527),
    1f to Color(0xFF201812),
)
