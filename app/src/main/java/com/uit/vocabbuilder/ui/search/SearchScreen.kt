package com.uit.vocabbuilder.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.data.remote.dto.DefinitionDto
import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import com.uit.vocabbuilder.data.remote.dto.MeaningDto
import com.uit.vocabbuilder.tts.TtsManager
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun SearchScreen(vm: SearchViewModel, tts: TtsManager) {
    val state by vm.state.collectAsState()
    SearchScreenContent(
        state = state,
        onQueryChange = vm::onQueryChange,
        onSearch = vm::search,
        onSave = vm::save,
        onSpeak = { tts.speak(it) }
    )
}

@Composable
fun SearchScreenContent(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSave: () -> Unit,
    onSpeak: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            label = { Text("Nhập từ tiếng Anh") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = onSearch, enabled = !state.loading) { Text("Tra từ") }
        Spacer(Modifier.height(16.dp))

        val entry = state.entry
        val error = state.error
        when {
            state.loading -> CircularProgressIndicator()
            error != null -> Text(error, color = MaterialTheme.colorScheme.error)
            entry != null -> EntryDetail(entry, state.saved, onSave, onSpeak)
        }
    }
}

@Composable
private fun EntryDetail(entry: DictionaryEntryDto, saved: Boolean, onSave: () -> Unit, onSpeak: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(entry.word, style = MaterialTheme.typography.headlineMedium)
            entry.phonetic?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onSpeak(entry.word) }) { Text("Phát âm") }
                Button(onClick = onSave, enabled = !saved) { Text(if (saved) "Đã lưu" else "Lưu từ") }
            }
        }
        items(entry.meanings.orEmpty()) { m ->
            Text(m.partOfSpeech.orEmpty(), style = MaterialTheme.typography.titleMedium)
            m.definitions.orEmpty().take(3).forEach { d ->
                Text("• ${d.definition.orEmpty()}")
                d.example?.let { Text("   \"$it\"", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenPreview() {
    VocabBuilderTheme {
        SearchScreenContent(
            state = SearchUiState(
                query = "hello",
                loading = false,
                entry = DictionaryEntryDto(
                    word = "hello",
                    phonetic = "/həˈləʊ/",
                    phonetics = null,
                    meanings = listOf(
                        MeaningDto(
                            partOfSpeech = "exclamation",
                            definitions = listOf(
                                DefinitionDto(
                                    definition = "used as a greeting or to begin a phone conversation.",
                                    example = "hello there, Katie!"
                                )
                            )
                        )
                    )
                ),
                saved = false
            ),
            onQueryChange = {},
            onSearch = {},
            onSave = {},
            onSpeak = {}
        )
    }
}
