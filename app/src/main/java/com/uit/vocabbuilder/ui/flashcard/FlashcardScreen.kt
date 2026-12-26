package com.uit.vocabbuilder.ui.flashcard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.key
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.uit.vocabbuilder.ui.common.CircleIconButton
import com.uit.vocabbuilder.ui.common.Pill
import com.uit.vocabbuilder.ui.common.SoftCard
import com.uit.vocabbuilder.ui.theme.PhoneticStyle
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
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Thẻ chiếm phần lớn màn; màn thấp (xoay ngang) thì giữ tối thiểu 260dp và cả cột cuộn được.
        val cardHeight = max(maxHeight - 290.dp, 260.dp)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Progress(state)
            CardStack(state, onFlip, onSpeak, Modifier.fillMaxWidth().height(cardHeight))
            if (state.flipped) word.example?.let { ExampleCard(word.text, it) }
            // Chỉ chấm sau khi đã lật, để người học tự kiểm tra trước khi xem nghĩa.
            val enabled = state.flipped && !state.saving
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RatingButton("\uD83D\uDE1F", stringResource(R.string.flashcard_learning), enabled) { onMark(false) }
                RatingButton("\uD83D\uDE06", stringResource(R.string.saved_known), enabled) { onMark(true) }
            }
        }
    }
}

@Composable
private fun Progress(state: FlashcardState.Studying) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Star, contentDescription = null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.flashcard_progress, state.index + 1, state.cards.size),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        LinearProgressIndicator(
            // Tính cả thẻ đang xem để thẻ cuối là đầy thanh.
            progress = { (state.index + 1f) / state.cards.size },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            drawStopIndicator = {},
        )
        Text(
            stringResource(if (state.scheduled) R.string.flashcard_scheduled else R.string.flashcard_extra_practice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Chồng thẻ: hai lớp mờ phía sau, thẻ trên cùng hơi nghiêng; chạm thì lật quanh trục dọc. */
@Composable
private fun CardStack(
    state: FlashcardState.Studying,
    onFlip: () -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    val sideDesc = stringResource(if (state.flipped) R.string.flashcard_side_back else R.string.flashcard_side_front)
    Box(modifier) {
        Box(Modifier.fillMaxSize().padding(start = 36.dp, end = 36.dp, bottom = 40.dp).background(colors.primary.copy(alpha = 0.22f), shape))
        Box(
            Modifier
                .fillMaxSize()
                .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 24.dp)
                .background(colors.primary.copy(alpha = 0.45f), shape),
        )
        // Sang thẻ mới thì hiện ngay mặt trước, không quay ngược từ thẻ cũ.
        key(state.index) {
            val rotation by animateFloatAsState(if (state.flipped) 180f else 0f, tween(350), label = "flip")
            val back = rotation > 90f
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 10.dp, top = 24.dp, bottom = 8.dp)
                    .graphicsLayer {
                        rotationY = rotation
                        rotationZ = if (back) -3f else 3f
                        cameraDistance = 12 * density
                    }
                    .clip(shape)
                    .background(colors.primary)
                    .clickable(role = Role.Button, onClick = onFlip)
                    .semantics { stateDescription = sideDesc },
            ) {
                // Mặt sau phải lật lại nội dung để chữ không bị ngược.
                CardFace(state.card, back, onSpeak, Modifier.fillMaxSize().graphicsLayer { rotationY = if (back) 180f else 0f })
            }
        }
    }
}

@Composable
private fun CardFace(word: Word, back: Boolean, onSpeak: (String) -> Unit, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onPrimary
    Box(modifier) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 68.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!back) {
                Text(word.text, style = MaterialTheme.typography.displaySmall, color = ink, textAlign = TextAlign.Center)
                word.phonetic?.let {
                    Text(it, style = PhoneticStyle, fontSize = 20.sp, color = ink, textAlign = TextAlign.Center)
                }
                word.partOfSpeech?.let {
                    Spacer(Modifier.height(10.dp))
                    Pill(it, container = ink.copy(alpha = 0.18f), content = ink)
                }
            } else {
                Text(word.definition, style = MaterialTheme.typography.titleLarge, color = ink, textAlign = TextAlign.Center)
            }
        }
        CircleIconButton(
            AppIcons.VolumeUp,
            stringResource(R.string.saved_speak, word.text),
            onClick = { onSpeak(word.text) },
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            size = 48.dp,
            iconSize = 24.dp,
            container = ink.copy(alpha = 0.2f),
            tint = ink,
        )
        Text(
            if (back) word.text else stringResource(R.string.flashcard_tap_to_flip),
            style = MaterialTheme.typography.labelLarge,
            color = ink,
            modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp),
        )
    }
}

/** Câu ví dụ, tô đậm chỗ xuất hiện từ đang học. */
@Composable
private fun ExampleCard(word: String, example: String) {
    val highlight = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
    SoftCard(Modifier.fillMaxWidth()) {
        Text("\uD83D\uDCA1 " + stringResource(R.string.flashcard_example_title), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            buildAnnotatedString {
                append(example)
                var at = example.indexOf(word, ignoreCase = true)
                while (at >= 0 && word.isNotEmpty()) {
                    addStyle(highlight, at, at + word.length)
                    at = example.indexOf(word, at + word.length, ignoreCase = true)
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
        )
    }
}

@Composable
private fun RatingButton(emoji: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // Mặt cười chỉ để trang trí; TalkBack đọc nhãn bên dưới.
            Text(emoji, fontSize = 32.sp, modifier = Modifier.clearAndSetSemantics {})
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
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
