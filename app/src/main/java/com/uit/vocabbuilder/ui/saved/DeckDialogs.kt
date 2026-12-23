package com.uit.vocabbuilder.ui.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.domain.model.DeckResult
import kotlinx.coroutines.launch

/** Thao tác với bộ từ; các hàm suspend trả kết quả để hộp thoại báo lỗi ngay tại ô nhập. */
class DeckActions(
    val onSelect: (Long?) -> Unit = {},
    val onAssign: (word: String, deckIds: Set<Long>) -> Unit = { _, _ -> },
    val create: suspend (String) -> DeckResult = { DeckResult.Failed },
    val rename: suspend (Long, String) -> DeckResult = { _, _ -> DeckResult.Failed },
    val delete: suspend (Long) -> Boolean = { false },
)

/** Tích chọn các bộ của một từ; có thể tạo bộ mới ngay tại đây. */
@Composable
internal fun AssignDecksDialog(
    word: String,
    decks: List<Deck>,
    current: Set<Long>,
    actions: DeckActions,
    onDismiss: () -> Unit,
) {
    var checked by rememberSaveable(word) { mutableStateOf(current.toList()) }
    val newDeck = rememberDeckNameState()
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.deck_assign_title, word)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DeckCheckList(decks, checked, onChange = { checked = it }, create = actions.create, newDeck = newDeck)
            }
        },
        confirmButton = {
            TextButton(enabled = !newDeck.saving, onClick = {
                scope.launch {
                    // Tên đã gõ mà chưa bấm "Tạo" thì tạo luôn; không tạo được thì giữ hộp thoại để hiện lỗi.
                    val ids = newDeck.addPending(checked, actions.create) ?: return@launch
                    actions.onAssign(word, ids.toSet())
                    onDismiss()
                }
            }) { Text(stringResource(R.string.edit_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) } },
    )
}

/** Thân của [AssignDecksDialog]; bộ vừa tạo được tích sẵn. */
@Composable
internal fun ColumnScope.DeckCheckList(
    decks: List<Deck>,
    checked: List<Long>,
    onChange: (List<Long>) -> Unit,
    create: suspend (String) -> DeckResult,
    newDeck: DeckNameState = rememberDeckNameState(),
) {
    decks.forEach { deck ->
        val selected = deck.id in checked
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(selected, role = Role.Checkbox) {
                    onChange(if (it) checked + deck.id else checked - deck.id)
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = selected, onCheckedChange = null)
            Spacer(Modifier.width(12.dp))
            Text(deck.name)
        }
    }
    DeckNameField(
        label = stringResource(R.string.deck_new_name),
        action = stringResource(R.string.deck_create),
        submit = create,
        state = newDeck,
        onSaved = { id -> onChange(checked + id) },
    )
}

/** Tạo, đổi tên, xóa bộ. */
@Composable
internal fun ManageDecksDialog(decks: List<Deck>, actions: DeckActions, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.deck_manage)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) { DeckList(decks, actions) }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_done)) } },
    )
}

/** Thân của [ManageDecksDialog]. */
@Composable
internal fun ColumnScope.DeckList(decks: List<Deck>, actions: DeckActions) {
    var renamingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteFailed by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    decks.forEach { deck ->
        if (deck.id == renamingId) {
            DeckNameField(
                label = stringResource(R.string.deck_rename_label),
                action = stringResource(R.string.edit_save),
                state = rememberDeckNameState(deck.name),
                submit = { actions.rename(deck.id, it) },
                onSaved = { renamingId = null },
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(deck.name)
                    Text(
                        stringResource(R.string.saved_count, deck.wordCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { renamingId = deck.id }) {
                    Icon(Icons.Outlined.Edit, stringResource(R.string.deck_rename, deck.name))
                }
                IconButton(onClick = { deletingId = deck.id }) {
                    Icon(Icons.Outlined.Delete, stringResource(R.string.deck_delete, deck.name))
                }
            }
        }
    }
    if (deleteFailed) {
        Text(stringResource(R.string.deck_error_failed), color = MaterialTheme.colorScheme.error)
    }
    DeckNameField(
        label = stringResource(R.string.deck_new_name),
        action = stringResource(R.string.deck_create),
        submit = actions.create,
    )

    decks.firstOrNull { it.id == deletingId }?.let { deck ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            title = { Text(stringResource(R.string.deck_delete_title, deck.name)) },
            text = { Text(stringResource(R.string.deck_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    deletingId = null
                    scope.launch { deleteFailed = !actions.delete(deck.id) }
                }) { Text(stringResource(R.string.delete_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingId = null }) { Text(stringResource(R.string.dialog_cancel)) }
            },
        )
    }
}

/** Nội dung ô nhập tên bộ, tách khỏi ô để nút Lưu của hộp thoại cũng dùng được. */
internal class DeckNameState(initial: String = "") {
    var name by mutableStateOf(initial)
        private set
    var error by mutableStateOf<DeckResult?>(null)
        private set
    var saving by mutableStateOf(false)
        private set

    fun onNameChange(value: String) {
        name = value
        error = null
    }

    /** Gửi tên đang gõ; trả id và xóa ô nếu lưu được, null và đặt [error] nếu không. */
    suspend fun submit(action: suspend (String) -> DeckResult): Long? {
        if (saving) return null
        saving = true
        val result = try {
            action(name)
        } finally {
            saving = false
        }
        if (result is DeckResult.Saved) {
            onNameChange("")
            return result.id
        }
        error = result
        return null
    }

    /** [checked] cộng bộ có tên đang gõ dở (nếu có); null nếu không tạo được bộ đó. */
    suspend fun addPending(checked: List<Long>, create: suspend (String) -> DeckResult): List<Long>? {
        if (name.isBlank()) return checked
        return submit(create)?.let { checked + it }
    }

    companion object {
        val Saver = Saver<DeckNameState, String>(save = { it.name }, restore = { DeckNameState(it) })
    }
}

@Composable
internal fun rememberDeckNameState(initial: String = ""): DeckNameState =
    rememberSaveable(saver = DeckNameState.Saver) { DeckNameState(initial) }

/** Ô nhập tên bộ kèm nút; lỗi (trống, trùng tên...) hiện ngay dưới ô, lưu xong thì xóa ô. */
@Composable
private fun DeckNameField(
    label: String,
    action: String,
    submit: suspend (String) -> DeckResult,
    state: DeckNameState = rememberDeckNameState(),
    onSaved: (Long) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val errorText = when (state.error) {
        null, is DeckResult.Saved -> null
        DeckResult.InvalidName -> stringResource(R.string.deck_error_invalid, Deck.MAX_NAME_LENGTH)
        DeckResult.NameTaken -> stringResource(R.string.deck_error_taken)
        DeckResult.Failed -> stringResource(R.string.deck_error_failed)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = state.name,
            onValueChange = state::onNameChange,
            label = { Text(label) },
            singleLine = true,
            isError = errorText != null,
            supportingText = errorText?.let { { Text(it) } },
            modifier = Modifier.weight(1f),
        )
        TextButton(
            enabled = state.name.isNotBlank() && !state.saving,
            onClick = { scope.launch { state.submit(submit)?.let(onSaved) } },
        ) { Text(action) }
    }
}
