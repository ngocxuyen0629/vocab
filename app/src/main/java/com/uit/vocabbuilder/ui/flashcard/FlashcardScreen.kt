package com.uit.vocabbuilder.ui.flashcard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.common.DeckFilterRow
import com.uit.vocabbuilder.ui.common.KitHeader
import com.uit.vocabbuilder.ui.common.LoadingState
import com.uit.vocabbuilder.ui.common.MessageState
import com.uit.vocabbuilder.ui.common.PillButton
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun FlashcardScreen(vm: FlashcardViewModel, speaker: Speaker, onSearchWords: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val saveFailed by vm.saveFailed.collectAsStateWithLifecycle()
    val decks by vm.decks.collectAsStateWithLifecycle()
    val deckId by vm.deckId.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LifecycleResumeEffect(Unit) {
        vm.refreshIfEmpty()
        onPauseOrDispose { }
    }

    LaunchedEffect(saveFailed) {
        if (!saveFailed) return@LaunchedEffect
        try {
            snackbar.showSnackbar(resources.getString(R.string.flashcard_save_failed))
        } finally {
            vm.onSaveFailedShown()
        }
    }

    FlashcardScreenContent(
        state = state,
        snackbarHostState = snackbar,
        onFlip = vm::flip,
        onMark = vm::mark,
        onSpeak = speaker::speak,
        onRestart = vm::start,
        onSearchWords = onSearchWords,
        decks = decks,
        deckId = deckId,
        onSelectDeck = vm::selectDeck,
    )
}

@Composable
fun FlashcardScreenContent(
    state: FlashcardState,
    onFlip: () -> Unit,
    onMark: (known: Boolean) -> Unit,
    onSpeak: (String) -> Unit,
    onRestart: (WordFilter) -> Unit,
    onSearchWords: () -> Unit,
    decks: List<Deck> = emptyList(),
    deckId: Long? = null,
    onSelectDeck: (Long?) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        topBar = { KitHeader(title = stringResource(R.string.nav_flashcard)) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // Trong suốt để thấy nền của app.
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (decks.isNotEmpty()) DeckFilterRow(decks, deckId, onSelectDeck, Modifier.padding(bottom = 8.dp))
            when (state) {
                FlashcardState.Loading -> LoadingState()
                is FlashcardState.Empty -> MessageState(
                    icon = AppIcons.Layers,
                    modifier = Modifier.fillMaxSize(),
                    title = stringResource(
                        when {
                            state.filter == WordFilter.LEARNING -> R.string.flashcard_no_learning_title
                            state.deckId != null -> R.string.flashcard_empty_deck_title
                            else -> R.string.flashcard_empty_title
                        },
                    ),
                    body = stringResource(
                        when {
                            state.filter == WordFilter.LEARNING -> R.string.flashcard_no_learning_body
                            state.deckId != null -> R.string.flashcard_empty_deck_body
                            else -> R.string.flashcard_empty_body
                        },
                    ),
                ) {
                    if (state.filter == WordFilter.LEARNING) {
                        PillButton(stringResource(R.string.flashcard_restart), onClick = { onRestart(WordFilter.ALL) }, height = 48.dp)
                    } else if (state.deckId != null) {
                        PillButton(stringResource(R.string.flashcard_study_all), onClick = { onSelectDeck(null) }, height = 48.dp)
                    } else {
                        PillButton(stringResource(R.string.saved_empty_action), onClick = onSearchWords, height = 48.dp)
                    }
                }
                is FlashcardState.Studying -> Studying(state, onFlip, onMark, onSpeak)
                is FlashcardState.Finished -> MessageState(
                    icon = Icons.Default.Star,
                    modifier = Modifier.fillMaxSize(),
                    title = stringResource(R.string.flashcard_done_title),
                    body = stringResource(R.string.flashcard_done_body, state.known, state.learning),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onRestart(WordFilter.ALL) }) {
                            Text(stringResource(R.string.flashcard_restart))
                        }
                        if (state.learning > 0) {
                            Button(onClick = { onRestart(WordFilter.LEARNING) }) {
                                Text(stringResource(R.string.flashcard_review_learning))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Studying(
    state: FlashcardState.Studying,
    onFlip: () -> Unit,
    onMark: (known: Boolean) -> Unit,
    onSpeak: (String) -> Unit,
) {
    val word = state.card
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.flashcard_progress, state.index + 1, state.cards.size),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            FilledTonalIconButton(onClick = { onSpeak(word.text) }) {
                Icon(AppIcons.VolumeUp, stringResource(R.string.saved_speak, word.text))
            }
        }
        Text(
            stringResource(if (state.scheduled) R.string.flashcard_scheduled else R.string.flashcard_extra_practice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(
            // Tính cả thẻ đang xem để thẻ cuối là đầy thanh.
            progress = { (state.index + 1f) / state.cards.size },
            modifier = Modifier.fillMaxWidth(),
        )

        val sideDesc = stringResource(if (state.flipped) R.string.flashcard_side_back else R.string.flashcard_side_front)
        Card(
            onClick = onFlip,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics {
                    role = Role.Button
                    stateDescription = sideDesc
                },
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!state.flipped) {
                    Text(word.text, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                    word.phonetic?.let {
                        Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        stringResource(R.string.flashcard_tap_to_flip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    word.partOfSpeech?.let {
                        Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(word.definition, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    word.example?.let {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.detail_example, it),
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Chỉ chấm sau khi đã lật, để người học tự kiểm tra trước khi xem nghĩa.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onMark(false) },
                enabled = state.flipped && !state.saving,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.flashcard_learning)) }
            FilledTonalButton(
                onClick = { onMark(true) },
                enabled = state.flipped && !state.saving,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.Star, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.saved_known))
            }
        }
    }
}

private val previewCards = listOf(
    Word("resilient", "/rɪˈzɪliənt/", "adjective", "Able to recover quickly.", "She is resilient."),
    Word("hello", "/həˈləʊ/", "exclamation", "Used as a greeting.", null),
)

@Composable
private fun Preview(state: FlashcardState) {
    VocabBuilderTheme {
        FlashcardScreenContent(state, onFlip = {}, onMark = {}, onSpeak = {}, onRestart = {}, onSearchWords = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun FlashcardFrontPreview() = Preview(FlashcardState.Studying(previewCards))

@Preview(showBackground = true)
@Composable
private fun FlashcardBackPreview() = Preview(FlashcardState.Studying(previewCards, index = 1, flipped = true, known = 1))

@Preview(showBackground = true)
@Composable
private fun FlashcardDonePreview() = Preview(FlashcardState.Finished(known = 12, learning = 8))

@Preview(showBackground = true)
@Composable
private fun FlashcardEmptyPreview() = Preview(FlashcardState.Empty(WordFilter.ALL))
