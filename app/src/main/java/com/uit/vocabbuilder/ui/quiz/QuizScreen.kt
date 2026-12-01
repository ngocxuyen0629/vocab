package com.uit.vocabbuilder.ui.quiz

import com.uit.vocabbuilder.ui.saved.SavedViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.tts.TtsManager
import com.uit.vocabbuilder.ui.common.StudyRules
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

private data class Question(val word: SavedWord, val options: List<String>)

private fun buildQuiz(words: List<SavedWord>): List<Question> =
    words.shuffled().map { w ->
        val distractors = words.filter { it.id != w.id }.map { it.definition }.shuffled().take(3)
        Question(w, (distractors + w.definition).shuffled())
    }

@Composable
fun QuizScreen(vm: SavedViewModel, tts: TtsManager) {
    val words by vm.words.collectAsState()
    QuizScreenContent(words = words, onSpeak = { tts.speak(it) })
}

@Composable
fun QuizScreenContent(words: List<SavedWord>, onSpeak: (String) -> Unit = {}) {
    if (words.size < StudyRules.QUIZ_MIN_WORDS) {
        Box(Modifier.fillMaxSize().padding(16.dp)) {
            Text(stringResource(R.string.saved_study_quiz_min, StudyRules.QUIZ_MIN_WORDS))
        }
        return
    }

    var round by remember { mutableIntStateOf(0) } // tăng để tạo bài mới
    val questions = remember(words.size, round) { buildQuiz(words) }
    var index by remember(round) { mutableIntStateOf(0) }
    var score by remember(round) { mutableIntStateOf(0) }
    var picked by remember(round, index) { mutableStateOf<String?>(null) }

    if (index >= questions.size) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Kết quả: $score / ${questions.size}", style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { round++ }) { Text("Làm lại") }
        }
        return
    }

    val q = questions[index]
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Câu ${index + 1}/${questions.size}")
        Text("Nghĩa của \"${q.word.word}\" là gì?", style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = { onSpeak(q.word.word) }) { Text("Phát âm") }
        val answered = picked != null
        q.options.forEach { opt ->
            val colors = when {
                answered && opt == q.word.definition ->
                    ButtonDefaults.outlinedButtonColors(disabledContentColor = MaterialTheme.colorScheme.primary)
                answered && opt == picked ->
                    ButtonDefaults.outlinedButtonColors(disabledContentColor = MaterialTheme.colorScheme.error)
                else -> ButtonDefaults.outlinedButtonColors()
            }
            OutlinedButton(
                onClick = {
                    picked = opt
                    if (opt == q.word.definition) score++
                },
                enabled = !answered,
                colors = colors,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(opt, maxLines = 3) }
        }
        if (answered) {
            Button(onClick = { index++ }) {
                Text(if (index == questions.lastIndex) "Xem kết quả" else "Câu tiếp")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun QuizScreenPreview() {
    VocabBuilderTheme {
        QuizScreenContent(
            words = listOf(
                SavedWord(id = 1, word = "hello", phonetic = "/həˈləʊ/", definition = "Xin chào"),
                SavedWord(id = 2, word = "world", phonetic = "/wɜːld/", definition = "Thế giới"),
                SavedWord(id = 3, word = "book", phonetic = "/bʊk/", definition = "Quyển sách")
            )
        )
    }
}
