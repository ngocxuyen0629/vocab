package com.uit.vocabbuilder.ui.welcome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.ui.common.GradientBackground
import com.uit.vocabbuilder.ui.common.GradientButton
import com.uit.vocabbuilder.ui.common.softShadow
import com.uit.vocabbuilder.ui.theme.BrandGradient
import com.uit.vocabbuilder.ui.theme.Orange
import com.uit.vocabbuilder.ui.theme.Pink
import com.uit.vocabbuilder.ui.theme.Purple
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

/**
 * Màn 01 · Chào mừng (Figma 2:2), chỉ hiện lần đầu mở app.
 * [onStart] vào màn Tra từ; [onContinue] cho người đã có từ đi thẳng tới Sổ từ.
 */
@Composable
fun WelcomeScreen(onStart: () -> Unit, onContinue: () -> Unit) {
    GradientBackground(Modifier.fillMaxSize()) {
        Blobs()
        // Cuộn được trên máy thấp; heightIn(min) + SpaceBetween để khối nút luôn nằm cuối màn.
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(24.dp))
                Hero()
                Actions(onStart, onContinue)
            }
        }
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun Hero() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val halo = RoundedCornerShape(48.dp)
        Box(
            Modifier
                .size(196.dp)
                .softShadow(halo, elevation = 20.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), halo),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.ic_logo), contentDescription = null, Modifier.size(120.dp))
        }
        Spacer(Modifier.height(28.dp))
        Text(
            stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.displaySmall.copy(brush = BrandGradient),
            fontWeight = FontWeight.Black,
            fontSize = 38.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.welcome_tagline),
            style = MaterialTheme.typography.titleLarge,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Actions(onStart: () -> Unit, onContinue: () -> Unit) {
    Column(Modifier.padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GradientButton(
            text = stringResource(R.string.welcome_start),
            onClick = onStart,
            showArrow = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = onContinue, modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                        append(stringResource(R.string.welcome_has_words))
                    }
                    append(" ")
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)) {
                        append(stringResource(R.string.welcome_continue))
                    }
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** Các đốm màu mờ trang trí phía sau. */
@Composable
private fun Blobs() {
    Canvas(Modifier.fillMaxSize()) {
        fun blob(color: Color, x: Float, y: Float, r: Float) {
            val center = Offset(size.width * x, size.height * y)
            val radius = size.width * r
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent), center, radius), radius, center)
        }
        blob(Purple, 0.02f, 0.28f, 0.55f)
        blob(Pink, 0.95f, 0.1f, 0.45f)
        blob(Orange, 0.95f, 0.8f, 0.55f)
        blob(Purple, 0.0f, 0.82f, 0.35f)
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun WelcomeScreenPreview() {
    VocabBuilderTheme { WelcomeScreen(onStart = {}, onContinue = {}) }
}
