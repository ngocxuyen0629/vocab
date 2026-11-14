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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.data.repository.WordRepository
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.tts.TtsManager
import com.uit.vocabbuilder.ui.common.factory
import com.uit.vocabbuilder.ui.detail.WordDetailScreen
import com.uit.vocabbuilder.ui.detail.WordDetailViewModel
import com.uit.vocabbuilder.ui.flashcard.FlashcardScreen
import com.uit.vocabbuilder.ui.quiz.QuizScreen
import com.uit.vocabbuilder.ui.saved.SavedScreen
import com.uit.vocabbuilder.ui.saved.SavedViewModel
import com.uit.vocabbuilder.ui.search.SearchScreen
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun AppNavigation(
    navController: NavHostController,
    dictionaryRepository: DictionaryRepository,
    savedWordRepository: SavedWordRepository,
    // Màn Đã lưu / Thẻ lật / Trắc nghiệm còn dùng repository cũ, chuyển sang domain ở Sprint 3-4.
    repository: WordRepository,
    tts: TtsManager,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Search.route,
        modifier = modifier
    ) {
        composable(Screen.Search.route) {
            SearchScreen(onOpenWord = { navController.navigate(Routes.wordDetail(it)) })
        }
        composable(
            route = Routes.WORD_DETAIL,
            arguments = listOf(navArgument(Routes.WORD_ARG) { type = NavType.StringType }),
        ) { entry ->
            val text = entry.arguments?.getString(Routes.WORD_ARG).orEmpty()
            WordDetailScreen(
                vm = viewModel(factory = factory {
                    WordDetailViewModel(text, dictionaryRepository, savedWordRepository)
                }),
                speaker = tts,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.Saved.route) {
            SavedScreen(viewModel(factory = factory { SavedViewModel(repository) }), tts)
        }
        composable(Screen.Flashcard.route) {
            FlashcardScreen(viewModel(factory = factory { SavedViewModel(repository) }), tts)
        }
        composable(Screen.Quiz.route) {
            QuizScreen(viewModel(factory = factory { SavedViewModel(repository) }))
        }
        composable(Screen.Statistics.route) {
            // Chưa có màn hình thống kê thật, tạm hiển thị placeholder.
            PlaceholderScreen(text = stringResource(R.string.placeholder_statistics))
        }
    }
}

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
