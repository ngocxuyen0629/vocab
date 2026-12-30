package com.uit.vocabbuilder.ui.navigation

import com.uit.vocabbuilder.ui.quiz.QuizMode
import com.uit.vocabbuilder.ui.quiz.QuizModeScreen
import com.uit.vocabbuilder.ui.quiz.TypingQuizScreen
import com.uit.vocabbuilder.ui.quiz.TypingQuizViewModel
import com.uit.vocabbuilder.ui.quiz.MatchingQuizScreen
import com.uit.vocabbuilder.ui.quiz.MatchingQuizViewModel
import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.settings.SettingsRepository
import com.uit.vocabbuilder.ui.settings.BackupViewModel
import com.uit.vocabbuilder.ui.settings.SettingsScreen
import com.uit.vocabbuilder.ui.settings.SettingsViewModel
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.backup.BackupRepository
import com.uit.vocabbuilder.domain.repository.DeckRepository
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.PhraseRepository
import com.uit.vocabbuilder.domain.repository.ProgressRepository
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.repository.SearchHistoryRepository
import com.uit.vocabbuilder.domain.repository.TranslationRepository
import com.uit.vocabbuilder.domain.repository.WordSuggestionRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.ui.common.factory
import com.uit.vocabbuilder.ui.detail.WordDetailScreen
import com.uit.vocabbuilder.ui.detail.WordDetailViewModel
import com.uit.vocabbuilder.ui.flashcard.FlashcardScreen
import com.uit.vocabbuilder.ui.flashcard.FlashcardViewModel
import com.uit.vocabbuilder.ui.quiz.QuizScreen
import com.uit.vocabbuilder.ui.quiz.QuizViewModel
import com.uit.vocabbuilder.ui.saved.SavedScreen
import com.uit.vocabbuilder.ui.saved.SavedWordsViewModel
import com.uit.vocabbuilder.ui.search.SearchScreen
import com.uit.vocabbuilder.ui.search.SearchViewModel
import com.uit.vocabbuilder.ui.statistics.QuizSessionScreen
import com.uit.vocabbuilder.ui.statistics.QuizSessionViewModel
import com.uit.vocabbuilder.ui.statistics.StatisticsScreen
import com.uit.vocabbuilder.ui.statistics.StatisticsViewModel

@Composable
fun AppNavigation(
    navController: NavHostController,
    // Hàm thay vì giá trị: chỉ tạo repository khi mở màn Chi tiết (xem VocabApp.dictionaryRepository).
    dictionaryRepository: () -> DictionaryRepository,
    translationRepository: () -> TranslationRepository,
    savedWordRepository: SavedWordRepository,
    searchHistoryRepository: SearchHistoryRepository,
    suggestionRepository: WordSuggestionRepository,
    phraseRepository: PhraseRepository,
    studyStreak: StudyStreak,
    quizRepository: QuizRepository,
    deckRepository: DeckRepository,
    backupRepository: BackupRepository,
    progressRepository: ProgressRepository,
    speaker: Speaker,
    settingsRepository: SettingsRepository,
    onReminderChanged: (AppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Search.route,
        modifier = modifier
    ) {
        composable(Screen.Search.route) { entry ->
            SearchScreen(
                vm = viewModel(factory = factory { SearchViewModel(searchHistoryRepository, suggestionRepository, studyStreak) }),
                onOpenWord = { word ->
                    if (entry.isResumed()) navController.navigate(Routes.wordDetail(word))
                },
                onOpenSettings = { if (entry.isResumed()) navController.navigate(Routes.SETTINGS) },
                onOpenTab = { route -> if (entry.isResumed()) navController.navigateToTab(route) },
            )
        }
        composable(Routes.SETTINGS) { entry ->
            SettingsScreen(
                vm = viewModel(factory = factory { SettingsViewModel(settingsRepository, onReminderChanged) }),
                backupVm = viewModel(factory = factory { BackupViewModel(backupRepository) }),
                speaker = speaker,
                onBack = { if (entry.isResumed()) navController.popBackStack() },
            )
        }
        composable(
            route = Routes.WORD_DETAIL,
            arguments = listOf(navArgument(Routes.WORD_ARG) { type = NavType.StringType }),
        ) { entry ->
            val text = entry.arguments?.getString(Routes.WORD_ARG).orEmpty()
            WordDetailScreen(
                vm = viewModel(factory = factory {
                    WordDetailViewModel(
                        text, dictionaryRepository(), savedWordRepository, searchHistoryRepository, translationRepository(), phraseRepository,
                    )
                }),
                speaker = speaker,
                onBack = { if (entry.isResumed()) navController.popBackStack() },
            )
        }
        composable(Screen.Saved.route) { entry ->
            // Chỉ chuyển tab khi màn đang hiện, giống chỗ mở Chi tiết (bấm nhanh 2 lần không chồng màn).
            fun goTo(route: String) {
                if (entry.isResumed()) navController.navigateToTab(route)
            }
            SavedScreen(
                vm = viewModel(factory = factory { SavedWordsViewModel(savedWordRepository, deckRepository) }),
                speaker = speaker,
                onOpenWord = { word -> if (entry.isResumed()) navController.navigate(Routes.wordDetail(word)) },
                onStudyFlashcard = { goTo(Screen.Flashcard.route) },
                onStudyQuiz = { goTo(Screen.Quiz.route) },
                onSearchWords = { goTo(Screen.Search.route) },
            )
        }
        composable(Screen.Flashcard.route) { entry ->
            FlashcardScreen(
                vm = viewModel(factory = factory { FlashcardViewModel(savedWordRepository, studyStreak, deckRepository.decks) }),
                speaker = speaker,
                onSearchWords = { if (entry.isResumed()) navController.navigateToTab(Screen.Search.route) },
            )
        }
        composable(Screen.Quiz.route) { entry ->
            QuizModeScreen(onOpen = { mode -> if (entry.isResumed()) navController.navigate(Routes.quizPlay(mode)) })
        }
        composable(
            route = Routes.QUIZ_PLAY,
            arguments = listOf(navArgument(Routes.MODE_ARG) { type = NavType.StringType }),
        ) { entry ->
            val mode = QuizMode.valueOf(entry.arguments?.getString(Routes.MODE_ARG) ?: QuizMode.CHOICE.name)
            val onBack: () -> Unit = { if (entry.isResumed()) navController.popBackStack() }
            // Bỏ màn làm bài trước khi đổi tab, để quay lại tab Trắc nghiệm là thấy màn chọn chế độ.
            val onSearchWords: () -> Unit = {
                if (entry.isResumed()) {
                    navController.popBackStack()
                    navController.navigateToTab(Screen.Search.route)
                }
            }
            when (mode) {
                QuizMode.CHOICE -> QuizScreen(
                    vm = viewModel(factory = factory { QuizViewModel(savedWordRepository, quizRepository, streak = studyStreak) }),
                    speaker = speaker,
                    onSearchWords = onSearchWords,
                    onBack = onBack,
                )
                QuizMode.FILL_BLANK, QuizMode.LISTENING -> TypingQuizScreen(
                    mode = mode,
                    vm = viewModel(factory = factory { TypingQuizViewModel(mode, savedWordRepository, quizRepository, studyStreak) }),
                    speaker = speaker,
                    onBack = onBack,
                    onSearchWords = onSearchWords,
                )
                QuizMode.MATCHING -> MatchingQuizScreen(
                    vm = viewModel(factory = factory { MatchingQuizViewModel(savedWordRepository, quizRepository, studyStreak) }),
                    onBack = onBack,
                    onSearchWords = onSearchWords,
                )
            }
        }
        composable(Screen.Statistics.route) { entry ->
            StatisticsScreen(
                vm = viewModel(factory = factory {
                    StatisticsViewModel(savedWordRepository, quizRepository, progressRepository, studyStreak)
                }),
                onOpenSession = { id -> if (entry.isResumed()) navController.navigate(Routes.quizSession(id)) },
                onStartQuiz = { if (entry.isResumed()) navController.navigateToTab(Screen.Quiz.route) },
            )
        }
        composable(
            route = Routes.QUIZ_SESSION,
            arguments = listOf(navArgument(Routes.SESSION_ARG) { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong(Routes.SESSION_ARG) ?: 0L
            QuizSessionScreen(
                vm = viewModel(factory = factory { QuizSessionViewModel(id, quizRepository) }),
                onBack = { if (entry.isResumed()) navController.popBackStack() },
            )
        }
    }
}

/**
 * Chỉ điều hướng khi màn đang hiển thị. Bấm nhanh 2 lần thì lần sau rơi vào lúc màn đang
 * chuyển (không còn RESUMED) nên bị bỏ qua: tránh mở 2 màn Chi tiết, hoặc pop luôn màn
 * Tra từ làm NavHost trống.
 */
private fun NavBackStackEntry.isResumed() = lifecycle.currentState == Lifecycle.State.RESUMED
