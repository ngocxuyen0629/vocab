package com.uit.vocabbuilder.ui.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.ui.common.PillButton
import com.uit.vocabbuilder.ui.common.screenEdges
import com.uit.vocabbuilder.ui.theme.Forest
import com.uit.vocabbuilder.ui.theme.Leaf
import com.uit.vocabbuilder.ui.theme.Sky
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max

/** Xanh lá sáng cho chữ nhấn trên nền xanh rừng. */
private val LinkGreen = Color(0xFF7BE04F)

/**
 * Màn Chào mừng khi mở app: linh vật Mầm đứng trên bục giữa cảnh đồi, mép mây nhiều lớp dẫn xuống
 * nền xanh rừng có lời giới thiệu, nút "Bắt đầu học" và lối vào sổ từ.
 */
@Composable
fun WelcomeScreen(onStart: () -> Unit, onContinue: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Forest)) {
        // Màn thấp (xoay ngang) thì cảnh giữ tối thiểu 320dp và cả màn cuộn được.
        val sceneHeight = max(maxHeight * 0.6f, 320.dp)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Hero(Modifier.fillMaxWidth().height(sceneHeight))
            Column(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.screenEdges)
                    .padding(horizontal = 28.dp)
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.welcome_headline),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.welcome_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                VocabBuilderTheme(darkTheme = false) {
                    PillButton(
                        text = stringResource(R.string.welcome_start),
                        onClick = onStart,
                        height = 60.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                val question = stringResource(R.string.welcome_has_words)
                val action = stringResource(R.string.welcome_continue)
                Text(
                    buildAnnotatedString {
                        append("$question ")
                        withStyle(SpanStyle(color = LinkGreen, fontWeight = FontWeight.ExtraBold)) { append(action) }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onContinue)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
    }
}

/** Phần tranh: cảnh nền, bục vàng, linh vật, các huy hiệu bay quanh và mép mây. */
@Composable
private fun Hero(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Scenery(Modifier.matchParentSize())
        Image(
            painterResource(R.drawable.ic_mascot),
            contentDescription = null,
            Modifier.offset(y = (-16).dp).size(190.dp),
        )
        Badge(Icons.Default.PlayArrow, Color(0xFF8B5CF6), x = (-140).dp, y = (-48).dp, size = 58.dp)
        Badge(Icons.Default.Star, Color(0xFFE9549B), x = (-112).dp, y = 36.dp)
        Badge(Icons.Default.Favorite, Color(0xFFF2803A), x = (-78).dp, y = (-122).dp, size = 48.dp)
        Badge(Icons.Default.Check, Color(0xFFF0AE12), x = 86.dp, y = (-118).dp)
        Badge(Icons.Default.Notifications, Color(0xFF2F8FE8), x = 116.dp, y = 30.dp, size = 56.dp)
        Badge("A", Color(0xFF14B89A), x = 144.dp, y = (-46).dp)
    }
}

@Composable
private fun Badge(icon: ImageVector, color: Color, x: Dp, y: Dp, size: Dp = 52.dp) {
    BadgeCircle(color, x, y, size) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
private fun Badge(letter: String, color: Color, x: Dp, y: Dp, size: Dp = 52.dp) {
    BadgeCircle(color, x, y, size) {
        Text(letter, color = Color.White, style = MaterialTheme.typography.headlineSmall)
    }
}

/** Huy hiệu tròn viền trắng, đặt lệch [x], [y] so với giữa cảnh. Chỉ để trang trí. */
@Composable
private fun BadgeCircle(color: Color, x: Dp, y: Dp, size: Dp, content: @Composable () -> Unit) {
    Box(
        Modifier
            .offset(x, y)
            .size(size)
            .shadow(6.dp, CircleShape)
            .background(Color.White.copy(alpha = 0.85f), CircleShape)
            .padding(3.dp)
            .background(color, CircleShape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Trời, mây, đồi, lối đi, bục đứng và ba lớp mép mây (lớp cuối cùng màu với chân màn). */
@Composable
private fun Scenery(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val unit = 1.dp.toPx()
        drawRect(Brush.verticalGradient(listOf(Sky, Color(0xFFF6FCE4)), endY = h * 0.6f))
        listOf(Offset(w * 0.14f, h * 0.17f), Offset(w * 0.84f, h * 0.12f), Offset(w * 0.55f, h * 0.24f)).forEach { c ->
            val r = w * 0.065f
            val cloud = Color.White.copy(alpha = 0.85f)
            drawCircle(cloud, r, c)
            drawCircle(cloud, r * 0.7f, c + Offset(-r, r * 0.3f))
            drawCircle(cloud, r * 0.75f, c + Offset(r, r * 0.25f))
        }
        // Hàng cây ở chân trời.
        listOf(0.02f, 0.1f, 0.19f, 0.83f, 0.91f, 0.99f).forEachIndexed { i, x ->
            val color = if (i % 2 == 0) Color(0xFF5FA82C) else Color(0xFF7FC235)
            drawCircle(color, w * (0.07f - (i % 3) * 0.008f), Offset(w * x, h * 0.55f))
        }
        fun hill(color: Color, left: Float, mid: Float, right: Float) {
            val path = Path().apply {
                moveTo(0f, h * left)
                quadraticTo(w * 0.25f, h * (left - 0.06f), w * 0.5f, h * mid)
                quadraticTo(w * 0.75f, h * (mid + 0.05f), w, h * right)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path, color)
        }
        hill(Color(0xFFB5E157), 0.6f, 0.59f, 0.56f)
        hill(Color(0xFF8FD13F), 0.7f, 0.68f, 0.7f)

        fun oval(color: Color, cx: Float, cy: Float, rx: Float, ry: Float) =
            drawOval(color, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))
        // Đá lát lối đi.
        listOf(0.5f to 0.73f, 0.4f to 0.77f, 0.52f to 0.8f, 0.63f to 0.76f, 0.3f to 0.74f).forEach { (x, y) ->
            oval(Color(0xFFFFF0A8), w * x, h * y, 20 * unit, 6 * unit)
        }
        // Bục vàng dưới chân linh vật (ảnh 190dp đặt lệch lên 16dp nên chân ở khoảng +69dp).
        val top = h / 2 + 70 * unit
        oval(Color(0xFFE59A0C), w / 2, top + 16 * unit, 92 * unit, 24 * unit)
        drawRect(Color(0xFFE59A0C), Offset(w / 2 - 92 * unit, top), Size(184 * unit, 16 * unit))
        oval(Color(0xFFFFCB2E), w / 2, top, 92 * unit, 24 * unit)

        // Mép mây: các múi tròn, võng xuống ở giữa.
        fun scallop(color: Color, drop: Float) {
            val xs = listOf(0f, 0.17f, 0.34f, 0.5f, 0.66f, 0.83f, 1f)
            val ys = listOf(0.79f, 0.83f, 0.87f, 0.91f, 0.87f, 0.83f, 0.79f)
            val path = Path().apply {
                moveTo(0f, h * (ys[0] + drop))
                for (i in 1 until xs.size) {
                    quadraticTo(
                        w * (xs[i - 1] + xs[i]) / 2,
                        h * (maxOf(ys[i - 1], ys[i]) + drop + 0.035f),
                        w * xs[i],
                        h * (ys[i] + drop),
                    )
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path, color)
        }
        scallop(Color(0xFF4C7A33), 0f)
        scallop(Color(0xFF335A22), 0.035f)
        scallop(Forest, 0.07f)
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun WelcomePreview() {
    VocabBuilderTheme { WelcomeScreen(onStart = {}, onContinue = {}) }
}
