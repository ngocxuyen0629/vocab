package com.uit.vocabbuilder.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.common.LoadingState
import com.uit.vocabbuilder.ui.common.MessageState
import com.uit.vocabbuilder.ui.common.PillButton
import com.uit.vocabbuilder.ui.common.StudyRules
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun QuizScreen(vm: QuizViewModel, speaker: Speaker, onSearchWords: () -> Unit, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.refreshIfNotEnough()
        onPauseOrDispose { }
    }
    QuizScreenContent(
        state = state,
        onPick = vm::pick,
        onNext = vm::next,
        onRestart = vm::start,
        onSpeak = speaker::speak,
        onSearchWords = onSearchWords,
        onBack = onBack,
    )
}

@Composable
fun QuizScreenContent(
    state: QuizState,
    onPick: (String) -> Unit,
    onNext: () -> Unit,
    onRestart: () -> Unit,
    onSpeak: (String) -> Unit,
    onSearchWords: () -> Unit,
    onBack: () -> Unit,
) {
    val inProgress = state is QuizState.Playing && state.answers.isNotEmpty()
    QuizFrame(stringResource(R.string.quiz_mode_choice), inProgress, onBack) {
        when (state) {
            QuizState.Loading, QuizState.Saving -> LoadingState()
            is QuizState.NotEnough -> MessageState(
                icon = AppIcons.CheckBox,
                modifier = Modifier.fillMaxSize(),
                title = stringResource(R.string.quiz_not_enough_title),
                // Đủ số từ mà vẫn không ra được câu: các từ đều cùng nghĩa nên không có đáp án sai.
                body = if (state.wordCount >= StudyRules.QUIZ_MIN_WORDS) {
                    stringResource(R.string.quiz_same_meaning)
                } else {
                    stringResource(R.string.saved_study_quiz_min, StudyRules.QUIZ_MIN_WORDS)
                },
            ) { PillButton(stringResource(R.string.saved_empty_action), onClick = onSearchWords, height = 48.dp) }
            is QuizState.Playing -> Playing(state, onPick, onNext, onSpeak)
            is QuizState.Finished -> Finished(state, onRestart)
        }
    }
}

@Composable
private fun Playing(state: QuizState.Playing, onPick: (String) -> Unit, onNext: () -> Unit, onSpeak: (String) -> Unit) {
    val q = state.question
    // Cuộn được: nghĩa dài hoặc cỡ chữ lớn không đẩy nút "Câu tiếp" ra ngoài màn hình.
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.quiz_progress, state.index + 1, state.questions.size),
            style = MaterialTheme.typography.titleMedium,
        )
        LinearProgressIndicator(
            // Tính cả câu đang làm (giống Thẻ lật): câu cuối là đầy.
            progress = { (state.index + 1f) / state.questions.size },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.quiz_question, q.word), style = MaterialTheme.typography.titleLarge)
                q.phonetic?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
            FilledTonalIconButton(onClick = { onSpeak(q.word) }) {
                Icon(AppIcons.VolumeUp, stringResource(R.string.saved_speak, q.word))
            }
        }
        val answered = state.picked != null
        q.options.forEach { option ->
            val colors = when {
                !answered -> ButtonDefaults.outlinedButtonColors()
                option == q.correct -> ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    disabledContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    disabledContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                option == state.picked -> ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    disabledContainerColor = MaterialTheme.colorScheme.errorContainer,
                    disabledContentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
                else -> ButtonDefaults.outlinedButtonColors()
            }
            OutlinedButton(
                onClick = { onPick(option) },
                enabled = !answered,
                colors = colors,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(option, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth()) }
        }
        if (answered) {
            Text(
                stringResource(if (state.picked == q.correct) R.string.quiz_correct else R.string.quiz_wrong),
                color = if (state.picked == q.correct) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.titleMedium,
            )
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (state.isLast) R.string.quiz_finish else R.string.quiz_next))
            }
        }
    }
}

@Composable
internal fun Finished(state: QuizState.Finished, onRestart: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(stringResource(R.string.quiz_result_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.quiz_result_score, state.correct, state.total),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (!state.saved) {
                Text(stringResource(R.string.quiz_save_failed), color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.quiz_restart)) }
            if (state.wrong.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.quiz_review_wrong), style = MaterialTheme.typography.titleMedium)
            }
        }
        items(state.wrong) { WrongAnswer(it) }
    }
}

@Composable
private fun WrongAnswer(answer: QuizAnswerInput) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(answer.text, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.quiz_your_answer, answer.chosenAnswer), color = MaterialTheme.colorScheme.error)
            Text(stringResource(R.string.quiz_correct_answer, answer.correctAnswer), color = MaterialTheme.colorScheme.primary)
        }
    }
}

private val previewQuestion = QuizQuestion(
    "resilient", "/rɪˈzɪliənt/", "Able to recover quickly.",
    listOf("A fruit.", "Able to recover quickly.", "An animal.", "Used as a greeting."),
)

@Composable
private fun Preview(state: QuizState) {
    VocabBuilderTheme {
        QuizScreenContent(state, onPick = {}, onNext = {}, onRestart = {}, onSpeak = {}, onSearchWords = {}, onBack = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun QuizPlayingPreview() = Preview(QuizState.Playing(listOf(previewQuestion, previewQuestion)))

@Preview(showBackground = true)
@Composable
private fun QuizAnsweredPreview() = Preview(
    QuizState.Playing(
        listOf(previewQuestion),
        picked = "A fruit.",
        answers = listOf(QuizAnswerInput("resilient", "A fruit.", "Able to recover quickly.")),
    ),
)

@Preview(showBackground = true)
@Composable
private fun QuizFinishedPreview() = Preview(
    QuizState.Finished(7, 10, listOf(QuizAnswerInput("resilient", "A fruit.", "Able to recover quickly.")), saved = true),
)
