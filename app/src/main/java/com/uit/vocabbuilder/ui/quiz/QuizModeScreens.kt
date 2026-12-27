package com.uit.vocabbuilder.ui.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.SpeechStatus
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.common.KitHeader
import com.uit.vocabbuilder.ui.common.LoadingState
import com.uit.vocabbuilder.ui.common.MessageState
import com.uit.vocabbuilder.ui.common.PillButton
import com.uit.vocabbuilder.ui.common.SoftCard
import com.uit.vocabbuilder.ui.common.StudyRules
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

/** Tab Trắc nghiệm: chọn chế độ rồi mở màn làm bài tương ứng. */
@Composable
fun QuizModeScreen(onOpen: (QuizMode) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        KitHeader(title = stringResource(R.string.nav_quiz), subtitle = stringResource(R.string.quiz_pick_mode))
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            QuizMode.entries.forEachIndexed { index, mode ->
                PathStop(mode, nodeOnLeft = index % 2 == 0, onClick = { onOpen(mode) })
            }
        }
    }
}

/** Một chặng trên "đường học": nút tròn nổi và thẻ mô tả, đổi bên xen kẽ. */
@Composable
private fun PathStop(mode: QuizMode, nodeOnLeft: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val node: @Composable () -> Unit = {
        Box(
            Modifier
                .size(width = 76.dp, height = 82.dp)
                .background(lerp(primary, Color.Black, 0.3f), CircleShape)
                .padding(bottom = 6.dp)
                .background(primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(mode.icon, contentDescription = null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
    // Cả hàng là một nút để TalkBack đọc một lần.
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (nodeOnLeft) node()
        SoftCard(Modifier.weight(1f)) {
            Text(stringResource(mode.titleRes), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(mode.bodyRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!nodeOnLeft) node()
    }
}

private val QuizMode.icon: ImageVector
    get() = when (this) {
        QuizMode.CHOICE -> AppIcons.CheckBox
        QuizMode.FILL_BLANK -> Icons.Default.Edit
        QuizMode.LISTENING -> AppIcons.VolumeUp
        QuizMode.MATCHING -> Icons.AutoMirrored.Filled.List
    }

/** Màn thấp hơn mức này (xoay ngang, hoặc bàn phím đang mở) thì thu gọn thanh đầu. */
private val COMPACT_HEADER_BELOW = 480.dp

/** Phần thân thấp hơn mức này thì không đủ chỗ vừa ghim nút vừa hiện ô nhập: nút cuộn cùng nội dung. */
private val PIN_BUTTONS_FROM = 260.dp

/**
 * Khung chung của các màn làm bài: thanh đầu có nút quay lại. Đang làm dở ([inProgress]) thì hỏi lại trước
 * khi thoát, vì bài chưa xong không được lưu. [content] nhận hành động thoát (cũng hỏi lại như nút quay lại).
 */
@Composable
internal fun QuizFrame(
    title: String,
    inProgress: Boolean,
    onBack: () -> Unit,
    content: @Composable (exit: () -> Unit) -> Unit,
) {
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    val exit = { if (inProgress) confirmExit = true else onBack() }
    BackHandler(enabled = inProgress) { confirmExit = true }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < COMPACT_HEADER_BELOW
        Column(Modifier.fillMaxSize()) {
            KitHeader(
                title = title,
                onBack = exit,
                backDescription = stringResource(R.string.detail_back),
                compact = compact,
            )
            Box(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = if (compact) 8.dp else 0.dp)) { content(exit) }
        }
    }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(stringResource(R.string.quiz_exit_title)) },
            text = { Text(stringResource(R.string.quiz_exit_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmExit = false
                    onBack()
                }) { Text(stringResource(R.string.quiz_exit), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmExit = false }) { Text(stringResource(R.string.quiz_exit_stay)) }
            },
        )
    }
}

@Composable
private fun NotEnough(title: String, body: String, onSearchWords: () -> Unit) {
    MessageState(icon = AppIcons.CheckBox, title = title, body = body, modifier = Modifier.fillMaxSize()) {
        PillButton(stringResource(R.string.saved_empty_action), onClick = onSearchWords, height = 48.dp)
    }
}

// ---- Gõ từ (điền chỗ trống / nghe) ----

@Composable
fun TypingQuizScreen(
    mode: QuizMode,
    vm: TypingQuizViewModel,
    speaker: Speaker,
    onBack: () -> Unit,
    onSearchWords: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val speech by speaker.status.collectAsStateWithLifecycle()
    val playing = state as? TypingQuizState.Playing
    if (mode == QuizMode.LISTENING && playing != null) {
        // Đọc một lần khi sang câu mới; xoay máy giữa câu thì không đọc lại. Đọc lỗi thì đọc lại khi máy sẵn sàng.
        var spokenIndex by rememberSaveable(playing.questions) { mutableStateOf(-1) }
        LaunchedEffect(playing.index, playing.questions, speech) {
            if (speech == SpeechStatus.UNAVAILABLE) {
                spokenIndex = -1
            } else if (speech == SpeechStatus.READY && playing.answer == null && spokenIndex != playing.index) {
                spokenIndex = playing.index
                speaker.speak(playing.question.word)
            }
        }
    }
    TypingQuizContent(
        mode = mode,
        state = state,
        // Chỉ chế độ nghe mới phụ thuộc vào giọng đọc.
        speech = if (mode == QuizMode.LISTENING) speech else SpeechStatus.READY,
        onSubmit = vm::submit,
        onSkip = vm::skip,
        onNext = vm::next,
        onRestart = vm::start,
        onSpeak = speaker::speak,
        onRecheckSpeech = speaker::recheck,
        onBack = onBack,
        onSearchWords = onSearchWords,
    )
}

@Composable
fun TypingQuizContent(
    mode: QuizMode,
    state: TypingQuizState,
    speech: SpeechStatus,
    onSubmit: (String) -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onRestart: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecheckSpeech: () -> Unit,
    onBack: () -> Unit,
    onSearchWords: () -> Unit,
) {
    val inProgress = state is TypingQuizState.Playing && state.answers.isNotEmpty()
    QuizFrame(stringResource(mode.titleRes), inProgress, onBack) { exit ->
        when (state) {
            TypingQuizState.Loading, TypingQuizState.Saving -> LoadingState()
            TypingQuizState.NotEnough -> NotEnough(
                stringResource(R.string.quiz_typing_not_enough_title),
                stringResource(if (mode == QuizMode.FILL_BLANK) R.string.quiz_fill_not_enough else R.string.quiz_typing_not_enough),
                onSearchWords,
            )
            is TypingQuizState.Playing -> when {
                // Đã trả lời thì vẫn cho xem kết quả câu đó.
                speech == SpeechStatus.READY || state.answer != null ->
                    TypingPlaying(state, onSubmit, onSkip, onNext, onSpeak)
                speech == SpeechStatus.CHECKING -> LoadingState()
                else -> NoVoice(onRecheckSpeech, exit)
            }
            is TypingQuizState.Done -> Finished(state.result, onRestart)
        }
    }
}

/** Máy không đọc được tiếng Anh: không cho làm tiếp, vì đoán mò sẽ làm sai lệch thống kê. */
@Composable
private fun NoVoice(onRetry: () -> Unit, onExit: () -> Unit) {
    MessageState(
        icon = AppIcons.VolumeUp,
        title = stringResource(R.string.quiz_no_voice_title),
        body = stringResource(R.string.quiz_no_voice_body),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PillButton(stringResource(R.string.detail_retry), onClick = onRetry, height = 48.dp)
            TextButton(onClick = onExit) { Text(stringResource(R.string.detail_back)) }
        }
    }
}

@Composable
private fun TypingPlaying(
    state: TypingQuizState.Playing,
    onSubmit: (String) -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    val q = state.question
    val answered = state.answer != null
    var text by rememberSaveable(state.index, state.questions) { mutableStateOf("") }
    val scroll = rememberScrollState()
    val buttons: @Composable () -> Unit = {
        TypingButtons(state, canCheck = text.isNotBlank(), onCheck = { onSubmit(text) }, onSkip, onNext)
    }
    val field = remember { BringIntoViewRequester() }
    var fieldFocused by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Bàn phím mở làm màn thấp lại (xoay ngang): cuộn để ô đang nhập không bị che.
        // Trả lời rồi thì thôi: ô vẫn còn focus, cuộn về nó sẽ che mất kết quả.
        LaunchedEffect(maxHeight, fieldFocused, answered) { if (fieldFocused && !answered) field.bringIntoView() }
        // Nút nằm ngoài vùng cuộn để luôn thấy được khi bàn phím đang mở; màn quá thấp thì ưu tiên ô nhập. Ô nhập
        // phải ở nguyên một chỗ trong cây Compose, không thì mở bàn phím làm nó mất focus.
        val pinned = maxHeight >= PIN_BUTTONS_FROM
        if (!pinned) {
            // Trả lời xong thì kết quả và nút sang câu nằm cuối vùng cuộn.
            LaunchedEffect(answered) { if (answered) scroll.animateScrollTo(scroll.maxValue) }
        }
        Column(Modifier.fillMaxSize().padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.quiz_progress, state.index + 1, state.questions.size),
                    style = MaterialTheme.typography.titleMedium,
                )
                LinearProgressIndicator(progress = { (state.index + 1f) / state.questions.size }, modifier = Modifier.fillMaxWidth())
                if (q.sentence != null) {
                    Text(q.sentence, style = MaterialTheme.typography.titleLarge)
                } else {
                    PillButton(
                        stringResource(R.string.quiz_listen_again),
                        onClick = { onSpeak(q.word) },
                        outlined = true,
                        icon = AppIcons.VolumeUp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(
                    stringResource(R.string.quiz_hint, q.hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.quiz_type_word)) },
                    readOnly = answered,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        // Bàn phím không được tự sửa / gợi ý đúng từ đang hỏi.
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit(text) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(field)
                        .onFocusChanged { fieldFocused = it.isFocused },
                )
                if (!pinned) buttons()
            }
            if (pinned) buttons()
        }
    }
}

/** Nút Kiểm tra / Không biết, hoặc kết quả và nút sang câu khi đã trả lời. */
@Composable
private fun TypingButtons(
    state: TypingQuizState.Playing,
    canCheck: Boolean,
    onCheck: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
) {
    val q = state.question
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.answer == null) {
            PillButton(
                stringResource(R.string.quiz_check),
                onClick = onCheck,
                enabled = canCheck,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.quiz_skip)) }
        } else {
            Text(
                if (state.isCorrect) {
                    stringResource(R.string.quiz_correct)
                } else {
                    stringResource(R.string.quiz_correct_answer, q.word)
                },
                color = if (state.isCorrect) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            PillButton(
                stringResource(if (state.isLast) R.string.quiz_finish else R.string.quiz_next),
                onClick = onNext,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ---- Nối từ với nghĩa ----

@Composable
fun MatchingQuizScreen(vm: MatchingQuizViewModel, onBack: () -> Unit, onSearchWords: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    MatchingQuizContent(state, vm::selectWord, vm::selectDefinition, vm::finish, vm::start, onBack, onSearchWords)
}

@Composable
fun MatchingQuizContent(
    state: MatchingQuizState,
    onWord: (String) -> Unit,
    onDefinition: (String) -> Unit,
    onFinish: () -> Unit,
    onRestart: () -> Unit,
    onBack: () -> Unit,
    onSearchWords: () -> Unit,
) {
    val inProgress = state is MatchingQuizState.Playing && state.answers.isNotEmpty()
    QuizFrame(stringResource(R.string.quiz_mode_matching), inProgress, onBack) {
        when (state) {
            MatchingQuizState.Loading, MatchingQuizState.Saving -> LoadingState()
            MatchingQuizState.NotEnough -> NotEnough(
                stringResource(R.string.quiz_not_enough_title),
                stringResource(R.string.quiz_matching_not_enough, StudyRules.QUIZ_MIN_WORDS),
                onSearchWords,
            )
            is MatchingQuizState.Playing -> MatchingPlaying(state, onWord, onDefinition, onFinish)
            is MatchingQuizState.Done -> Finished(state.result, onRestart)
        }
    }
}

@Composable
private fun MatchingPlaying(
    state: MatchingQuizState.Playing,
    onWord: (String) -> Unit,
    onDefinition: (String) -> Unit,
    onFinish: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(
                when {
                    state.isComplete -> R.string.quiz_matching_done
                    state.wrongDefinition != null -> R.string.quiz_matching_wrong
                    else -> R.string.quiz_matching_help
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = if (state.wrongDefinition != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        state.pairs.zip(state.definitions).forEach { (pair, definition) ->
            // Hai ô cùng hàng cao bằng nhau; nghĩa dài thì cả hàng cao lên thay vì bị cắt.
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(
                    text = pair.word,
                    look = when {
                        pair.word in state.matched -> TileLook.MATCHED
                        pair.word == state.selectedWord -> TileLook.SELECTED
                        else -> TileLook.IDLE
                    },
                    onClick = { onWord(pair.word) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                Tile(
                    text = definition,
                    look = when {
                        state.isMatched(definition) -> TileLook.MATCHED
                        definition == state.wrongDefinition -> TileLook.WRONG
                        else -> TileLook.IDLE
                    },
                    onClick = { onDefinition(definition) },
                    modifier = Modifier.weight(1.7f).fillMaxHeight(),
                )
            }
        }
        if (state.isComplete) {
            PillButton(stringResource(R.string.quiz_finish), onClick = onFinish, modifier = Modifier.fillMaxWidth())
        }
    }
}

private enum class TileLook { IDLE, SELECTED, MATCHED, WRONG }

@Composable
private fun Tile(text: String, look: TileLook, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, content, border) = when (look) {
        TileLook.IDLE -> Triple(colors.surface, colors.onSurface, colors.outlineVariant)
        TileLook.SELECTED -> Triple(colors.primaryContainer, colors.onPrimaryContainer, colors.primary)
        TileLook.MATCHED -> Triple(colors.tertiaryContainer, colors.onTertiaryContainer, colors.tertiaryContainer)
        TileLook.WRONG -> Triple(colors.errorContainer, colors.onErrorContainer, colors.error)
    }
    // Màu không phải dấu hiệu duy nhất: ô đã nối có dấu tích và TalkBack đọc trạng thái.
    val stateText = when (look) {
        TileLook.MATCHED -> stringResource(R.string.quiz_tile_matched)
        TileLook.WRONG -> stringResource(R.string.quiz_tile_wrong)
        else -> null
    }
    Surface(
        onClick = onClick,
        enabled = look != TileLook.MATCHED,
        shape = MaterialTheme.shapes.small,
        color = container,
        contentColor = content,
        border = BorderStroke(1.5.dp, border),
        modifier = modifier.heightIn(min = 56.dp).semantics {
            selected = look == TileLook.SELECTED
            stateText?.let { stateDescription = it }
        },
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (look == TileLook.MATCHED) Icon(Icons.Default.Check, contentDescription = null, Modifier.size(18.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ModePreview() = VocabBuilderTheme { QuizModeScreen {} }

@Preview(showBackground = true)
@Composable
private fun FillBlankPreview() = VocabBuilderTheme {
    val q = TypingQuestion("resilient", "She is _____ and never gives up.", "Able to recover quickly.")
    TypingQuizContent(
        QuizMode.FILL_BLANK,
        TypingQuizState.Playing(listOf(q, q), answer = QuizAnswerInput("resilient", "resilent", "resilient")),
        SpeechStatus.READY,
        {}, {}, {}, {}, {}, {}, {}, {},
    )
}

@Preview(showBackground = true)
@Composable
private fun MatchingPreview() = VocabBuilderTheme {
    val pairs = listOf(MatchPair("apple", "A round fruit."), MatchPair("cat", "A small animal."), MatchPair("run", "To move fast."))
    MatchingQuizContent(
        MatchingQuizState.Playing(pairs, pairs.map { it.definition }.reversed(), selectedWord = "cat", matched = setOf("apple")),
        {}, {}, {}, {}, {}, {},
    )
}
