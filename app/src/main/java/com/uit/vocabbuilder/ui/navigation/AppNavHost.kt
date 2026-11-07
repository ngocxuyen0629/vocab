package com.uit.vocabbuilder.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.uit.vocabbuilder.data.repository.WordRepository
import com.uit.vocabbuilder.tts.TtsManager
import com.uit.vocabbuilder.ui.common.factory
import com.uit.vocabbuilder.ui.flashcard.FlashcardScreen
import com.uit.vocabbuilder.ui.quiz.QuizScreen
import com.uit.vocabbuilder.ui.saved.SavedScreen
import com.uit.vocabbuilder.ui.saved.SavedViewModel
import com.uit.vocabbuilder.ui.search.SearchScreen
import com.uit.vocabbuilder.ui.search.SearchViewModel

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Search("search", "Tra từ", Icons.Default.Search),
    Saved("saved", "Đã lưu", Icons.Default.Favorite),
    Flashcard("flashcard", "Thẻ lật", Icons.Default.Star),
    Quiz("quiz", "Trắc nghiệm", Icons.Default.Check),
}

@Composable
fun AppNavHost(repository: WordRepository, tts: TtsManager) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(bottomBar = {
        NavigationBar {
            Tab.entries.forEach { tab ->
                NavigationBarItem(
                    selected = current == tab.route,
                    onClick = {
                        nav.navigate(tab.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                    label = { Text(tab.label) },
                )
            }
        }
    }) { padding ->
        NavHost(nav, startDestination = Tab.Search.route, modifier = Modifier.padding(padding)) {
            composable(Tab.Search.route) {
                SearchScreen(viewModel(factory = factory { SearchViewModel(repository) }), tts)
            }
            composable(Tab.Saved.route) {
                SavedScreen(viewModel(factory = factory { SavedViewModel(repository) }), tts)
            }
            composable(Tab.Flashcard.route) {
                FlashcardScreen(viewModel(factory = factory { SavedViewModel(repository) }), tts)
            }
            composable(Tab.Quiz.route) {
                QuizScreen(viewModel(factory = factory { SavedViewModel(repository) }))
            }
        }
    }
}
