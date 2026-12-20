package com.uit.vocabbuilder.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.uit.vocabbuilder.R

// Nunito (SIL OFL, res/font/nunito.ttf) là font biến thiên: một file cho mọi độ đậm.
// Android 7.x không đọc được trục wght nên sẽ dùng độ đậm mặc định + đậm giả lập.
@OptIn(ExperimentalTextApi::class)
private fun nunito(weight: FontWeight) =
    Font(R.font.nunito, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

val Nunito = FontFamily(
    nunito(FontWeight.Normal),
    nunito(FontWeight.Medium),
    nunito(FontWeight.SemiBold),
    nunito(FontWeight.Bold),
    nunito(FontWeight.ExtraBold),
    nunito(FontWeight.Black),
)

/** Phiên âm IPA: Nunito thiếu một số ký tự IPA nên dùng font hệ thống cho đồng đều. */
val PhoneticStyle = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium)

private val base = Typography()

private fun TextStyle.nunito(weight: FontWeight) = copy(fontFamily = Nunito, fontWeight = weight)

val AppTypography = Typography(
    displayLarge = base.displayLarge.nunito(FontWeight.Black),
    displayMedium = base.displayMedium.nunito(FontWeight.Black),
    displaySmall = base.displaySmall.nunito(FontWeight.ExtraBold),
    headlineLarge = base.headlineLarge.nunito(FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.nunito(FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.nunito(FontWeight.ExtraBold),
    titleLarge = base.titleLarge.nunito(FontWeight.ExtraBold),
    titleMedium = base.titleMedium.nunito(FontWeight.Bold),
    titleSmall = base.titleSmall.nunito(FontWeight.Bold),
    bodyLarge = base.bodyLarge.copy(fontSize = 15.sp).nunito(FontWeight.SemiBold),
    bodyMedium = base.bodyMedium.nunito(FontWeight.Medium),
    bodySmall = base.bodySmall.nunito(FontWeight.Medium),
    labelLarge = base.labelLarge.nunito(FontWeight.Bold),
    labelMedium = base.labelMedium.nunito(FontWeight.Bold),
    labelSmall = base.labelSmall.nunito(FontWeight.Bold),
)
