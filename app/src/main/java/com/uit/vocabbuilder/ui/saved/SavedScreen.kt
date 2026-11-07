package com.uit.vocabbuilder.ui.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.tts.TtsManager

@Composable
fun SavedScreen(vm: SavedViewModel, tts: TtsManager) {
    val words by vm.words.collectAsState()
    if (words.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(16.dp)) { Text("Chưa có từ nào được lưu.") }
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(words, key = { it.id }) { w ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(w.word, style = MaterialTheme.typography.titleLarge)
                    Text(w.definition)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { tts.speak(w.word) }) { Text("Phát âm") }
                        TextButton(onClick = { vm.delete(w) }) { Text("Xóa") }
                    }
                }
            }
        }
    }
}
