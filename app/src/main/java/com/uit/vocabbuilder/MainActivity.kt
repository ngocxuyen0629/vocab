package com.uit.vocabbuilder

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.repository.SearchHistoryRepository
import com.uit.vocabbuilder.domain.repository.WordSuggestionRepository
import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.settings.SettingsRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.reminder.NotificationPermission
import com.uit.vocabbuilder.reminder.ReminderScheduler
import com.uit.vocabbuilder.ui.common.AppBackground
import com.uit.vocabbuilder.ui.navigation.AppNavigation
import com.uit.vocabbuilder.ui.navigation.BottomNavigationBar
import com.uit.vocabbuilder.ui.common.AppBackground
import com.uit.vocabbuilder.ui.navigation.Routes
import com.uit.vocabbuilder.ui.navigation.Screen
import com.uit.vocabbuilder.ui.navigation.navigateToTab
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import com.uit.vocabbuilder.ui.theme.isDark
import com.uit.vocabbuilder.ui.welcome.WelcomePrefs
import com.uit.vocabbuilder.ui.welcome.WelcomeScreen

class MainActivity : ComponentActivity() {
    /** Từ cần mở ở màn Chi tiết (từ widget); null sau khi đã mở. */
    private var openWord by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Chỉ đọc khi mở mới: xoay màn hình thì activity dựng lại với cùng intent và không được mở lại từ cũ.
        if (savedInstanceState == null) openWord = wordFrom(intent)
        val app = application as VocabApp
        val welcome = WelcomePrefs(this)
        setContent {
            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle()
            val dark = settings.theme.isDark()
            SideEffect {
                // Nút điều hướng của hệ thống phải đọc được trên thanh tab trắng / tối của app.
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !dark
            }
            VocabBuilderTheme(darkTheme = dark) {
                // null = đang kiểm tra (prefs + sổ từ, chạy nền); chỉ vẽ nền trong lúc chờ.
                var showWelcome by rememberSaveable { mutableStateOf<Boolean?>(null) }
                LaunchedEffect(Unit) {
                    if (showWelcome == null) showWelcome = welcome.shouldShow(app.savedWordRepository)
                }
                // Xin quyền thông báo (Android 13+) một lần, sau khi qua màn Chào mừng.
                val askNotifications =
                    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                LaunchedEffect(showWelcome) {
                    if (showWelcome == false && settings.reminderEnabled &&
                        NotificationPermission.shouldAsk(this@MainActivity)
                    ) {
                        NotificationPermission.markAsked(this@MainActivity)
                        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                // Tab mở ngay sau màn Chào mừng; null = tab mặc định (Tra từ).
                var startTab by rememberSaveable { mutableStateOf<String?>(null) }
                when (showWelcome) {
                    null -> AppBackground(Modifier.fillMaxSize()) {}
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
                    false -> MainContent(
                        dictionaryRepository = { app.dictionaryRepository },
                        savedWordRepository = app.savedWordRepository,
                        searchHistoryRepository = app.searchHistoryRepository,
                        suggestionRepository = app.suggestionRepository,
                        studyStreak = app.studyStreak,
                        quizRepository = app.quizRepository,
                        speaker = app.tts,
                        settingsRepository = app.settingsRepository,
                        onReminderChanged = { ReminderScheduler.reschedule(app, it) },
                        startTab = startTab,
                        onStartTabOpened = { startTab = null },
                        openWord = openWord,
                        onWordOpened = { openWord = null },
                    )
                }
            }
        }
    }

    /** Activity đang chạy (singleTop) mà widget được bấm tiếp: mở từ mới. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        wordFrom(intent)?.let { openWord = it }
    }

    private fun wordFrom(intent: Intent?): String? =
        intent?.getStringExtra(EXTRA_WORD)?.trim()?.takeIf { it.isNotEmpty() }

    companion object {
        /** Intent extra: từ cần tra ngay khi mở app (widget Từ của ngày). */
        const val EXTRA_WORD = "com.uit.vocabbuilder.extra.WORD"
    }
}

/**
 * Khung chính sau màn Chào mừng: các tab, thanh điều hướng dưới và các màn con. Nhận repository qua
 * tham số để test end-to-end (`MainFlowTest`) dựng đúng khung này với DB trong bộ nhớ và từ điển giả.
 */
@Composable
internal fun MainContent(
    dictionaryRepository: () -> DictionaryRepository,
    savedWordRepository: SavedWordRepository,
    searchHistoryRepository: SearchHistoryRepository,
    suggestionRepository: WordSuggestionRepository,
    studyStreak: StudyStreak,
    quizRepository: QuizRepository,
    speaker: Speaker,
    settingsRepository: SettingsRepository,
    onReminderChanged: (AppSettings) -> Unit,
    startTab: String? = null,
    onStartTabOpened: () -> Unit = {},
    openWord: String? = null,
    onWordOpened: () -> Unit = {},
) {
    val navController = rememberNavController()
    LaunchedEffect(Unit) {
        // "Tiếp tục học" ở màn Chào mừng: mở thẳng tab Sổ từ.
        startTab?.let { navController.navigateToTab(it) }
        onStartTabOpened()
    }
    LaunchedEffect(openWord) {
        // Widget Từ của ngày: tra thẳng từ đó.
        openWord?.let {
            navController.navigate(Routes.wordDetail(it))
            onWordOpened()
        }
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    // Chỉ hiện bottom bar ở các tab chính; màn con (Chi tiết từ) có nút quay lại riêng.
    val route = backStackEntry?.destination?.route
    val showBottomBar = route == null || Screen.entries.any { it.route == route }
    AppBackground(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            // Mỗi màn tự vẽ thanh đầu xanh dưới thanh trạng thái (KitHeader); chỉ chừa chỗ thanh điều hướng.
            contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
            bottomBar = {
                if (showBottomBar) BottomNavigationBar(navController = navController)
            }
        ) { innerPadding ->
            AppNavigation(
                navController = navController,
                dictionaryRepository = dictionaryRepository,
                savedWordRepository = savedWordRepository,
                searchHistoryRepository = searchHistoryRepository,
                suggestionRepository = suggestionRepository,
                studyStreak = studyStreak,
                quizRepository = quizRepository,
                speaker = speaker,
                settingsRepository = settingsRepository,
                onReminderChanged = onReminderChanged,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
