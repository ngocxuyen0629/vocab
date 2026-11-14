package com.uit.vocabbuilder.ui.flashcard

import com.uit.vocabbuilder.ui.saved.SavedViewModel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.tts.TtsManager
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun FlashcardScreen(vm: SavedViewModel, tts: TtsManager) {
    val words by vm.words.collectAsState()
    FlashcardScreenContent(
        words = words,
        onSpeak = { tts.speak(it) }
    )
}

@Composable
fun FlashcardScreenContent(
    words: List<SavedWord>,
    onSpeak: (String) -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }

    if (words.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(16.dp)) { Text("Hãy lưu vài từ để bắt đầu học.") }
        return
    }
    val i = index.coerceIn(0, words.lastIndex)
    val word = words[i]

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("${i + 1} / ${words.size}")
        Card(Modifier.fillMaxWidth().weight(1f).clickable { flipped = !flipped }) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!flipped) {
                    Text(word.word, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                    word.phonetic?.let { Text(it) }
                } else {
                    Text(word.definition, textAlign = TextAlign.Center)
                    word.example?.let { Text("\"$it\"", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        OutlinedButton(onClick = { onSpeak(word.word) }) { Text("Phát âm") }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = { index = i - 1; flipped = false }, enabled = i > 0) { Text("Trước") }
            Button(onClick = { index = i + 1; flipped = false }, enabled = i < words.lastIndex) { Text("Sau") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FlashcardScreenPreview() {
    VocabBuilderTheme {
        FlashcardScreenContent(
            words = listOf(
                SavedWord(id = 1, word = "hello", phonetic = "/həˈləʊ/", definition = "Xin chào", example = "Hello world!"),
                SavedWord(id = 2, word = "world", phonetic = "/wɜːld/", definition = "Thế giới", example = "Beautiful world.")
            ),
            onSpeak = {}
        )
    }
}
