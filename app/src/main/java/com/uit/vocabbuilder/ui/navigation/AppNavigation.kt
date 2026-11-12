package com.uit.vocabbuilder.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun AppNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            PlaceholderScreen(title = "Màn hình Trang chủ (Home)")
        }
        composable(Screen.Vocabulary.route) {
            PlaceholderScreen(title = "Màn hình Từ vựng (Vocabulary)")
        }
        composable(Screen.Flashcard.route) {
            PlaceholderScreen(title = "Màn hình Flashcard")
        }
        composable(Screen.Quiz.route) {
            PlaceholderScreen(title = "Màn hình Trắc nghiệm (Quiz)")
        }
        composable(Screen.Statistics.route) {
            PlaceholderScreen(title = "Màn hình Thống kê (Statistics)")
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AppNavigationPreview() {
    VocabBuilderTheme {
        AppNavigation(navController = rememberNavController())
    }
}

