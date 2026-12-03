package com.uit.vocabbuilder.ui.saved

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.common.StudyRules
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun SavedScreen(
    vm: SavedWordsViewModel,
    speaker: Speaker,
    onOpenWord: (String) -> Unit,
    onStudyFlashcard: () -> Unit,
    onStudyQuiz: () -> Unit,
    onSearchWords: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        val undoable = message is SavedMessage.KnownChanged
        try {
            val result = snackbar.showSnackbar(
                message = context.getString(message.textRes(), message.word),
                actionLabel = if (undoable) context.getString(R.string.saved_undo) else null,
                // Có actionLabel thì M3 mặc định Indefinite (không tự tắt); Long đủ thời gian để bấm Hoàn tác.
                duration = if (undoable) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed && message is SavedMessage.KnownChanged) {
                vm.undoKnown(message)
            }
        } finally {
            // Chạy cả khi rời màn lúc snackbar đang hiện (effect bị hủy): thông báo đã qua thì không
            // hiện lại khi quay về tab, và không có Hoàn tác cũ ghi đè trạng thái hiện tại của từ.
            vm.onMessageShown(message)
        }
    }

    SavedScreenContent(
        state = state.copy(query = query),
        snackbarHostState = snackbar,
        onQueryChange = vm::onQueryChange,
        onFilterChange = vm::onFilterChange,
        onClearFilters = vm::clearFilters,
        onSpeak = speaker::speak,
        onToggleFavorite = vm::toggleFavorite,
        onToggleKnown = vm::toggleKnown,
        onUpdate = vm::update,
        onDelete = vm::delete,
        onOpenWord = onOpenWord,
        onStudyFlashcard = onStudyFlashcard,
        onStudyQuiz = onStudyQuiz,
        onSearchWords = onSearchWords,
    )
}

@StringRes
private fun SavedMessage.textRes(): Int = when (this) {
    is SavedMessage.Deleted -> R.string.saved_message_deleted
    is SavedMessage.DeleteFailed -> R.string.saved_message_delete_failed
    is SavedMessage.Updated -> R.string.saved_message_updated
    is SavedMessage.UpdateFailed -> R.string.saved_message_update_failed
    is SavedMessage.ChangeFailed -> R.string.saved_message_change_failed
    is SavedMessage.KnownChanged -> if (known) R.string.saved_message_known else R.string.saved_message_learning
}

@Composable
fun SavedScreenContent(
    state: SavedUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (WordFilter) -> Unit,
    onClearFilters: () -> Unit,
    onSpeak: (String) -> Unit,
    onToggleFavorite: (Word) -> Unit,
    onToggleKnown: (Word) -> Unit,
    onUpdate: (Word, String, String) -> Unit,
    onDelete: (Word) -> Unit,
    onOpenWord: (String) -> Unit = {},
    onStudyFlashcard: () -> Unit = {},
    onStudyQuiz: () -> Unit = {},
    onSearchWords: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    // Hộp thoại giữ khóa từ (String) để còn sau khi xoay màn hình; Word lấy lại từ danh sách hiện tại.
    var editingKey by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingKey by rememberSaveable { mutableStateOf<String?>(null) }
    val words = (state.list as? SavedListState.Content)?.words.orEmpty()

    // Scaffold ngoài (MainActivity) đã lo inset hệ thống; ở đây chỉ cần chỗ cho snackbar.
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(stringResource(R.string.saved_title), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.saved_count, state.counts.total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            SearchField(state.query, onQueryChange)
            FilterRow(state.filter, state.counts, onFilterChange)
            if (StudyRules.canFlashcard(state.counts)) {
                StudyBar(state.counts, onStudyFlashcard, onStudyQuiz)
            }

            Box(Modifier.fillMaxSize()) {
                when (val list = state.list) {
                    SavedListState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    SavedListState.NoWords -> EmptyState(
                        icon = AppIcons.BookmarkBorder,
                        title = stringResource(R.string.saved_empty_title),
                        body = stringResource(R.string.saved_empty_body),
                    ) {
                        Button(onClick = onSearchWords) { Text(stringResource(R.string.saved_empty_action)) }
                    }
                    SavedListState.NoMatches -> EmptyState(
                        icon = Icons.Default.Search,
                        title = stringResource(R.string.saved_no_match_title),
                        body = if (state.query.isNotBlank()) {
                            stringResource(R.string.saved_no_match_query, state.query.trim())
                        } else {
                            stringResource(R.string.saved_no_match_filter)
                        },
                    ) {
                        Button(onClick = onClearFilters) { Text(stringResource(R.string.saved_clear_filters)) }
                    }
                    is SavedListState.Content -> LazyColumn(
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(list.words, key = { it.text }) { word ->
                            WordCard(
                                word = word,
                                onOpen = { onOpenWord(word.text) },
                                onSpeak = { onSpeak(word.text) },
                                onToggleFavorite = { onToggleFavorite(word) },
                                onToggleKnown = { onToggleKnown(word) },
                                onEdit = { editingKey = word.text },
                                onDelete = { deletingKey = word.text },
                            )
                        }
                    }
                }
            }
        }
    }

    words.firstOrNull { it.text == editingKey }?.let { word ->
        EditWordDialog(
            word = word,
            onDismiss = { editingKey = null },
            onSave = { definition, example ->
                onUpdate(word, definition, example)
                editingKey = null
            },
        )
    }
    words.firstOrNull { it.text == deletingKey }?.let { word ->
        AlertDialog(
            onDismissRequest = { deletingKey = null },
            title = { Text(stringResource(R.string.delete_title, word.text)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(word)
                    deletingKey = null
                }) { Text(stringResource(R.string.delete_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingKey = null }) { Text(stringResource(R.string.dialog_cancel)) }
            },
        )
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.saved_search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.search_clear))
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun FilterRow(selected: WordFilter, counts: WordCounts, onFilterChange: (WordFilter) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
    ) {
        WordFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onFilterChange(filter) },
                label = { Text(stringResource(filter.labelRes(), counts.of(filter))) },
            )
        }
    }
}

@StringRes
private fun WordFilter.labelRes(): Int = when (this) {
    WordFilter.ALL -> R.string.filter_all
    WordFilter.LEARNING -> R.string.filter_learning
    WordFilter.KNOWN -> R.string.filter_known
    WordFilter.FAVORITE -> R.string.filter_favorite
}

@Composable
private fun WordCard(
    word: Word,
    onOpen: () -> Unit,
    onSpeak: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleKnown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    // Bấm vào thẻ để mở màn Chi tiết (#10); các nút bên trong vẫn nhận bấm riêng.
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(word.text, style = MaterialTheme.typography.titleLarge)
                    val subtitle = listOfNotNull(word.phonetic, word.partOfSpeech).joinToString(" · ")
                    if (subtitle.isNotEmpty()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                IconToggleButton(checked = word.isFavorite, onCheckedChange = { onToggleFavorite() }) {
                    Icon(
                        if (word.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(
                            if (word.isFavorite) R.string.favorite_remove else R.string.favorite_add,
                            word.text,
                        ),
                        tint = if (word.isFavorite) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            Text(word.definition, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(end = 12.dp))
            word.example?.let {
                Text(
                    stringResource(R.string.detail_example, it),
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, end = 12.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = word.isKnown,
                    onClick = onToggleKnown,
                    label = { Text(stringResource(R.string.saved_known)) },
                    leadingIcon = if (word.isKnown) {
                        { Icon(Icons.Default.Check, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onSpeak) {
                    Icon(AppIcons.VolumeUp, stringResource(R.string.saved_speak, word.text))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, stringResource(R.string.saved_edit, word.text))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, stringResource(R.string.saved_delete, word.text))
                }
            }
        }
    }
}

@Composable
private fun EditWordDialog(word: Word, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var definition by rememberSaveable(word.text) { mutableStateOf(word.definition) }
    var example by rememberSaveable(word.text) { mutableStateOf(word.example.orEmpty()) }
    val definitionMissing = definition.isBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_title, word.text)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = definition,
                    onValueChange = { definition = it },
                    label = { Text(stringResource(R.string.edit_definition)) },
                    isError = definitionMissing,
                    supportingText = if (definitionMissing) {
                        { Text(stringResource(R.string.edit_definition_required)) }
                    } else {
                        null
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = example,
                    onValueChange = { example = it },
                    label = { Text(stringResource(R.string.edit_example)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(definition, example) }, enabled = !definitionMissing) {
                Text(stringResource(R.string.edit_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
        },
    )
}

/**
 * Lối vào Thẻ lật / Trắc nghiệm. Hai màn này học cả sổ (chưa theo bộ lọc đang chọn, S4 #16 #17),
 * nên chỉ xét tổng số từ. Trắc nghiệm cần đủ từ để có đáp án sai.
 */
@Composable
private fun StudyBar(counts: WordCounts, onStudyFlashcard: () -> Unit, onStudyQuiz: () -> Unit) {
    val canQuiz = StudyRules.canQuiz(counts)
    Column(Modifier.padding(top = 4.dp, bottom = 4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onStudyFlashcard, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Star, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.saved_study_flashcard))
            }
            FilledTonalButton(onClick = onStudyQuiz, enabled = canQuiz, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Check, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.saved_study_quiz))
            }
        }
        if (!canQuiz) {
            Text(
                stringResource(R.string.saved_study_quiz_min, StudyRules.QUIZ_MIN_WORDS),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** Trạng thái trống: icon, tiêu đề, mô tả và nút hành động (nếu có). */
@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    action: @Composable () -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        action()
    }
}

private val previewWords = listOf(
    Word("hello", "/həˈləʊ/", "exclamation", "Used as a greeting.", "hello there!", isFavorite = true),
    Word("resilient", "/rɪˈzɪliənt/", "adjective", "Able to recover quickly.", null, isKnown = true),
)

@Composable
private fun PreviewContent(state: SavedUiState) {
    VocabBuilderTheme {
        SavedScreenContent(
            state = state,
            onQueryChange = {}, onFilterChange = {}, onClearFilters = {}, onSpeak = {},
            onToggleFavorite = {}, onToggleKnown = {}, onUpdate = { _, _, _ -> }, onDelete = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedScreenPreview() {
    PreviewContent(SavedUiState(counts = WordCounts(2, 1, 1), list = SavedListState.Content(previewWords)))
}

@Preview(showBackground = true)
@Composable
private fun SavedScreenEmptyPreview() {
    PreviewContent(SavedUiState(list = SavedListState.NoWords))
}

@Preview(showBackground = true)
@Composable
private fun SavedScreenOneWordPreview() {
    PreviewContent(SavedUiState(counts = WordCounts(1, 0, 1), list = SavedListState.Content(previewWords.take(1))))
}

@Preview(showBackground = true)
@Composable
private fun SavedScreenNoMatchPreview() {
    PreviewContent(
        SavedUiState(query = "xyz", counts = WordCounts(2, 1, 1), list = SavedListState.NoMatches),
    )
}
