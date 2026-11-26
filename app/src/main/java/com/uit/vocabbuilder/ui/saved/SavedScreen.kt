package com.uit.vocabbuilder.ui.saved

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.tts.TtsManager
import com.uit.vocabbuilder.ui.saved.demo.SlowDemoPagingSource
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun SavedScreen(vm: SavedViewModel, tts: TtsManager) {
    val paged by vm.paged.collectAsState()
    val slow by vm.slowSource.collectAsState()
    val total by vm.totalCount.collectAsState()

    Column(Modifier.fillMaxSize()) {
        if (paged) {
            val items = vm.pagedWords.collectAsLazyPagingItems()
            DemoHeader(
                paged = true,
                slow = slow,
                // Vừa đổi nguồn thì list còn giữ dòng của nguồn cũ cho tới khi trang đầu về; lúc đó
                // ghi "Đang tải…" thay vì kiểu "120 / 1000". Room refresh (vd. khi xóa) chỉ vài ms.
                loaded = if (items.loadState.refresh is LoadState.Loading) null else items.itemCount,
                total = if (slow) SlowDemoPagingSource.TOTAL else total,
                onPagedChange = vm::setPaged,
                onSlowChange = vm::setSlowSource,
            )
            // key(slow): đổi nguồn thì tạo LazyListState mới, danh sách về đầu. Nếu giữ state cũ
            // (đang ở dòng ~120), list mới 20 dòng bị cuộn tới cuối, Pager tải liền trang 2, 3 và
            // dòng lỗi hiện ra trước khi kịp cuộn; tắt lại cũng không thấy word1 ở bước 5.
            key(slow) {
                SavedPagedList(items = items, onSpeak = { tts.speak(it) }, onDelete = vm::delete)
            }
        } else {
            // Bản cũ: collect cả List từ observeAll(), để so sánh "trước / sau".
            val words by vm.allWords.collectAsState()
            DemoHeader(
                paged = false,
                slow = slow,
                loaded = words?.size,
                total = total,
                onPagedChange = vm::setPaged,
                onSlowChange = vm::setSlowSource,
            )
            val loadedWords = words
            if (loadedWords == null) {
                FullScreenLoading()
            } else {
                SavedScreenContent(words = loadedWords, onSpeak = { tts.speak(it) }, onDelete = vm::delete)
            }
        }
    }
}

/** Tiêu đề, bộ đếm "Đã tải X / tổng" và các nút đổi chế độ cho demo. */
@Composable
private fun DemoHeader(
    paged: Boolean,
    slow: Boolean,
    loaded: Int?,
    total: Int?,
    onPagedChange: (Boolean) -> Unit,
    onSlowChange: (Boolean) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        Text(stringResource(R.string.saved_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            when {
                loaded == null -> stringResource(R.string.saved_loading)
                total == null -> stringResource(R.string.saved_loaded_count_no_total, loaded)
                else -> stringResource(R.string.saved_loaded_count, loaded, total)
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = !paged,
                onClick = { onPagedChange(false) },
                label = { Text(stringResource(R.string.saved_mode_all)) },
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = paged,
                onClick = { onPagedChange(true) },
                label = { Text(stringResource(R.string.saved_mode_paged)) },
            )
            if (paged) {
                Spacer(Modifier.weight(1f))
                Text(stringResource(R.string.saved_slow_source), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                Switch(checked = slow, onCheckedChange = onSlowChange)
            }
        }
    }
}

/**
 * Danh sách phân trang với 3 trạng thái: đang tải, lỗi (có "Thử lại") và trống.
 *
 * Vòng xoay / lỗi toàn màn chỉ hiện khi CHƯA có dòng nào. Khi bảng đổi (xóa một từ), Room làm
 * mới danh sách và `refresh` thành Loading trong chốc lát; nếu thay cả danh sách bằng vòng xoay
 * thì màn hình nháy và mất vị trí đang cuộn.
 */
@Composable
fun SavedPagedList(
    items: LazyPagingItems<SavedWord>,
    onSpeak: (String) -> Unit,
    onDelete: (SavedWord) -> Unit,
) {
    val refresh = items.loadState.refresh
    if (items.itemCount == 0) {
        when {
            refresh is LoadState.Loading -> FullScreenLoading()
            refresh is LoadState.Error -> FullScreenError(refresh.error.message) { items.retry() }
            // NotLoading lúc đầu (chưa tải lần nào) chưa chắc là trống: đợi tải xong hết mới báo.
            items.loadState.append.endOfPaginationReached -> EmptySavedWords()
            else -> FullScreenLoading()
        }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Refresh lỗi khi đã có dữ liệu (vd. sau một lần làm mới): giữ dòng cũ, báo lỗi ở đầu danh sách.
        if (refresh is LoadState.Error) {
            item(key = "refresh-error") { ErrorRow(refresh.error.message) { items.retry() } }
        }
        items(count = items.itemCount, key = items.itemKey { it.id }) { index ->
            // null chỉ xảy ra khi bật placeholder; app tắt placeholder nên luôn có dữ liệu.
            items[index]?.let { WordCard(it, onSpeak, onDelete) }
        }
        when (val append = items.loadState.append) {
            is LoadState.Loading -> item(key = "append-loading") { LoadingRow() }
            is LoadState.Error -> item(key = "append-error") {
                ErrorRow(append.error.message) { items.retry() }
            }
            is LoadState.NotLoading -> Unit
        }
    }
}

@Composable
fun SavedScreenContent(
    words: List<SavedWord>,
    onSpeak: (String) -> Unit,
    onDelete: (SavedWord) -> Unit
) {
    if (words.isEmpty()) {
        EmptySavedWords()
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(words, key = { it.id }) { w -> WordCard(w, onSpeak, onDelete) }
    }
}

@Composable
private fun WordCard(
    word: SavedWord,
    onSpeak: (String) -> Unit,
    onDelete: (SavedWord) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(word.word, style = MaterialTheme.typography.titleLarge)
            Text(word.definition)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onSpeak(word.word) }) { Text(stringResource(R.string.saved_speak)) }
                // Quyết định theo từng từ, không theo công tắc: lúc vừa đổi nguồn, danh sách còn giữ
                // từ của nguồn cũ một lúc. Từ giả (id âm) không có trong Room nên không cho xóa.
                if (word.id > 0) {
                    TextButton(onClick = { onDelete(word) }) { Text(stringResource(R.string.saved_delete)) }
                }
            }
        }
    }
}

@Composable
private fun FullScreenLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun FullScreenError(message: String?, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message ?: stringResource(R.string.saved_error_unknown), color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(8.dp))
        Button(onClick = onRetry) { Text(stringResource(R.string.saved_retry)) }
    }
}

@Composable
private fun EmptySavedWords() {
    Box(Modifier.fillMaxSize().padding(16.dp)) { Text(stringResource(R.string.saved_empty)) }
}

/** Dòng cuối danh sách khi đang tải trang kế. */
@Composable
private fun LoadingRow() {
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

/** Dòng cuối danh sách khi tải trang kế bị lỗi; "Thử lại" gọi retry() đúng trang đó. */
@Composable
private fun ErrorRow(message: String?, onRetry: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            message ?: stringResource(R.string.saved_error_unknown),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onRetry) { Text(stringResource(R.string.saved_retry)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedScreenPreview() {
    VocabBuilderTheme {
        SavedScreenContent(
            words = listOf(
                SavedWord(id = 1, word = "hello", phonetic = "/həˈləʊ/", definition = "Xin chào"),
                SavedWord(id = 2, word = "world", phonetic = "/wɜːld/", definition = "Thế giới")
            ),
            onSpeak = {},
            onDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ErrorRowPreview() {
    VocabBuilderTheme { ErrorRow("Mất kết nối (giả lập)") {} }
}
