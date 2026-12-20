package com.uit.vocabbuilder.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uit.vocabbuilder.ui.theme.BrandGradient
import com.uit.vocabbuilder.ui.theme.LocalBackgroundBrush
import com.uit.vocabbuilder.ui.theme.Purple
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import com.uit.vocabbuilder.ui.theme.WarmGradient

/** Nền gradient pastel của app; đặt dưới cùng để các màn (nền trong suốt) nằm trên. */
@Composable
fun GradientBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.background(LocalBackgroundBrush.current), content = content)
}

/** Bóng mềm màu tím dưới thẻ / nút như thiết kế. */
fun Modifier.softShadow(shape: Shape, elevation: Dp = 12.dp): Modifier =
    shadow(elevation, shape, clip = false, ambientColor = Purple.copy(alpha = 0.12f), spotColor = Purple.copy(alpha = 0.22f))

/** Thẻ trắng bo 24 có bóng tím mềm; [onClick] null thì thẻ không bấm được. */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Surface(
        modifier = modifier.softShadow(shape),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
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
 * Nút chính nền gradient, chữ trắng. [showArrow] thêm vòng tròn trắng có mũi tên ở cuối
 * (nút "Bắt đầu"); [icon] đặt trước chữ (nút học trong Sổ từ).
 */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brush: Brush = BrandGradient,
    height: Dp = 56.dp,
    icon: ImageVector? = null,
    showArrow: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .heightIn(min = height)
            .alpha(if (enabled) 1f else 0.45f)
            .softShadow(shape, elevation = if (enabled) 10.dp else 0.dp)
            .clip(shape)
            .background(brush)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (showArrow) Arrangement.SpaceBetween else Arrangement.Center,
            modifier = Modifier.padding(
                start = if (showArrow) 24.dp else 12.dp,
                end = if (showArrow) 8.dp else 12.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
            }
            // Màn hẹp / chữ lớn: nhãn xuống 2 dòng (nút cao lên) thay vì bị cắt "Trắc ngh…".
            Text(
                text,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = if (height >= 56.dp) 17.sp else 15.sp,
                style = MaterialTheme.typography.labelLarge,
                maxLines = if (showArrow) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = if (showArrow) Modifier.weight(1f) else Modifier,
            )
            if (showArrow) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Purple)
                }
            }
        }
    }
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
            .background(container, RoundedCornerShape(50))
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

/** Trạng thái trống / lỗi: icon trong vòng tròn pastel, tiêu đề, mô tả, nút hành động. */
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
        GradientBackground {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GradientButton("Bắt đầu", onClick = {}, showArrow = true, modifier = Modifier.width(300.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientButton("Thẻ lật", onClick = {}, height = 48.dp, modifier = Modifier.width(140.dp))
                    GradientButton("Trắc nghiệm", onClick = {}, height = 48.dp, brush = WarmGradient, modifier = Modifier.width(140.dp))
                }
                SoftCard { Text("Thẻ trắng"); Pill("adjective") }
            }
        }
    }
}
