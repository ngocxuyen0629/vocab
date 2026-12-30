package com.uit.vocabbuilder

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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
import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.settings.SettingsRepository
import com.uit.vocabbuilder.domain.settings.ThemeMode
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.reminder.NotificationPermission
import com.uit.vocabbuilder.reminder.ReminderScheduler
import com.uit.vocabbuilder.ui.common.AppBackground
import com.uit.vocabbuilder.ui.common.screenEdges
import com.uit.vocabbuilder.ui.navigation.AppNavigation
import com.uit.vocabbuilder.ui.navigation.BottomNavigationBar
import com.uit.vocabbuilder.ui.navigation.Routes
import com.uit.vocabbuilder.ui.navigation.Screen
import com.uit.vocabbuilder.ui.navigation.navigateToTab
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import com.uit.vocabbuilder.ui.theme.isDark
import com.uit.vocabbuilder.ui.welcome.WelcomeScreen

class MainActivity : ComponentActivity() {
    /** Từ cần mở ở màn Chi tiết (từ widget); null sau khi đã mở. */
    private var openWord by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mở mới thì đọc từ trong intent. Dựng lại (xoay máy) thì lấy từ còn đang chờ mở, ví dụ đang ở màn
        // Chào mừng; không đọc lại intent để khỏi mở lại từ cũ.
        openWord = if (savedInstanceState == null) wordFrom(intent) else savedInstanceState.getString(KEY_OPEN_WORD)
        val app = application as VocabApp
        drawBehindSystemBars(app.settingsRepository.settings.value.theme == ThemeMode.DARK)
        setContent {
            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle()
            val dark = settings.theme.isDark()
            VocabBuilderTheme(darkTheme = dark) {
                // Màn Chào mừng hiện mỗi lần mở app; xoay màn hình thì không hiện lại.
                // Mở từ widget thì vào thẳng từ cần xem.
                var showWelcome by rememberSaveable { mutableStateOf(openWord == null) }
                LaunchedEffect(openWord) { if (openWord != null) showWelcome = false }
                SideEffect { drawBehindSystemBars(dark, showWelcome) }
                // Xin quyền thông báo (Android 13+) một lần, sau khi qua màn Chào mừng.
                val askNotifications =
                    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                LaunchedEffect(showWelcome) {
                    if (!showWelcome && settings.reminderEnabled &&
                        NotificationPermission.shouldAsk(this@MainActivity)
                    ) {
                        NotificationPermission.markAsked(this@MainActivity)
                        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                // Tab mở ngay sau màn Chào mừng; null = tab mặc định (Tra từ).
                var startTab by rememberSaveable { mutableStateOf<String?>(null) }
                if (showWelcome) {
                    WelcomeScreen(
                        onStart = { showWelcome = false },
                        onContinue = {
                            startTab = Screen.Saved.route
                            showWelcome = false
                        },
                    )
                } else {
                    MainContent(
                        dictionaryRepository = { app.dictionaryRepository },
                        translationRepository = { app.translationRepository },
                        savedWordRepository = app.savedWordRepository,
                        searchHistoryRepository = app.searchHistoryRepository,
                        suggestionRepository = app.suggestionRepository,
                        phraseRepository = app.phraseRepository,
                        studyStreak = app.studyStreak,
                        quizRepository = app.quizRepository,
                        deckRepository = app.deckRepository,
                        backupRepository = app.backupRepository,
                        progressRepository = app.progressRepository,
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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_OPEN_WORD, openWord)
    }

    /** Activity đang chạy (singleTop) mà widget được bấm tiếp: mở từ mới. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        wordFrom(intent)?.let { openWord = it }
    }

    /** Mở lại từ Recents thì hệ thống đưa lại intent cũ của widget, nên bỏ qua từ trong đó. */
    private fun wordFrom(intent: Intent): String? =
        intent.takeIf { it.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0 }
            ?.getStringExtra(EXTRA_WORD)?.trim()?.takeIf { it.isNotEmpty() }

    companion object {
        /** Intent extra: từ cần tra ngay khi mở app (widget Từ của ngày). */
        const val EXTRA_WORD = "com.uit.vocabbuilder.extra.WORD"
        private const val KEY_OPEN_WORD = "openWord"
    }
}

/**
 * Vẽ tràn dưới thanh hệ thống ở mọi phiên bản Android (Android 15 bắt buộc như vậy), để bàn phím được báo
 * qua `WindowInsets.ime` thay vì đẩy cả cửa sổ lên.
 */
private fun ComponentActivity.drawBehindSystemBars(dark: Boolean, welcome: Boolean = false) = enableEdgeToEdge(
    // Thanh đầu nhạt ở bản sáng, đậm ở bản tối: biểu tượng thanh trạng thái đổi theo.
    // Màn Chào mừng không đổi theo giao diện: trên là trời sáng, dưới là xanh rừng.
    statusBarStyle = SystemBarStyle.auto(Color.Transparent.toArgb(), Color.Transparent.toArgb()) { dark && !welcome },
    // Nút điều hướng phải đọc được trên thanh tab trắng / tối của app.
    navigationBarStyle = SystemBarStyle.auto(NavScrimLight, NavScrimDark) { dark || welcome },
)

// Chỉ dùng ở máy cũ không đổi được màu nút điều hướng (giống mặc định của enableEdgeToEdge).
private val NavScrimLight = Color(0xE6FFFFFF).toArgb()
private val NavScrimDark = Color(0x801B1B1B).toArgb()

/**
 * Khung chính sau màn Chào mừng: các tab, thanh điều hướng dưới và các màn con. Nhận repository qua
 * tham số để test end-to-end (`MainFlowTest`) dựng đúng khung này với DB trong bộ nhớ và từ điển giả.
 */
@Composable
internal fun MainContent(
    dictionaryRepository: () -> DictionaryRepository,
    translationRepository: () -> TranslationRepository,
    savedWordRepository: SavedWordRepository,
    searchHistoryRepository: SearchHistoryRepository,
    suggestionRepository: WordSuggestionRepository,
    studyStreak: StudyStreak,
    quizRepository: QuizRepository,
    deckRepository: DeckRepository,
    backupRepository: BackupRepository,
    progressRepository: ProgressRepository,
    speaker: Speaker,
    settingsRepository: SettingsRepository,
    onReminderChanged: (AppSettings) -> Unit,
    startTab: String? = null,
    onStartTabOpened: () -> Unit = {},
    openWord: String? = null,
    onWordOpened: () -> Unit = {},
    phraseRepository: PhraseRepository = PhraseRepository.None,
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
            // Đang xem đúng từ đó (bấm widget lần nữa) thì không chồng thêm màn.
            val current = navController.currentBackStackEntry
            val showing = current?.destination?.route == Routes.WORD_DETAIL &&
                current.arguments?.getString(Routes.WORD_ARG) == it
            if (!showing) navController.navigate(Routes.wordDetail(it))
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
            // Mỗi màn tự vẽ thanh đầu xanh dưới thanh trạng thái (KitHeader); ở đây chừa các mép còn lại.
            contentWindowInsets = WindowInsets.screenEdges,
            bottomBar = {
                if (showBottomBar) BottomNavigationBar(navController = navController)
            }
        ) { innerPadding ->
            AppNavigation(
                navController = navController,
                dictionaryRepository = dictionaryRepository,
                translationRepository = translationRepository,
                savedWordRepository = savedWordRepository,
                searchHistoryRepository = searchHistoryRepository,
                suggestionRepository = suggestionRepository,
                phraseRepository = phraseRepository,
                studyStreak = studyStreak,
                quizRepository = quizRepository,
                deckRepository = deckRepository,
                backupRepository = backupRepository,
                progressRepository = progressRepository,
                speaker = speaker,
                settingsRepository = settingsRepository,
                onReminderChanged = onReminderChanged,
                // Chừa chỗ bàn phím cho mọi màn; phần thanh dưới đã chừa thì không cộng lần nữa.
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            )
        }
    }
}
