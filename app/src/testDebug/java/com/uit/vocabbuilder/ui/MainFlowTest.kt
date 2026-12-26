package com.uit.vocabbuilder.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.uit.vocabbuilder.domain.settings.Accent
import com.uit.vocabbuilder.domain.settings.AppSettings
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import com.uit.vocabbuilder.MainContent
import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.repository.BackupRepositoryImpl
import com.uit.vocabbuilder.data.repository.DeckRepositoryImpl
import com.uit.vocabbuilder.data.repository.ProgressRepositoryImpl
import com.uit.vocabbuilder.data.repository.QuizRepositoryImpl
import com.uit.vocabbuilder.data.repository.SavedWordRepositoryImpl
import com.uit.vocabbuilder.data.repository.SearchHistoryRepositoryImpl
import com.uit.vocabbuilder.domain.model.DeckResult
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.SpeechStatus
import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.TranslationResult
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.WordSuggestionRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Test end-to-end luồng chính (issue #21): dựng đúng khung [MainContent] của app với Room trong bộ nhớ
 * và repository thật; chỉ thay API từ điển bằng bản giả để chạy offline, không cần emulator.
 *
 * Nằm ở `src/testDebug` vì Activity của Compose test (`ui-test-manifest`) chỉ có trong bản debug.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class MainFlowTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var db: AppDatabase
    private val dictionary = FakeDictionary()
    private val spoken = mutableListOf<String>()
    private val speech = MutableStateFlow(SpeechStatus.READY)
    private val speaker = object : Speaker {
        override val status = speech
        override fun speak(text: String) {
            spoken += text
        }
        override fun recheck() {
            speech.value = SpeechStatus.READY
        }
    }
    private val settings = FakeSettingsRepository()
    private val rescheduled = mutableListOf<AppSettings>()

    /** Từ widget yêu cầu mở; MainContent đặt lại về null sau khi mở. */
    private var openWord by mutableStateOf<String?>(null)

    @Before
    fun setUp() {
        db = inMemoryDb()
        rule.setContent {
            VocabBuilderTheme {
                MainContent(
                    dictionaryRepository = { dictionary },
                    translationRepository = { FakeTranslationRepository { TranslationResult.Unavailable } },
                    savedWordRepository = SavedWordRepositoryImpl(db.wordDao()),
                    searchHistoryRepository = SearchHistoryRepositoryImpl(db.searchHistoryDao()),
                    // Gợi ý khi gõ gọi mạng: tắt trong test để chạy offline.
                    suggestionRepository = object : WordSuggestionRepository {
                        override suspend fun suggest(prefix: String) = emptyList<String>()
                    },
                    studyStreak = StudyStreak.None,
                    quizRepository = QuizRepositoryImpl(db.quizDao()),
                    deckRepository = DeckRepositoryImpl(db.deckDao()),
                    backupRepository = BackupRepositoryImpl(db.backupDao()),
                    progressRepository = ProgressRepositoryImpl(db.progressDao()),
                    speaker = speaker,
                    openWord = openWord,
                    onWordOpened = { openWord = null },
                    settingsRepository = settings,
                    onReminderChanged = { rescheduled += it },
                )
            }
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun widgetWordOpensItsDetailScreen() {
        rule.runOnIdle { openWord = "apple" }
        waitForText(APPLE)
        assertEquals(null, openWord)
    }

    @Test
    fun widgetWordTappedAgain_doesNotStackDetailScreens() {
        rule.runOnIdle { openWord = "apple" }
        waitForText(APPLE)
        rule.runOnIdle { openWord = "apple" }
        waitUntil("từ widget được nhận") { openWord == null }

        // Một lần Quay lại là về thẳng Tra từ.
        rule.onNodeWithContentDescription("Quay lại").tap()
        waitForText("Tra từ điển")
    }

    @Test
    fun searchSaveStudyQuizAndReviewStatistics() {
        // Tra và lưu hai từ.
        searchAndSave("apple")
        searchAndSave("cat")
        waitForText("Tra gần đây")
        waitForText("apple")

        // Sổ từ có đủ hai từ vừa lưu.
        tab("Sổ từ").tap()
        waitForText("Sổ từ vựng")
        waitForText(APPLE)
        waitForText(CAT)

        // Thẻ lật: đánh dấu đã biết cả hai thẻ.
        tab("Thẻ lật").tap()
        waitForText("Thẻ 1 / 2")
        rule.onNodeWithContentDescription("Phát âm", substring = true).tap()
        flipCard()
        rule.onNodeWithText("Đã biết", ignoreCase = true).tap()
        waitForText("Thẻ 2 / 2")
        flipCard()
        rule.onNodeWithText("Đã biết", ignoreCase = true).tap()
        waitForText("Xong lượt học!")
        waitForText("Đã biết 2 từ, còn 0 từ chưa nhớ.")
        assertEquals(1, spoken.size)

        // Trắc nghiệm: câu đầu trả lời đúng, câu sau trả lời sai.
        tab("Trắc nghiệm").tap()
        openMode("Chọn nghĩa")
        waitForText("Câu 1 / 2")
        answer(correct = true)
        waitForText("Chính xác!")
        rule.onNodeWithText("Câu tiếp", ignoreCase = true).tap()
        waitForText("Câu 2 / 2")
        answer(correct = false)
        waitForText("Chưa đúng, đáp án đúng được tô xanh.")
        rule.onNodeWithText("Xem kết quả", ignoreCase = true).tap()
        waitForText("1 / 2")
        waitForText("Các câu sai")
        rule.onNodeWithContentDescription("Quay lại").tap()
        waitForText("Chọn chế độ")

        // Thống kê đọc lại kết quả đã lưu, mở được bài vừa làm.
        tab("Thống kê").tap()
        waitForText("Đúng 1 / 2 câu")
        val list = rule.onNode(hasScrollToNodeAction())
        list.performScrollToNode(hasText("Lịch sử bài làm"))
        list.performScrollToNode(hasText("50%"))
        // "50%" có cả ở ô Tỉ lệ đúng; lấy dòng bài làm (bấm được).
        rule.onNode(hasText("50%") and hasClickAction()).tap()
        waitForText("Xem lại bài làm")
        waitForText("Câu 1:", substring = true)
        rule.onNodeWithContentDescription("Quay lại").tap()
        // Danh sách giữ vị trí cuộn ở phần lịch sử.
        waitForText("Lịch sử bài làm")

        // Dữ liệu đã thật sự nằm trong DB.
        runBlocking {
            assertEquals(2, db.wordDao().observeAll().first().count { it.isKnown })
            assertEquals(1, db.quizDao().observeSessions().first().size)
        }
    }

    @Test
    fun lookupWithoutNetwork_showsErrorThenRetrySucceeds() {
        dictionary.offline = true
        search("apple")
        waitForText("Không có kết nối mạng")

        dictionary.offline = false
        rule.onNodeWithText("Thử lại", ignoreCase = true).tap()
        waitForText(APPLE)
        waitForText("Lưu từ")
    }

    @Test
    fun unknownWord_showsNotFoundAndGoesBackToSearch() {
        search("qwerty")
        waitForText("Không tìm thấy “qwerty”")

        rule.onNodeWithText("Tra từ khác", ignoreCase = true).tap()
        waitForText("Tra từ điển")
    }

    @Test
    fun emptyNotebook_studyTabsPointBackToSearch() {
        tab("Trắc nghiệm").tap()
        openMode("Chọn nghĩa")
        waitForText("Chưa đủ từ để làm trắc nghiệm")
        rule.onNodeWithContentDescription("Quay lại").tap()
        waitForText("Chọn chế độ")

        tab("Thẻ lật").tap()
        waitForText("Chưa có từ để học")
        rule.onNodeWithText("Tra từ ngay", ignoreCase = true).tap()
        waitForText("Tra từ điển")
    }

    @Test
    fun settings_areSavedAndReminderIsRescheduled() {
        rule.onNodeWithContentDescription("Cài đặt").tap()
        waitForText("Giọng đọc")
        rule.onNodeWithText("Anh – Anh").tap()
        rule.onNodeWithText("Nghe thử", ignoreCase = true).tap()
        rule.onNodeWithText("Nhắc học hằng ngày").tap()
        assertEquals(Accent.UK, settings.settings.value.accent)
        assertEquals(1, spoken.size)
        assertEquals(listOf(false), rescheduled.map { it.reminderEnabled })

        rule.onNodeWithContentDescription("Quay lại").tap()
        waitForText("Tra từ điển")
    }

    @Test
    fun otherQuizModes_areSavedToStatistics() {
        searchAndSave("apple")
        searchAndSave("cat")
        tab("Trắc nghiệm").tap()

        // Nghe rồi gõ: app tự đọc từng từ, gõ lại đúng từ vừa nghe.
        openMode("Nghe và gõ")
        repeat(2) { i ->
            waitForText("Câu ${i + 1} / 2")
            rule.onNode(hasSetTextAction()).performTextInput(spoken.last())
            rule.onNodeWithText("Kiểm tra", ignoreCase = true).tap()
            waitForText("Chính xác!")
            rule.onNodeWithText(if (i == 0) "Câu tiếp" else "Xem kết quả", ignoreCase = true).tap()
        }
        waitForText("2 / 2")
        assertEquals(2, spoken.size)
        rule.onNodeWithContentDescription("Quay lại").tap()

        // Nối từ; đang làm dở mà thoát thì phải hỏi lại.
        openMode("Nối từ")
        waitForText(APPLE)
        rule.onNodeWithText("apple").tap()
        rule.onNodeWithText(APPLE).tap()
        rule.onNodeWithContentDescription("Quay lại").tap()
        waitForText("Thoát bài đang làm?")
        rule.onNodeWithText("Làm tiếp").tap()
        rule.onNodeWithText("cat").tap()
        rule.onNodeWithText(CAT).tap()
        rule.onNodeWithText("Xem kết quả", ignoreCase = true).tap()
        waitForText("2 / 2")

        runBlocking { assertEquals(2, db.quizDao().observeSessions().first().size) }
    }

    @Test
    fun listeningWithoutEnglishVoice_explainsInsteadOfStayingSilent() {
        searchAndSave("apple")
        searchAndSave("cat")
        speech.value = SpeechStatus.UNAVAILABLE
        tab("Trắc nghiệm").tap()
        openMode("Nghe và gõ")
        waitForText("Máy chưa đọc được tiếng Anh")
        assertEquals(emptyList<String>(), spoken)
        rule.onNodeWithText("Quay lại").tap()

        // Cài giọng xong bấm Thử lại thì làm bài được và từ được đọc.
        openMode("Nghe và gõ")
        waitForText("Máy chưa đọc được tiếng Anh")
        rule.onNodeWithText("Thử lại", ignoreCase = true).tap()
        waitForText("Câu 1 / 2")
        assertEquals(1, spoken.size)

        // Giọng hỏng giữa bài: câu chưa trả lời bị chặn, không tính sai; thoát thì hỏi lại.
        rule.onNode(hasSetTextAction()).performTextInput(spoken.last())
        rule.onNodeWithText("Kiểm tra", ignoreCase = true).tap()
        waitForText("Chính xác!")
        speech.value = SpeechStatus.UNAVAILABLE
        rule.onNodeWithText("Câu tiếp", ignoreCase = true).tap()
        waitForText("Máy chưa đọc được tiếng Anh")
        rule.onNodeWithText("Quay lại").tap()
        waitForText("Thoát bài đang làm?")
        rule.onNodeWithText("Thoát").tap()
        waitForText("Chọn chế độ")
        runBlocking { assertEquals(0, db.quizDao().observeSessions().first().size) }
    }

    // ---- Thao tác ----

    private fun openMode(title: String) {
        waitForText("Chọn chế độ")
        rule.onNode(hasText(title) and hasClickAction()).tap()
    }


    private fun search(word: String) {
        waitForText("Tra từ điển")
        val field = rule.onNode(hasSetTextAction())
        // Ô tìm giữ chữ của lần tra trước khi quay lại màn này.
        field.performTextClearance()
        field.performTextInput(word)
        field.performImeAction()
    }

    private fun searchAndSave(word: String) {
        search(word)
        waitForText(dictionary.definitionOf(word))
        rule.onNodeWithText("Lưu từ", ignoreCase = true).tap()
        waitForText("Đã lưu vào sổ")
        rule.onNodeWithContentDescription("Quay lại").tap()
        waitForText("Tra từ điển")
    }

    /** Chạm vào thẻ để lật; trước khi lật thì chưa được đánh dấu. */
    private fun flipCard() {
        val word = WORDS.keys.first { exists(it) }
        rule.onNodeWithText("Đã biết", ignoreCase = true).assertIsNotEnabled()
        rule.onNode(hasText(word) and hasClickAction()).tap()
        waitForText(WORDS.getValue(word))
    }

    /** Bấm đáp án đúng (hoặc sai) của câu đang hiện, dựa vào từ trong câu hỏi. */
    private fun answer(correct: Boolean) {
        val word = WORDS.keys.first { exists("Nghĩa của “$it” là gì?") }
        val option = if (correct) WORDS.getValue(word) else WORDS.filterKeys { it != word }.values.first()
        rule.onNodeWithText(option, ignoreCase = true).tap()
    }

    /** Tab ở thanh điều hướng dưới (nút trong màn có thể trùng chữ, nên lọc theo vai trò Tab). */
    private fun tab(label: String): SemanticsNodeInteraction =
        rule.onNode(hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    /**
     * Bấm qua hành động OnClick của nút (chạy đúng onClick thật). Không dùng performClick vì trên
     * Robolectric cửa sổ nhỏ hơn bố cục 891dp, chạm ở nửa dưới (thanh tab) không tới được nút.
     * Gọi thẳng OnClick thì nút đang khóa vẫn chạy, nên phải kiểm tra nút đang bật trước.
     */
    private fun SemanticsNodeInteraction.tap() = assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)

    @Test
    fun filterNotebookAndStudyByDeck() {
        searchAndSave("apple")
        searchAndSave("cat")
        tab("Sổ từ").tap()
        waitForText(APPLE)

        // Hộp thoại có ô nhập không bao giờ "idle" trên Robolectric (xem DeckDialogsTest) nên xếp bộ qua repository.
        runBlocking {
            val decks = DeckRepositoryImpl(db.deckDao())
            val id = (decks.create("IELTS") as DeckResult.Saved).id
            decks.setDecks("apple", setOf(id))
        }

        val deckChip = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasText("IELTS")
        waitUntil("chip IELTS có 1 từ") { rule.onAllNodes(deckChip and hasText("1")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(deckChip).tap()
        waitUntil("chỉ còn apple") { !exists(CAT) && exists(APPLE) }

        tab("Thẻ lật").tap()
        waitForText("Thẻ 1 / 2")
        rule.onNode(deckChip).tap()
        waitForText("Thẻ 1 / 1")
        waitForText("apple")
    }

    private fun exists(text: String, substring: Boolean = false) =
        // Tiêu đề trên thanh đầu in hoa, nên so không phân biệt hoa / thường.
        rule.onAllNodes(hasText(text, substring = substring, ignoreCase = true)).fetchSemanticsNodes().isNotEmpty()

    /** Room và ViewModel chạy bất đồng bộ, nên chờ chữ xuất hiện thay vì kiểm tra ngay. */
    private fun waitForText(text: String, substring: Boolean = false) = waitUntil("\"$text\"") { exists(text, substring) }

    private fun waitUntil(what: String, condition: () -> Boolean) {
        // Robolectric: test chạy trên main thread, nên tự xử lý việc Room / coroutine gửi về main và
        // tự đẩy đồng hồ khung hình để hiệu ứng chuyển màn của NavHost chạy xong.
        val deadline = System.currentTimeMillis() + TIMEOUT
        while (!condition()) {
            if (System.currentTimeMillis() > deadline) {
                throw AssertionError("Không thấy $what. Màn hình:\n" + rule.onRoot().printToString())
            }
            ShadowLooper.idleMainLooper()
            rule.mainClock.advanceTimeBy(FRAME_MS)
            Thread.sleep(5)
        }
    }


    /** Từ điển giả: chỉ biết [WORDS]; [offline] = true thì trả lỗi mạng. */
    private class FakeDictionary : DictionaryRepository {
        @Volatile var offline = false

        fun definitionOf(word: String) = WORDS.getValue(word)

        override suspend fun lookup(word: String): LookupResult {
            if (offline) return LookupResult.Failed(LookupError.Network)
            val definition = WORDS[word] ?: return LookupResult.Failed(LookupError.NotFound)
            return LookupResult.Found(
                WordDetail(word, "/$word/", listOf(Meaning("noun", listOf(Definition(definition, null))))),
            )
        }
    }

    private companion object {
        const val TIMEOUT = 5_000L
        const val FRAME_MS = 16L
        const val APPLE = "A round fruit with red or green skin."
        const val CAT = "A small animal kept as a pet."
        val WORDS = mapOf("apple" to APPLE, "cat" to CAT)
    }
}
