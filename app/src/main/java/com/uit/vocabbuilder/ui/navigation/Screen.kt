package com.uit.vocabbuilder.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Style
import androidx.compose.ui.graphics.vector.ImageVector

enum class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    Home("home", "Trang chủ", Icons.Default.Home),
    Vocabulary("vocabulary", "Từ vựng", Icons.Default.Book),
    Flashcard("flashcard", "Flashcard", Icons.Default.Style),
    Quiz("quiz", "Trắc nghiệm", Icons.Default.Quiz),
    Statistics("statistics", "Thống kê", Icons.Default.BarChart)
}
