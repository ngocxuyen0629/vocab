package com.uit.vocabbuilder.ui.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.common.CircleIconButton
import com.uit.vocabbuilder.ui.common.GradientBackground
import com.uit.vocabbuilder.ui.common.GradientButton
import com.uit.vocabbuilder.ui.common.MessageState
import com.uit.vocabbuilder.ui.common.Pill
import com.uit.vocabbuilder.ui.common.SoftCard
import com.uit.vocabbuilder.ui.common.softShadow
import com.uit.vocabbuilder.ui.theme.BrandGradient
import com.uit.vocabbuilder.ui.theme.PhoneticStyle
import com.uit.vocabbuilder.ui.theme.Pink
import com.uit.vocabbuilder.ui.theme.Purple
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
        onRetryTranslation = vm::retryTranslation,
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

@Composable
fun WordDetailScreenContent(
    state: WordDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSpeak: (String) -> Unit,
    onToggleSave: () -> Unit,
    onToggleFavorite: () -> Unit = {},
    onRetryTranslation: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    // Scaffold ngoài (MainActivity) đã lo inset hệ thống.
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = { DetailTopBar(onBack) },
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
                    translation = state.translation,
                    isSaved = state.isSaved,
                    isFavorite = state.isFavorite,
                    saving = state.saving,
                    onSpeak = onSpeak,
                    onToggleSave = onToggleSave,
                    onToggleFavorite = onToggleFavorite,
                    onRetryTranslation = onRetryTranslation,
                )
            }
        }
    }
}

/** Nút quay lại tròn trắng + tiêu đề giữa (Figma 03). */
@Composable
private fun DetailTopBar(onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        CircleIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.detail_back),
            onClick = onBack,
            size = 44.dp,
            iconSize = 22.dp,
            container = MaterialTheme.colorScheme.surface,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.softShadow(CircleShape, elevation = 8.dp),
        )
        Text(
            stringResource(R.string.detail_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Center),
        )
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
    MessageState(icon = icon, title = title, body = body, modifier = Modifier.fillMaxSize()) {
        if (error == LookupError.NotFound) {
            // Tra lại cùng một từ không giúp gì; cho quay về ô tìm kiếm.
            GradientButton(stringResource(R.string.detail_search_other), onClick = onBack, height = 48.dp)
        } else {
            GradientButton(stringResource(R.string.detail_retry), onClick = onRetry, height = 48.dp)
        }
    }
}

@Composable
private fun WordContent(
    detail: WordDetail,
    translation: TranslationState,
    isSaved: Boolean,
    isFavorite: Boolean,
    saving: Boolean,
    onSpeak: (String) -> Unit,
    onToggleSave: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRetryTranslation: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { WordHero(detail, translation, onSpeak, onRetryTranslation) }
        item { SaveRow(detail, isSaved, isFavorite, saving, onToggleSave, onToggleFavorite) }
        if (detail.meanings.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.detail_no_definitions),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(detail.meanings) { meaning -> MeaningCard(meaning) }
    }
}

/** Thẻ gradient: từ, phiên âm, nghĩa tiếng Việt và nút phát âm. */
@Composable
private fun WordHero(
    detail: WordDetail,
    translation: TranslationState,
    onSpeak: (String) -> Unit,
    onRetryTranslation: () -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Row(
        Modifier
            .fillMaxWidth()
            .softShadow(shape, elevation = 14.dp)
            .background(BrandGradient, shape)
            .padding(horizontal = 22.dp, vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                detail.text,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontSize = 34.sp,
            )
            detail.phonetic?.let {
                Text(it, style = PhoneticStyle, fontSize = 17.sp, color = Color.White.copy(alpha = 0.92f))
            }
            TranslationLine(translation, onRetryTranslation)
        }
        Spacer(Modifier.width(12.dp))
        CircleIconButton(
            icon = AppIcons.VolumeUp,
            contentDescription = stringResource(R.string.detail_speak, detail.text),
            onClick = { onSpeak(detail.text) },
            size = 56.dp,
            iconSize = 26.dp,
            container = Color.White,
            tint = Purple,
        )
    }
}

/** Nghĩa tiếng Việt của từ; lỗi hoặc hết hạn ngạch thì cho thử lại, không ảnh hưởng phần còn lại. */
@Composable
private fun TranslationLine(translation: TranslationState, onRetry: () -> Unit) {
    val onGradient = Color.White.copy(alpha = 0.92f)
    when (translation) {
        TranslationState.Loading -> Text(
            stringResource(R.string.detail_translating),
            style = MaterialTheme.typography.bodyMedium,
            color = onGradient,
            modifier = Modifier.padding(top = 8.dp),
        )
        is TranslationState.Found -> Column(Modifier.padding(top = 8.dp)) {
            Text(
                stringResource(R.string.detail_vietnamese, translation.text),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Text(
                stringResource(R.string.detail_translation_auto),
                style = MaterialTheme.typography.bodySmall,
                color = onGradient,
            )
        }
        TranslationState.None -> Unit
        TranslationState.Unavailable -> Text(
            stringResource(R.string.detail_translation_failed),
            style = MaterialTheme.typography.bodyMedium,
            color = onGradient,
            modifier = Modifier
                .padding(top = 4.dp)
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onRetry)
                .wrapContentHeight(Alignment.CenterVertically),
        )
    }
}

@Composable
private fun SaveRow(
    detail: WordDetail,
    isSaved: Boolean,
    isFavorite: Boolean,
    saving: Boolean,
    onToggleSave: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val label = stringResource(if (isSaved) R.string.detail_saved else R.string.detail_save)
    if (isSaved) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Bấm lần nữa để bỏ lưu.
            Row(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(enabled = !saving, role = Role.Button, onClick = onToggleSave)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Bookmark, contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(10.dp))
            // Chỉ từ đã lưu mới đánh dấu yêu thích được (setFavorite trả false nếu chưa lưu).
            CircleIconButton(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = stringResource(
                    if (isFavorite) R.string.favorite_remove else R.string.favorite_add,
                    detail.text,
                ),
                onClick = onToggleFavorite,
                enabled = !saving,
                size = 44.dp,
                iconSize = 22.dp,
                container = MaterialTheme.colorScheme.surface,
                tint = if (isFavorite) Pink else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.softShadow(CircleShape, elevation = 6.dp),
            )
        }
    } else {
        GradientButton(
            text = label,
            onClick = onToggleSave,
            enabled = !saving && detail.meanings.isNotEmpty(),
            height = 44.dp,
            icon = AppIcons.BookmarkBorder,
        )
    }
}

@Composable
private fun MeaningCard(meaning: Meaning) {
    SoftCard(Modifier.fillMaxWidth()) {
        Pill(meaning.partOfSpeech ?: stringResource(R.string.detail_unknown_part_of_speech))
        meaning.definitions.forEachIndexed { i, def ->
            Row(Modifier.padding(top = 12.dp)) {
                Box(
                    Modifier
                        .padding(top = 1.dp)
                        .size(22.dp)
                        .background(BrandGradient, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${i + 1}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.fillMaxWidth()) {
                    Text(def.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    def.example?.let {
                        Text(
                            stringResource(R.string.detail_example, it),
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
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

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun WordDetailSuccessPreview() {
    VocabBuilderTheme {
        GradientBackground { WordDetailScreenContent(
            state = WordDetailUiState(query = "hello", lookup = LookupState.Success(previewDetail), isSaved = true, isFavorite = true),
            onBack = {}, onRetry = {}, onSpeak = {}, onToggleSave = {},
        ) }
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun WordDetailLoadingPreview() {
    VocabBuilderTheme {
        GradientBackground { WordDetailScreenContent(
            state = WordDetailUiState(query = "hello"),
            onBack = {}, onRetry = {}, onSpeak = {}, onToggleSave = {},
        ) }
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun WordDetailNetworkErrorPreview() {
    VocabBuilderTheme {
        GradientBackground { WordDetailScreenContent(
            state = WordDetailUiState(query = "hello", lookup = LookupState.Error(LookupError.Network)),
            onBack = {}, onRetry = {}, onSpeak = {}, onToggleSave = {},
        ) }
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun WordDetailNotFoundPreview() {
    VocabBuilderTheme {
        GradientBackground { WordDetailScreenContent(
            state = WordDetailUiState(query = "asdfgh", lookup = LookupState.Error(LookupError.NotFound)),
            onBack = {}, onRetry = {}, onSpeak = {}, onToggleSave = {},
        ) }
    }
}
