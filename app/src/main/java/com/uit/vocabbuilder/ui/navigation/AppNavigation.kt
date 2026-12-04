package com.uit.vocabbuilder.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.data.repository.WordRepository
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.repository.SearchHistoryRepository
import com.uit.vocabbuilder.tts.TtsManager
import com.uit.vocabbuilder.ui.common.factory
import com.uit.vocabbuilder.ui.detail.WordDetailScreen
import com.uit.vocabbuilder.ui.detail.WordDetailViewModel
import com.uit.vocabbuilder.ui.flashcard.FlashcardScreen
import com.uit.vocabbuilder.ui.flashcard.FlashcardViewModel
import com.uit.vocabbuilder.ui.quiz.QuizScreen
import com.uit.vocabbuilder.ui.quiz.QuizViewModel
import com.uit.vocabbuilder.ui.saved.SavedScreen
import com.uit.vocabbuilder.ui.saved.SavedViewModel
import com.uit.vocabbuilder.ui.saved.SavedWordsViewModel
import com.uit.vocabbuilder.ui.search.SearchScreen
import com.uit.vocabbuilder.ui.search.SearchViewModel
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun AppNavigation(
    navController: NavHostController,
    // Hàm thay vì giá trị: chỉ tạo repository khi mở màn Chi tiết (xem VocabApp.dictionaryRepository).
    dictionaryRepository: () -> DictionaryRepository,
    savedWordRepository: SavedWordRepository,
    searchHistoryRepository: SearchHistoryRepository,
    quizRepository: QuizRepository,
    // Thẻ lật / Trắc nghiệm còn dùng repository cũ; chuyển sang SavedWordRepository.studyWords/distractors ở S4.
    repository: WordRepository,
    tts: TtsManager,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Search.route,
        modifier = modifier
    ) {
        composable(Screen.Search.route) { entry ->
            SearchScreen(
                vm = viewModel(factory = factory { SearchViewModel(searchHistoryRepository) }),
                onOpenWord = { word ->
                    if (entry.isResumed()) navController.navigate(Routes.wordDetail(word))
                },
            )
        }
        composable(
            route = Routes.WORD_DETAIL,
            arguments = listOf(navArgument(Routes.WORD_ARG) { type = NavType.StringType }),
        ) { entry ->
            val text = entry.arguments?.getString(Routes.WORD_ARG).orEmpty()
            WordDetailScreen(
                vm = viewModel(factory = factory {
                    WordDetailViewModel(text, dictionaryRepository(), savedWordRepository, searchHistoryRepository)
                }),
                speaker = tts,
                onBack = { if (entry.isResumed()) navController.popBackStack() },
            )
        }
        composable(Screen.Saved.route) { entry ->
            // Chỉ chuyển tab khi màn đang hiện, giống chỗ mở Chi tiết (bấm nhanh 2 lần không chồng màn).
            fun goTo(route: String) {
                if (entry.isResumed()) navController.navigateToTab(route)
            }
            SavedScreen(
                vm = viewModel(factory = factory { SavedWordsViewModel(savedWordRepository) }),
                speaker = tts,
                onOpenWord = { word -> if (entry.isResumed()) navController.navigate(Routes.wordDetail(word)) },
                onStudyFlashcard = { goTo(Screen.Flashcard.route) },
                onStudyQuiz = { goTo(Screen.Quiz.route) },
                onSearchWords = { goTo(Screen.Search.route) },
            )
        }
        composable(Screen.Flashcard.route) { entry ->
            FlashcardScreen(
                vm = viewModel(factory = factory { FlashcardViewModel(savedWordRepository) }),
                speaker = tts,
                onSearchWords = { if (entry.isResumed()) navController.navigateToTab(Screen.Search.route) },
            )
        }
        composable(Screen.Quiz.route) { entry ->
            QuizScreen(
                vm = viewModel(factory = factory { QuizViewModel(savedWordRepository, quizRepository) }),
                speaker = tts,
                onSearchWords = { if (entry.isResumed()) navController.navigateToTab(Screen.Search.route) },
            )
        }
        composable(Screen.Statistics.route) {
            // Chưa có màn hình thống kê thật, tạm hiển thị placeholder.
            PlaceholderScreen(text = stringResource(R.string.placeholder_statistics))
        }
    }
}

/**
 * Chỉ điều hướng khi màn đang hiển thị. Bấm nhanh 2 lần thì lần sau rơi vào lúc màn đang
 * chuyển (không còn RESUMED) nên bị bỏ qua: tránh mở 2 màn Chi tiết, hoặc pop luôn màn
 * Tra từ làm NavHost trống.
 */
private fun NavBackStackEntry.isResumed() = lifecycle.currentState == Lifecycle.State.RESUMED

@Composable
private fun PlaceholderScreen(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.headlineMedium
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PlaceholderScreenPreview() {
    VocabBuilderTheme {
        PlaceholderScreen(text = stringResource(R.string.placeholder_statistics))
    }
}
