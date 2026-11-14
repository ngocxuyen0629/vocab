package com.uit.vocabbuilder.ui.navigation

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Icon không có trong material-icons-core. Chép vector từ Material Icons
 * thay vì kéo cả material-icons-extended (hàng nghìn icon) vào APK.
 */
internal object AppIcons {
    val BarChart: ImageVector by lazy {
        materialIcon(name = "Filled.BarChart") {
            materialPath {
                moveTo(5.0f, 9.2f)
                horizontalLineToRelative(3.0f)
                verticalLineTo(19.0f)
                horizontalLineTo(5.0f)
                close()
                moveTo(10.6f, 5.0f)
                horizontalLineToRelative(2.8f)
                verticalLineToRelative(14.0f)
                horizontalLineToRelative(-2.8f)
                close()
                moveTo(16.2f, 13.0f)
                horizontalLineTo(19.0f)
                verticalLineToRelative(6.0f)
                horizontalLineToRelative(-2.8f)
                close()
            }
        }
    }
}
