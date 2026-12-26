package com.uit.vocabbuilder.ui.navigation

import com.uit.vocabbuilder.ui.quiz.QuizMode
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.ui.common.AppIcons

/** Route của các đích điều hướng, gom một chỗ để tránh gõ nhầm string literal. */
object Routes {
    const val SEARCH = "search"
    const val SAVED = "saved"
    const val FLASHCARD = "flashcard"
    const val QUIZ = "quiz"
    const val STATISTICS = "statistics"

    /** Màn con, mở từ nút bánh răng ở Tra từ; không phải tab. */
    const val SETTINGS = "settings"

    const val MODE_ARG = "mode"
    const val QUIZ_PLAY = "quizPlay/{$MODE_ARG}"

    /** Route làm bài ở một chế độ (xem [com.uit.vocabbuilder.ui.quiz.QuizMode]). */
    fun quizPlay(mode: QuizMode) = "quizPlay/${mode.name}"

    const val WORD_ARG = "text"
    const val WORD_DETAIL = "word/{$WORD_ARG}"

    /** Route mở màn Chi tiết của [text]; encode để từ có dấu cách / ký tự đặc biệt không vỡ route. */
    fun wordDetail(text: String) = "word/${Uri.encode(text)}"

    const val SESSION_ARG = "sessionId"
    const val QUIZ_SESSION = "quizSession/{$SESSION_ARG}"

    /** Route xem lại một bài trắc nghiệm đã làm. */
    fun quizSession(id: Long) = "quizSession/$id"
}

/** Các tab trên bottom navigation, theo đúng thứ tự hiển thị. */
enum class Screen(
    val route: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector
) {
    Search(Routes.SEARCH, R.string.nav_search, Icons.Default.Search),
    Saved(Routes.SAVED, R.string.nav_saved, AppIcons.Book),
    Flashcard(Routes.FLASHCARD, R.string.nav_flashcard, AppIcons.Layers),
    Quiz(Routes.QUIZ, R.string.nav_quiz, AppIcons.CheckBox),
    Statistics(Routes.STATISTICS, R.string.nav_statistics, AppIcons.BarChart)
}
