package com.uit.vocabbuilder

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.uit.vocabbuilder.reminder.NotificationPermission
import com.uit.vocabbuilder.ui.navigation.AppNavigation
import com.uit.vocabbuilder.ui.navigation.BottomNavigationBar
import com.uit.vocabbuilder.ui.common.GradientBackground
import com.uit.vocabbuilder.ui.navigation.Screen
import com.uit.vocabbuilder.ui.navigation.navigateToTab
import com.uit.vocabbuilder.ui.welcome.WelcomePrefs
import com.uit.vocabbuilder.ui.welcome.WelcomeScreen
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as VocabApp
        val welcome = WelcomePrefs(this)
        setContent {
            VocabBuilderTheme {
                // null = đang kiểm tra (prefs + sổ từ, chạy nền); chỉ vẽ nền trong lúc chờ.
                var showWelcome by rememberSaveable { mutableStateOf<Boolean?>(null) }
                LaunchedEffect(Unit) {
                    if (showWelcome == null) showWelcome = welcome.shouldShow(app.savedWordRepository)
                }
                // Xin quyền thông báo (Android 13+) một lần, sau khi qua màn Chào mừng.
                val askNotifications =
                    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                LaunchedEffect(showWelcome) {
                    if (showWelcome == false && NotificationPermission.shouldAsk(this@MainActivity)) {
                        NotificationPermission.markAsked(this@MainActivity)
                        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                // Tab mở ngay sau màn Chào mừng; null = tab mặc định (Tra từ).
                var startTab by rememberSaveable { mutableStateOf<String?>(null) }
                when (showWelcome) {
                    null -> GradientBackground(Modifier.fillMaxSize()) {}
                    true -> WelcomeScreen(
                        onStart = {
                            welcome.markDone()
                            showWelcome = false
                        },
                        onContinue = {
                            welcome.markDone()
                            startTab = Screen.Saved.route
                            showWelcome = false
                        },
                    )
                    false -> MainContent(app, startTab, onStartTabOpened = { startTab = null })
                }
            }
        }
    }
}

@Composable
private fun MainContent(app: VocabApp, startTab: String?, onStartTabOpened: () -> Unit) {
    val navController = rememberNavController()
    LaunchedEffect(Unit) {
        // "Tiếp tục học" ở màn Chào mừng: mở thẳng tab Sổ từ.
        startTab?.let { navController.navigateToTab(it) }
        onStartTabOpened()
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    // Chỉ hiện bottom bar ở các tab chính; màn con (Chi tiết từ) có nút quay lại riêng.
    val route = backStackEntry?.destination?.route
    val showBottomBar = route == null || Screen.entries.any { it.route == route }
    GradientBackground(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) BottomNavigationBar(navController = navController)
            }
        ) { innerPadding ->
            AppNavigation(
                navController = navController,
                dictionaryRepository = { app.dictionaryRepository },
                savedWordRepository = app.savedWordRepository,
                searchHistoryRepository = app.searchHistoryRepository,
                suggestionRepository = app.suggestionRepository,
                studyStreak = app.studyStreak,
                quizRepository = app.quizRepository,
                tts = app.tts,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
