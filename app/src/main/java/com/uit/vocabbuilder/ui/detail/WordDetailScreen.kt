package com.uit.vocabbuilder.ui.detail

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun WordDetailScreen(
    vm: WordDetailViewModel,
    speaker: Speaker,
    onBack: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(context.getString(message.textRes(), message.word))
        vm.onMessageShown()
    }

    WordDetailScreenContent(
        state = state,
        snackbarHostState = snackbar,
        onBack = onBack,
        onRetry = vm::retry,
        onSpeak = speaker::speak,
        onToggleSave = vm::toggleSave,
        onToggleFavorite = vm::toggleFavorite,
    )
}

@StringRes
private fun DetailMessage.textRes(): Int = when (this) {
    is DetailMessage.Saved -> R.string.message_saved
    is DetailMessage.AlreadySaved -> R.string.message_already_saved
    is DetailMessage.Removed -> R.string.message_removed
    is DetailMessage.SaveFailed -> R.string.message_save_failed
    is DetailMessage.RemoveFailed -> R.string.message_remove_failed
    is DetailMessage.FavoriteFailed -> R.string.message_favorite_failed
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordDetailScreenContent(
    state: WordDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSpeak: (String) -> Unit,
    onToggleSave: () -> Unit,
    onToggleFavorite: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.query) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.detail_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val lookup = state.lookup) {
                LookupState.Loading -> LoadingState()
                is LookupState.Error -> ErrorState(state.query, lookup.error, onRetry, onBack)
                is LookupState.Success -> WordContent(
                    detail = lookup.detail,
                    isSaved = state.isSaved,
                    isFavorite = state.isFavorite,
                    saving = state.saving,
                    onSpeak = onSpeak,
                    onToggleSave = onToggleSave,
                    onToggleFavorite = onToggleFavorite,
                )
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.detail_loading), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ErrorState(query: String, error: LookupError, onRetry: () -> Unit, onBack: () -> Unit) {
    val icon: ImageVector
    val title: String
    val body: String
    when (error) {
        LookupError.NotFound -> {
            icon = Icons.Default.Search
            title = stringResource(R.string.error_not_found_title, query)
            body = stringResource(R.string.error_not_found_body)
        }
        LookupError.Network -> {
            icon = AppIcons.WifiOff
            title = stringResource(R.string.error_network_title)
            body = stringResource(R.string.error_network_body)
        }
        is LookupError.Server -> {
            icon = Icons.Default.Warning
            title = stringResource(R.string.error_server_title)
            body = stringResource(R.string.error_server_body, error.code)
        }
        LookupError.Unknown -> {
            icon = Icons.Default.Warning
            title = stringResource(R.string.error_unknown_title)
            body = stringResource(R.string.error_unknown_body)
        }
    }
    MessageState(icon = icon, title = title, body = body) {
        if (error == LookupError.NotFound) {
            // Tra lại cùng một từ không giúp gì; cho quay về ô tìm kiếm.
            Button(onClick = onBack) { Text(stringResource(R.string.detail_search_other)) }
        } else {
            Button(onClick = onRetry) { Text(stringResource(R.string.detail_retry)) }
        }
    }
}

/** Khung chung cho trạng thái lỗi / trống: icon, tiêu đề, mô tả, nút hành động. */
@Composable
private fun MessageState(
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

@Composable
private fun WordContent(
    detail: WordDetail,
    isSaved: Boolean,
    isFavorite: Boolean,
    saving: Boolean,
    onSpeak: (String) -> Unit,
    onToggleSave: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            WordHeader(detail, isSaved, isFavorite, saving, onSpeak, onToggleSave, onToggleFavorite)
        }
        if (detail.meanings.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.detail_no_definitions),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        itemsIndexed(detail.meanings) { index, meaning ->
            if (index > 0) HorizontalDivider(Modifier.padding(bottom = 16.dp))
            MeaningSection(meaning)
        }
    }
}

@Composable
private fun WordHeader(
    detail: WordDetail,
    isSaved: Boolean,
    isFavorite: Boolean,
    saving: Boolean,
    onSpeak: (String) -> Unit,
    onToggleSave: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(detail.text, style = MaterialTheme.typography.displaySmall)
                detail.phonetic?.let {
                    Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            FilledTonalIconButton(onClick = { onSpeak(detail.text) }, modifier = Modifier.size(56.dp)) {
                Icon(AppIcons.VolumeUp, stringResource(R.string.detail_speak, detail.text))
            }
        }
        Spacer(Modifier.height(12.dp))
        val label = stringResource(if (isSaved) R.string.detail_saved else R.string.detail_save)
        if (isSaved) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = onToggleSave, enabled = !saving) {
                    Icon(AppIcons.Bookmark, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(label)
                }
                Spacer(Modifier.width(8.dp))
                // Chỉ từ đã lưu mới đánh dấu yêu thích được (setFavorite trả false nếu chưa lưu).
                IconToggleButton(checked = isFavorite, onCheckedChange = { onToggleFavorite() }, enabled = !saving) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(
                            if (isFavorite) R.string.favorite_remove else R.string.favorite_add,
                            detail.text,
                        ),
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            OutlinedButton(onClick = onToggleSave, enabled = !saving && detail.meanings.isNotEmpty()) {
                Icon(AppIcons.BookmarkBorder, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(label)
            }
        }
    }
}

@Composable
private fun MeaningSection(meaning: Meaning) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
        ) {
            Text(
                meaning.partOfSpeech ?: stringResource(R.string.detail_unknown_part_of_speech),
                style = MaterialTheme.typography.labelLarge,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        meaning.definitions.forEachIndexed { i, def ->
            Row {
                Text("${i + 1}.", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(28.dp))
                Column(Modifier.fillMaxWidth()) {
                    Text(def.text, style = MaterialTheme.typography.bodyLarge)
                    def.example?.let {
                        Text(
                            stringResource(R.string.detail_example, it),
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private val previewDetail = WordDetail(
    text = "hello",
    phonetic = "/həˈləʊ/",
    meanings = listOf(
        Meaning(
            "exclamation",
            listOf(
                Definition("Used as a greeting or to begin a phone conversation.", "hello there, Katie!"),
                Definition("Used to express surprise.", null),
            ),
        ),
        Meaning("noun", listOf(Definition("An utterance of 'hello'; a greeting.", "she was getting polite nods and hellos"))),
    ),
)

@Preview(showBackground = true)
@Composable
private fun WordDetailSuccessPreview() {
    VocabBuilderTheme {
        WordDetailScreenContent(
            state = WordDetailUiState(query = "hello", lookup = LookupState.Success(previewDetail), isSaved = true, isFavorite = true),
            onBack = {}, onRetry = {}, onSpeak = {}, onToggleSave = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WordDetailLoadingPreview() {
    VocabBuilderTheme {
        WordDetailScreenContent(
            state = WordDetailUiState(query = "hello"),
            onBack = {}, onRetry = {}, onSpeak = {}, onToggleSave = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WordDetailNetworkErrorPreview() {
    VocabBuilderTheme {
        WordDetailScreenContent(
            state = WordDetailUiState(query = "hello", lookup = LookupState.Error(LookupError.Network)),
            onBack = {}, onRetry = {}, onSpeak = {}, onToggleSave = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WordDetailNotFoundPreview() {
    VocabBuilderTheme {
        WordDetailScreenContent(
            state = WordDetailUiState(query = "asdfgh", lookup = LookupState.Error(LookupError.NotFound)),
            onBack = {}, onRetry = {}, onSpeak = {}, onToggleSave = {},
        )
    }
}
