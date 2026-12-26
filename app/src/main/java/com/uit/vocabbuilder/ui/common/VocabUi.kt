package com.uit.vocabbuilder.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.ui.theme.LocalBackgroundColor
import com.uit.vocabbuilder.ui.theme.LocalHeaderColor
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

/** Nền phẳng của app; đặt dưới cùng để các màn (nền trong suốt) nằm trên. */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    // Không có Surface bọc ngoài nên phải tự đặt màu chữ; thiếu thì chữ không ghi màu sẽ đen cả ở bản tối.
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(modifier.background(LocalBackgroundColor.current), content = content)
    }
}

/**
 * Phần mép màn mà khung app phải chừa: thanh điều hướng ở dưới, và hai bên khi xoay ngang (thanh 3 nút, camera).
 * Phía trên do [KitHeader] tự lo.
 */
val WindowInsets.Companion.screenEdges: WindowInsets
    @Composable get() = navigationBars.only(WindowInsetsSides.Bottom).union(safeDrawing.only(WindowInsetsSides.Horizontal))

/** Bóng xám rất nhẹ (không bóng màu) cho thẻ / nút nổi. */
fun Modifier.softShadow(shape: Shape, elevation: Dp = 4.dp): Modifier =
    shadow(elevation, shape, clip = false, ambientColor = Color(0x14000000), spotColor = Color(0x1F000000))

/** Thẻ trắng viền mảnh; [onClick] null thì thẻ không bấm được. */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Nút bo tròn như UI kit: đặc (màu chính, chữ trắng) hoặc [outlined] (viền màu chính, nền trắng).
 * Chữ in hoa giãn chữ; [icon] đặt trước chữ; [showArrow] thêm mũi tên ở cuối (nút "Bắt đầu").
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlined: Boolean = false,
    height: Dp = 52.dp,
    icon: ImageVector? = null,
    showArrow: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    val primary = MaterialTheme.colorScheme.primary
    val content = if (outlined) primary else MaterialTheme.colorScheme.onPrimary
    Box(
        modifier
            .heightIn(min = height)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .then(
                if (outlined) {
                    Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .border(2.dp, primary, shape)
                } else {
                    Modifier.background(primary)
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            // Màn hẹp / chữ lớn: nhãn xuống 2 dòng (nút cao lên) thay vì bị cắt.
            Text(
                text.uppercase(),
                color = content,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (height >= 52.dp) 15.sp else 13.sp,
                letterSpacing = 0.8.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (showArrow) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * Thanh đầu màu đặc có viền sóng ở dưới (UI kit). Vẽ cả phần dưới thanh trạng thái.
 * [title] in hoa giãn chữ, [subtitle] nhỏ bên dưới, [onBack] hiện nút quay lại; [content] thay cho
 * tiêu đề khi màn cần phần đầu riêng (vd. từ + nút loa ở Chi tiết từ).
 * [compact] cho màn thấp (xoay ngang, đang mở bàn phím): tiêu đề nằm cùng hàng nút quay lại, bỏ viền sóng.
 */
@Composable
fun KitHeader(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backDescription: String? = null,
    compact: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val header = LocalHeaderColor.current
    val below = LocalBackgroundColor.current
    Column(
        modifier
            .fillMaxWidth()
            .background(header)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, backDescription, tint = Color.White)
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            if (compact && title != null) {
                HeaderTitle(title, Modifier.weight(1f))
                // Bù chỗ nút quay lại để tiêu đề vẫn ở giữa.
                if (onBack != null) Spacer(Modifier.width(48.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }
            actions()
        }
        if (compact) return@Column
        if (content != null) {
            Column(Modifier.padding(horizontal = 20.dp), content = content)
        } else if (title != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HeaderTitle(title)
                if (subtitle != null) {
                    Text(
                        subtitle.uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Box(
                    Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth(0.6f)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.35f)),
                )
            }
        }
        Wave(below, Modifier.fillMaxWidth().height(40.dp))
    }
}

@Composable
private fun HeaderTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title.uppercase(),
        color = Color.White,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        letterSpacing = 2.sp,
        textAlign = TextAlign.Center,
        modifier = modifier.semantics { heading() },
    )
}

/** Hai lớp sóng: lớp trắng mờ phía sau, lớp màu nền phía trước nối liền với phần thân màn. */
@Composable
private fun Wave(fill: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val back = Path().apply {
            moveTo(0f, h * 0.45f)
            cubicTo(w * 0.18f, h * 0.05f, w * 0.38f, h * 0.85f, w * 0.58f, h * 0.45f)
            cubicTo(w * 0.75f, h * 0.12f, w * 0.9f, h * 0.2f, w, h * 0.35f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        val front = Path().apply {
            moveTo(0f, h * 0.7f)
            cubicTo(w * 0.22f, h * 0.3f, w * 0.42f, h * 1.05f, w * 0.64f, h * 0.62f)
            cubicTo(w * 0.8f, h * 0.35f, w * 0.92f, h * 0.5f, w, h * 0.6f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(back, Color.White.copy(alpha = 0.28f))
        drawPath(front, fill)
    }
}

/** Nhãn nhỏ in hoa giãn chữ phía trên một nhóm (vd. "TRA GẦN ĐÂY"). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        letterSpacing = 1.2.sp,
        modifier = modifier.semantics { heading() },
    )
}

/** Nút tròn chỉ có icon, nền nhạt (loa / sửa / xóa / quay lại). */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    container: Color = MaterialTheme.colorScheme.surfaceVariant,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
) {
    // Giữ vòng tròn [size] nhưng vùng bấm tối thiểu 48dp (khuyến nghị accessibility).
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .background(container)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Nhãn bo tròn nhỏ (từ loại, "40 từ", "Đã biết"...). */
@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    icon: ImageVector? = null,
) {
    Row(
        modifier
            .background(container, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, color = content, style = MaterialTheme.typography.labelMedium)
    }
}

/** Vòng xoay giữa màn khi đang tải; TalkBack đọc "Đang tải". */
@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.loading)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = label })
    }
}

/** Trạng thái trống / lỗi: icon trong vòng tròn màu nhạt, tiêu đề, mô tả, nút hành động. */
@Composable
fun MessageState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    Column(
        modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(88.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(20.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        action()
    }
}

@Preview
@Composable
private fun ComponentsPreview() {
    VocabBuilderTheme {
        AppBackground {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                KitHeader(title = "Tra từ", subtitle = "Từ điển Anh – Anh")
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillButton("Thẻ lật", onClick = {}, modifier = Modifier.width(300.dp))
                    PillButton("Trắc nghiệm", onClick = {}, outlined = true, modifier = Modifier.width(300.dp))
                    SoftCard { Text("Thẻ trắng"); Pill("adjective") }
                }
            }
        }
    }
}
