package com.uit.vocabbuilder.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.uit.vocabbuilder.R

/** Route của các đích điều hướng, gom một chỗ để tránh gõ nhầm string literal. */
object Routes {
    const val SEARCH = "search"
    const val SAVED = "saved"
    const val FLASHCARD = "flashcard"
    const val QUIZ = "quiz"
    const val STATISTICS = "statistics"
}

/** Các tab trên bottom navigation, theo đúng thứ tự hiển thị. */
enum class Screen(
    val route: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector
) {
    Search(Routes.SEARCH, R.string.nav_search, Icons.Default.Search),
    Saved(Routes.SAVED, R.string.nav_saved, Icons.Default.Favorite),
    Flashcard(Routes.FLASHCARD, R.string.nav_flashcard, Icons.Default.Star),
    Quiz(Routes.QUIZ, R.string.nav_quiz, Icons.Default.Check),
    Statistics(Routes.STATISTICS, R.string.nav_statistics, AppIcons.BarChart)
}
