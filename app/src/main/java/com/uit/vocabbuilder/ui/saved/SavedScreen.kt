package com.uit.vocabbuilder.ui.saved

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.common.CircleIconButton
import com.uit.vocabbuilder.ui.common.AppBackground
import com.uit.vocabbuilder.ui.common.DeckFilterRow
import com.uit.vocabbuilder.ui.common.FilterPill
import com.uit.vocabbuilder.ui.common.PillButton
import com.uit.vocabbuilder.ui.common.KitHeader
import com.uit.vocabbuilder.ui.common.LoadingState
import com.uit.vocabbuilder.ui.common.MessageState
import com.uit.vocabbuilder.ui.common.Pill
import com.uit.vocabbuilder.ui.common.SoftCard
import com.uit.vocabbuilder.ui.common.StudyRules
import com.uit.vocabbuilder.ui.common.softShadow
import com.uit.vocabbuilder.ui.theme.PhoneticStyle
import com.uit.vocabbuilder.ui.theme.Heart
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
    val resources = LocalResources.current

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        val undoable = message is SavedMessage.KnownChanged
        try {
            val result = snackbar.showSnackbar(
                message = resources.getString(message.textRes(), message.word),
                actionLabel = if (undoable) resources.getString(R.string.saved_undo) else null,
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
        deckActions = remember(vm) {
            DeckActions(vm::onDeckChange, vm::setDecks, vm::createDeck, vm::renameDeck, vm::deleteDeck)
        },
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
    deckActions: DeckActions = DeckActions(),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    // Hộp thoại giữ khóa từ (String) để còn sau khi xoay màn hình; Word lấy lại từ danh sách hiện tại.
    var editingKey by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingKey by rememberSaveable { mutableStateOf<String?>(null) }
    var assigningKey by rememberSaveable { mutableStateOf<String?>(null) }
    var managingDecks by rememberSaveable { mutableStateOf(false) }
    val words = (state.list as? SavedListState.Content)?.words.orEmpty()

    // Scaffold ngoài (MainActivity) đã lo inset hệ thống; ở đây chỉ cần chỗ cho snackbar.
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
        KitHeader(
            title = stringResource(R.string.saved_title),
            subtitle = stringResource(R.string.saved_count, state.counts.total),
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            SearchField(state.query, onQueryChange)
            FilterRow(state.filter, state.filterCounts, onFilterChange)
            if (state.counts.total > 0 || state.decks.isNotEmpty()) {
                DeckFilterRow(
                    decks = state.decks,
                    selectedId = state.deckId,
                    onSelect = deckActions.onSelect,
                    modifier = Modifier.padding(bottom = 10.dp),
                ) {
                    TextButton(onClick = { managingDecks = true }) {
                        Icon(AppIcons.Label, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(if (state.decks.isEmpty()) R.string.deck_create_first else R.string.deck_manage))
                    }
                }
            }
            if (StudyRules.canFlashcard(state.counts)) {
                StudyBar(state.counts, onStudyFlashcard, onStudyQuiz)
            }

            Box(Modifier.fillMaxSize()) {
                when (val list = state.list) {
                    SavedListState.Loading -> LoadingState()
                    SavedListState.NoWords -> MessageState(
                        icon = AppIcons.BookmarkBorder,
                        title = stringResource(R.string.saved_empty_title),
                        body = stringResource(R.string.saved_empty_body),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        PillButton(stringResource(R.string.saved_empty_action), onClick = onSearchWords, height = 48.dp)
                    }
                    SavedListState.NoMatches -> MessageState(
                        icon = Icons.Default.Search,
                        title = stringResource(R.string.saved_no_match_title),
                        body = if (state.query.isNotBlank()) {
                            stringResource(R.string.saved_no_match_query, state.query.trim())
                        } else {
                            stringResource(R.string.saved_no_match_filter)
                        },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        PillButton(stringResource(R.string.saved_clear_filters), onClick = onClearFilters, height = 48.dp)
                    }
                    is SavedListState.Content -> LazyColumn(
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(list.words, key = { it.text }) { word ->
                            WordCard(
                                word = word,
                                decks = state.decksOf(word),
                                onOpen = { onOpenWord(word.text) },
                                onSpeak = { onSpeak(word.text) },
                                onToggleFavorite = { onToggleFavorite(word) },
                                onToggleKnown = { onToggleKnown(word) },
                                onAssignDecks = { assigningKey = word.text },
                                onEdit = { editingKey = word.text },
                                onDelete = { deletingKey = word.text },
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (managingDecks) ManageDecksDialog(state.decks, deckActions, onDismiss = { managingDecks = false })
    words.firstOrNull { it.text == assigningKey }?.let { word ->
        AssignDecksDialog(
            word = word.text,
            decks = state.decks,
            current = state.memberships[word.text].orEmpty(),
            actions = deckActions,
            onDismiss = { assigningKey = null },
        )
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
    val shape = RoundedCornerShape(20.dp)
    TextField(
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
        shape = shape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(shape, elevation = 8.dp),
    )
}

@Composable
private fun FilterRow(selected: WordFilter, counts: WordCounts, onFilterChange: (WordFilter) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 14.dp),
    ) {
        WordFilter.entries.forEach { filter ->
            FilterPill(
                label = stringResource(filter.labelRes()),
                count = counts.of(filter),
                selected = filter == selected,
                onClick = { onFilterChange(filter) },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordCard(
    word: Word,
    decks: List<Deck>,
    onOpen: () -> Unit,
    onSpeak: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleKnown: () -> Unit,
    onAssignDecks: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    // Bấm vào thẻ để mở màn Chi tiết (#10); các nút bên trong vẫn nhận bấm riêng.
    SoftCard(onClick = onOpen, modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(word.text, style = MaterialTheme.typography.titleLarge)
                val subtitle = listOfNotNull(word.phonetic, word.partOfSpeech).joinToString(" · ")
                if (subtitle.isNotEmpty()) {
                    Text(
                        subtitle,
                        style = PhoneticStyle,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(onClick = onAssignDecks) {
                Icon(
                    AppIcons.Label,
                    contentDescription = stringResource(R.string.deck_assign, word.text),
                    tint = if (decks.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                )
            }
            IconToggleButton(
                checked = word.isFavorite,
                onCheckedChange = { onToggleFavorite() },
            ) {
                Icon(
                    if (word.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = stringResource(
                        if (word.isFavorite) R.string.favorite_remove else R.string.favorite_add,
                        word.text,
                    ),
                    tint = if (word.isFavorite) Heart else MaterialTheme.colorScheme.outline,
                )
            }
        }
        Text(word.definition, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
        word.example?.let {
            Text(
                stringResource(R.string.detail_example, it),
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (decks.isNotEmpty()) {
            FlowRow(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) { decks.forEach { Pill(it.name) } }
        }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            KnownToggle(word.text, word.isKnown, onToggleKnown)
            Spacer(Modifier.weight(1f))
            // Mỗi nút chiếm vùng bấm 48dp (vòng tròn 36dp ở giữa) nên không cần thêm khoảng cách.
            Row {
                CircleIconButton(AppIcons.VolumeUp, stringResource(R.string.saved_speak, word.text), onSpeak, size = 36.dp)
                CircleIconButton(Icons.Outlined.Edit, stringResource(R.string.saved_edit, word.text), onEdit, size = 36.dp)
                CircleIconButton(Icons.Outlined.Delete, stringResource(R.string.saved_delete, word.text), onDelete, size = 36.dp)
            }
        }
    }
}

/** "Đã biết" (xanh, có dấu tích) / "Chưa nhớ" (xám); bấm để đổi. */
@Composable
private fun KnownToggle(word: String, known: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // TalkBack đọc tên cố định "Đã biết <từ>" kèm trạng thái bật/tắt; chữ "Chưa nhớ" chỉ để nhìn.
    val description = stringResource(R.string.saved_known_toggle, word)
    Row(
        Modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .clip(RoundedCornerShape(50))
            .background(if (known) colors.tertiaryContainer else colors.surfaceVariant)
            // Đặt trước toggleable để thay semantics của nó (và của chữ bên trong) bằng bộ dưới đây.
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Switch
                toggleableState = ToggleableState(known)
                onClick { onToggle(); true }
            }
            .toggleable(value = known, role = Role.Switch, onValueChange = { onToggle() })
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (known) {
            Icon(Icons.Default.Check, contentDescription = null, Modifier.size(16.dp), tint = colors.onTertiaryContainer)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            stringResource(if (known) R.string.saved_known else R.string.saved_learning),
            style = MaterialTheme.typography.labelMedium,
            color = if (known) colors.onTertiaryContainer else colors.onSurfaceVariant,
        )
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
    Column(Modifier.padding(bottom = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                text = stringResource(R.string.saved_study_flashcard),
                onClick = onStudyFlashcard,
                icon = AppIcons.Layers,
                height = 48.dp,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                text = stringResource(R.string.saved_study_quiz),
                onClick = onStudyQuiz,
                enabled = canQuiz,
                outlined = true,
                icon = AppIcons.CheckBox,
                height = 48.dp,
                modifier = Modifier.weight(1f),
            )
        }
        if (!canQuiz) {
            Text(
                stringResource(R.string.saved_study_quiz_min, StudyRules.QUIZ_MIN_WORDS),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

private val previewWords = listOf(
    Word("hello", "/həˈləʊ/", "exclamation", "Used as a greeting.", "hello there!", isFavorite = true),
    Word("resilient", "/rɪˈzɪliənt/", "adjective", "Able to recover quickly.", null, isKnown = true),
)

@Composable
private fun PreviewContent(state: SavedUiState) {
    VocabBuilderTheme {
        AppBackground {
            SavedScreenContent(
                state = state,
                onQueryChange = {}, onFilterChange = {}, onClearFilters = {}, onSpeak = {},
                onToggleFavorite = {}, onToggleKnown = {}, onUpdate = { _, _, _ -> }, onDelete = {},
            )
        }
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun SavedScreenPreview() {
    PreviewContent(SavedUiState(counts = WordCounts(2, 1, 1), list = SavedListState.Content(previewWords)))
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun SavedScreenEmptyPreview() {
    PreviewContent(SavedUiState(list = SavedListState.NoWords))
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun SavedScreenOneWordPreview() {
    PreviewContent(SavedUiState(counts = WordCounts(1, 0, 1), list = SavedListState.Content(previewWords.take(1))))
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun SavedScreenNoMatchPreview() {
    PreviewContent(
        SavedUiState(query = "xyz", counts = WordCounts(2, 1, 1), list = SavedListState.NoMatches),
    )
}
