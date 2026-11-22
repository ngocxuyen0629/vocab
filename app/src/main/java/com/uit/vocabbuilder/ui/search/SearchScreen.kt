package com.uit.vocabbuilder.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

private val SUGGESTIONS = listOf("hello", "serendipity", "resilient", "ubiquitous")

/**
 * Màn Home/Search: nhập từ rồi mở màn Chi tiết. Việc tra (loading/lỗi) nằm ở màn Chi tiết
 * để màn này còn được mở lại từ danh sách đã lưu / lịch sử (Sprint 3).
 */
@Composable
fun SearchScreen(onOpenWord: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    SearchScreenContent(
        query = query,
        errorRes = error,
        onQueryChange = {
            query = it
            error = null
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
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreenContent(
    query: String,
    errorRes: Int?,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp)
    ) {
        Text(stringResource(R.string.search_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.search_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text(stringResource(R.string.search_hint)) },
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
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { onSearch(query) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.search_action))
        }

        // Trạng thái trống: gợi ý vài từ để người dùng mới bấm thử.
        Spacer(Modifier.height(32.dp))
        Text(
            stringResource(R.string.search_suggestions),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SUGGESTIONS.forEach { word ->
                SuggestionChip(onClick = { onSearch(word) }, label = { Text(word) })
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
