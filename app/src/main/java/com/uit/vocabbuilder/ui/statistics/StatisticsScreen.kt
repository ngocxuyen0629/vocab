package com.uit.vocabbuilder.ui.statistics

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.common.KitHeader
import com.uit.vocabbuilder.ui.common.LoadingState
import com.uit.vocabbuilder.ui.common.MessageState
import com.uit.vocabbuilder.ui.common.PillButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.model.QuizAnswer
import com.uit.vocabbuilder.domain.model.QuizSession
import com.uit.vocabbuilder.domain.model.QuizStats
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordQuizStats
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import kotlin.math.roundToInt

private fun percent(ratio: Float): Int = (ratio * 100).roundToInt()

private fun ago(time: Long): String =
    DateUtils.getRelativeTimeSpanString(time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()

@Composable
fun StatisticsScreen(vm: StatisticsViewModel, onOpenSession: (Long) -> Unit, onStartQuiz: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.refreshStreak()
        onPauseOrDispose { }
    }
    StatisticsScreenContent(state, onOpenSession, onStartQuiz, onClearHistory = vm::clearHistory)
}

@Composable
fun StatisticsScreenContent(
    state: StatisticsUiState,
    onOpenSession: (Long) -> Unit,
    onStartQuiz: () -> Unit,
    onClearHistory: () -> Unit,
) {
    if (state.loading) {
        Column(Modifier.fillMaxSize()) {
            KitHeader(title = stringResource(R.string.stats_title))
            LoadingState()
        }
        return
    }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
    KitHeader(title = stringResource(R.string.stats_title))
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { StreakCard(state.streakDays) }
        item { NotebookCard(state.counts, state.knownRatio) }
        item { QuizCard(state.stats) }
        item { NewWordsCard(state.progress.newWordsByWeek) }
        item { BoxesCard(state.progress.wordsByBox) }
        item { AccuracyCard(state.progress.accuracyByDay, state.progress.accuracyByWeek) }

        if (state.sessions.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.stats_no_quiz), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onStartQuiz) { Text(stringResource(R.string.stats_start_quiz)) }
                }
            }
        } else {
            if (state.weakWords.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.stats_weak_words)) }
                items(state.weakWords, key = { "weak-" + it.text }) { WeakWordRow(it) }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(stringResource(R.string.stats_history), Modifier.weight(1f))
                    TextButton(onClick = { confirmClear = true }) { Text(stringResource(R.string.history_clear)) }
                }
            }
            items(state.sessions, key = { it.id }) { SessionRow(it) { onOpenSession(it.id) } }
        }
    }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.stats_clear_title)) },
            text = { Text(stringResource(R.string.stats_clear_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    confirmClear = false
                }) { Text(stringResource(R.string.history_clear), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.dialog_cancel)) } },
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier)
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}

@Composable
private fun NotebookCard(counts: WordCounts, knownRatio: Float) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(stringResource(R.string.stats_notebook))
            Row {
                StatTile(counts.total.toString(), stringResource(R.string.stats_words), Modifier.weight(1f))
                StatTile(counts.known.toString(), stringResource(R.string.stats_known), Modifier.weight(1f))
                StatTile(counts.learning.toString(), stringResource(R.string.stats_learning), Modifier.weight(1f))
                StatTile(counts.favorite.toString(), stringResource(R.string.stats_favorite), Modifier.weight(1f))
            }
            LinearProgressIndicator(progress = { knownRatio }, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.stats_known_ratio, percent(knownRatio)), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun QuizCard(stats: QuizStats) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(stringResource(R.string.stats_quiz))
            Row {
                StatTile(stats.sessionCount.toString(), stringResource(R.string.stats_sessions), Modifier.weight(1f))
                StatTile("${percent(stats.accuracy)}%", stringResource(R.string.stats_accuracy), Modifier.weight(1f))
                StatTile(stats.wordsPracticed.toString(), stringResource(R.string.stats_words_practiced), Modifier.weight(1f))
            }
            if (stats.sessionCount > 0) {
                Text(
                    stringResource(R.string.stats_answers, stats.correctCount, stats.totalQuestions),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            stats.lastFinishedAt?.let {
                Text(stringResource(R.string.stats_last, ago(it)), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun WeakWordRow(word: WordQuizStats) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(word.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            stringResource(R.string.stats_wrong_of, word.wrongCount, word.attempts),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SessionRow(session: QuizSession, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.stats_score, session.correctCount, session.totalQuestions),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(ago(session.finishedAt), style = MaterialTheme.typography.bodySmall)
            }
            Text("${percent(session.accuracy)}%", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Xem lại từng câu của một bài đã làm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizSessionScreen(vm: QuizSessionViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            KitHeader(
                title = stringResource(R.string.stats_session_title),
                onBack = onBack,
                backDescription = stringResource(R.string.detail_back),
            )
        },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                SessionDetailState.Loading -> LoadingState()
                SessionDetailState.Missing -> MessageState(
                    icon = AppIcons.BarChart,
                    title = stringResource(R.string.stats_session_missing),
                    body = stringResource(R.string.stats_session_missing_body),
                    modifier = Modifier.fillMaxSize(),
                ) { PillButton(stringResource(R.string.detail_back), onClick = onBack, height = 48.dp) }
                is SessionDetailState.Loaded -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Text(
                            stringResource(R.string.stats_score, s.detail.session.correctCount, s.detail.session.totalQuestions),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(ago(s.detail.session.finishedAt), style = MaterialTheme.typography.bodySmall)
                    }
                    items(s.detail.answers, key = { it.position }) { AnswerRow(it) }
                }
            }
        }
    }
}

@Composable
private fun AnswerRow(answer: QuizAnswer) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(
                stringResource(if (answer.isCorrect) R.string.stats_answer_right else R.string.stats_answer_wrong, answer.position + 1, answer.text),
                style = MaterialTheme.typography.titleMedium,
                color = if (answer.isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
            if (!answer.isCorrect) Text(stringResource(R.string.stats_your_answer, answer.chosenAnswer))
            Text(stringResource(R.string.stats_correct_answer, answer.correctAnswer))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StatisticsPreview() {
    VocabBuilderTheme {
        StatisticsScreenContent(
            StatisticsUiState(
                loading = false,
                counts = WordCounts(total = 40, known = 25, favorite = 6),
                stats = QuizStats(sessionCount = 3, totalQuestions = 30, correctCount = 22, wordsPracticed = 18, lastFinishedAt = 0L),
                weakWords = listOf(WordQuizStats("resilient", 3, 0), WordQuizStats("ubiquitous", 2, 1)),
                sessions = listOf(QuizSession(1, 0L, 0L, 10, 8), QuizSession(2, 0L, 0L, 10, 6)),
            ),
            onOpenSession = {}, onStartQuiz = {}, onClearHistory = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StatisticsEmptyPreview() {
    VocabBuilderTheme {
        StatisticsScreenContent(StatisticsUiState(loading = false), onOpenSession = {}, onStartQuiz = {}, onClearHistory = {})
    }
}
