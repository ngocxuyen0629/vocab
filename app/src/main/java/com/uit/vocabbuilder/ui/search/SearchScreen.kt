package com.uit.vocabbuilder.ui.search

import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.Color
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.model.SearchRecord
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.common.SoftCard
import com.uit.vocabbuilder.ui.common.CircleIconButton
import com.uit.vocabbuilder.ui.common.Pill
import com.uit.vocabbuilder.ui.navigation.Screen
import com.uit.vocabbuilder.ui.theme.Forest
import com.uit.vocabbuilder.ui.theme.LocalBackgroundColor
import com.uit.vocabbuilder.ui.theme.LocalHeaderColor
import com.uit.vocabbuilder.ui.theme.Sky
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.uit.vocabbuilder.ui.common.PillButton
import com.uit.vocabbuilder.ui.common.SectionLabel
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

private val SUGGESTIONS = listOf("hello", "serendipity", "resilient", "ubiquitous")

/**
 * Màn Home/Search: nhập từ rồi mở màn Chi tiết. Việc tra (loading/lỗi) nằm ở màn Chi tiết
 * để màn này còn được mở lại từ danh sách đã lưu / lịch sử.
 */
@Composable
fun SearchScreen(vm: SearchViewModel, onOpenWord: (String) -> Unit, onOpenSettings: () -> Unit, onOpenTab: (String) -> Unit = {}) {
    val history by vm.history.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val highlights by vm.highlights.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    // Sang ngày mới hoặc vừa học xong ở tab khác thì làm mới từ của ngày và chuỗi ngày.
    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose { }
    }

    SearchScreenContent(
        query = query,
        errorRes = error,
        onQueryChange = {
            query = it
            error = null
            vm.onQueryChange(it)
        },
        onSearch = { raw ->
            when (val result = validateQuery(raw)) {
                is QueryValidation.Valid -> {
                    keyboard?.hide()
                    onOpenWord(result.word)
                }
                QueryValidation.Empty -> error = R.string.search_error_empty
                QueryValidation.Invalid -> error = R.string.search_error_invalid
            }
        },
        suggestions = suggestions,
        highlights = highlights,
        onOpenWordOfDay = { onOpenWord(highlights.wordOfDay) },
        history = history,
        // Từ trong lịch sử là WordDetail.text do từ điển trả về, mở thẳng không cần kiểm tra lại.
        onOpenHistory = { text ->
            keyboard?.hide()
            onOpenWord(text)
        },
        onDeleteHistory = vm::delete,
        onClearHistory = vm::clear,
        onOpenSettings = onOpenSettings,
        onOpenTab = onOpenTab,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreenContent(
    query: String,
    errorRes: Int?,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    suggestions: List<String> = emptyList(),
    highlights: HomeHighlights? = null,
    onOpenWordOfDay: () -> Unit = {},
    history: List<SearchRecord> = emptyList(),
    onOpenHistory: (String) -> Unit = {},
    onDeleteHistory: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenTab: (String) -> Unit = {},
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    // Nền trời chỉ ở phần trên; cả màn cuộn được để không chật khi xoay ngang.
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(LocalHeaderColor.current, LocalBackgroundColor.current), endY = 900f))
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 24.dp)
    ) {
        HomeTopBar(highlights?.streakDays ?: 0, onOpenSettings)
        Greeting()
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.search_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.search_clear))
                    }
                }
            },
            isError = errorRes != null,
            supportingText = errorRes?.let { { Text(stringResource(it)) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Search,
            ),
            keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                errorContainerColor = MaterialTheme.colorScheme.surface,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (query.isNotBlank() && suggestions.isNotEmpty()) {
            AutocompleteList(suggestions, onPick = onSearch)
        }
        Spacer(Modifier.height(8.dp))
        PillButton(stringResource(R.string.search_action), onClick = { onSearch(query) }, modifier = Modifier.fillMaxWidth())

        if (highlights != null) {
            Spacer(Modifier.height(20.dp))
            WordOfDayCard(highlights.wordOfDay, onOpenWordOfDay)
            Spacer(Modifier.height(12.dp))
            StreakCard(highlights.streakDays)
        }

        Spacer(Modifier.height(24.dp))
        QuickPractice(onOpenTab)
        Spacer(Modifier.height(24.dp))
        if (history.isNotEmpty()) {
            HistorySection(history, onOpenHistory, onDeleteHistory, onClearAll = { confirmClear = true })
            Spacer(Modifier.height(24.dp))
        }
        // Gợi ý luôn hiện (kể cả khi đã có lịch sử) để người dùng vẫn có từ mới để bấm thử.
        SectionLabel(stringResource(R.string.search_suggestions))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SUGGESTIONS.forEach { word ->
                SuggestionChip(onClick = { onSearch(word) }, label = { Text(word) }, shape = RoundedCornerShape(50))
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.history_clear_title)) },
            text = { Text(stringResource(R.string.history_clear_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    confirmClear = false
                }) { Text(stringResource(R.string.history_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.dialog_cancel)) }
            },
        )
    }
}

/** Hàng trên cùng: nút Cài đặt và số ngày học liên tiếp. */
@Composable
private fun HomeTopBar(streakDays: Int, onOpenSettings: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(
            Icons.Default.Settings,
            stringResource(R.string.settings_title),
            onOpenSettings,
            size = 44.dp,
            container = colors.surface,
            tint = colors.onSurface,
        )
        Spacer(Modifier.weight(1f))
        if (streakDays > 0) {
            Pill(
                stringResource(R.string.home_streak_days, streakDays),
                container = colors.surface,
                content = colors.onSurface,
            )
        }
    }
}

@Composable
private fun Greeting() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.home_greeting),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.home_greeting_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Image(painterResource(R.drawable.ic_mascot), contentDescription = null, Modifier.size(96.dp))
    }
}

/** Thẻ xanh rừng: từ của ngày, bấm để tra. */
@Composable
private fun WordOfDayCard(word: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Forest)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(20.dp),
    ) {
        Text(
            stringResource(R.string.home_word_of_day),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.75f),
        )
        Text(
            word,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.home_word_of_day_action),
            style = MaterialTheme.typography.labelLarge,
            color = Forest,
            modifier = Modifier
                .background(Sky, RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun StreakCard(days: Int) {
    SoftCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🔥", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    stringResource(R.string.home_streak),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    if (days > 0) {
                        stringResource(R.string.home_streak_count, days)
                    } else {
                        stringResource(R.string.home_streak_none)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

/** Lối tắt sang các tab học. */
@Composable
private fun QuickPractice(onOpenTab: (String) -> Unit) {
    SectionLabel(stringResource(R.string.home_quick_practice))
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
        listOf(Screen.Saved, Screen.Flashcard, Screen.Quiz).forEach { screen ->
            SoftCard(
                Modifier.weight(1f).fillMaxHeight(),
                onClick = { onOpenTab(screen.route) },
                contentPadding = 12.dp,
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(screen.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(screen.titleRes),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Gợi ý từ khi đang gõ (Datamuse); bấm một dòng để tra luôn từ đó. */
@Composable
private fun AutocompleteList(suggestions: List<String>, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        suggestions.forEach { word ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { onPick(word) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(word, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun HistorySection(
    history: List<SearchRecord>,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    // Lấy "bây giờ" một lần mỗi khi danh sách đổi; đủ cho nhãn kiểu "5 phút trước".
    val now = remember(history) { System.currentTimeMillis() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionLabel(stringResource(R.string.history_title), Modifier.weight(1f))
        TextButton(onClick = onClearAll) { Text(stringResource(R.string.history_clear)) }
    }
    // Danh sách ngắn (tối đa SearchViewModel.HISTORY_LIMIT) trong Column cuộn được, nên không cần LazyColumn.
    history.forEach { record ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpen(record.text) }
                .padding(start = 4.dp),
        ) {
            Icon(AppIcons.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    record.text,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    DateUtils.getRelativeTimeSpanString(record.searchedAt, now, DateUtils.MINUTE_IN_MILLIS).toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { onDelete(record.text) }) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.history_delete, record.text))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenPreview() {
    VocabBuilderTheme {
        SearchScreenContent(query = "", errorRes = null, onQueryChange = {}, onSearch = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenHistoryPreview() {
    val now = System.currentTimeMillis()
    VocabBuilderTheme {
        SearchScreenContent(
            query = "",
            errorRes = null,
            onQueryChange = {},
            onSearch = {},
            history = listOf(SearchRecord("hello", now - 60_000), SearchRecord("resilient", now - 3_600_000)),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenErrorPreview() {
    VocabBuilderTheme {
        SearchScreenContent(
            query = "123",
            errorRes = R.string.search_error_invalid,
            onQueryChange = {},
            onSearch = {},
        )
    }
}
