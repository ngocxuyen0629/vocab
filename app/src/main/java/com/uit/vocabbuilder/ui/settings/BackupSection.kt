package com.uit.vocabbuilder.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.backup.BackupError
import com.uit.vocabbuilder.domain.backup.BackupFormat
import com.uit.vocabbuilder.domain.backup.DuplicatePolicy
import com.uit.vocabbuilder.domain.backup.ExportResult
import com.uit.vocabbuilder.domain.backup.ImportResult
import com.uit.vocabbuilder.ui.common.PillButton
import com.uit.vocabbuilder.ui.common.SectionLabel
import com.uit.vocabbuilder.ui.common.SoftCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Xuất / nhập sổ từ; người dùng tự chọn nơi lưu qua Storage Access Framework nên không cần quyền bộ nhớ. */
@Composable
fun BackupSection(vm: BackupViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    // applicationContext: việc đọc / ghi có thể còn chạy khi Activity đã bị tạo lại.
    val resolver = LocalContext.current.applicationContext.contentResolver
    var policy by rememberSaveable { mutableStateOf(DuplicatePolicy.SKIP) }

    // "wt": ghi đè một file có sẵn thì phải cắt phần thừa của nội dung cũ.
    val exportJson = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupFormat.JSON.mimeType),
    ) { uri -> if (uri != null) vm.export(BackupFormat.JSON) { resolver.openOutputStream(uri, "wt") } }
    val exportCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupFormat.CSV.mimeType),
    ) { uri -> if (uri != null) vm.export(BackupFormat.CSV) { resolver.openOutputStream(uri, "wt") } }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.import(policy) { resolver.openInputStream(uri) }
    }

    BackupSectionContent(
        state = state,
        onExport = { format ->
            val launcher = if (format == BackupFormat.JSON) exportJson else exportCsv
            launcher.launch(fileName(format))
        },
        onImport = {
            policy = it
            // Nhiều trình quản lý file gán sai loại cho .json / .csv nên không lọc; nội dung được kiểm tra khi đọc.
            pickFile.launch(arrayOf("*/*"))
        },
        onDismissResult = vm::dismissResult,
    )
}

private fun fileName(format: BackupFormat): String =
    "vocab-builder-${SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())}.${format.extension}"

@Composable
fun BackupSectionContent(
    state: BackupUiState,
    onExport: (BackupFormat) -> Unit,
    onImport: (DuplicatePolicy) -> Unit,
    onDismissResult: () -> Unit,
) {
    var choosePolicy by rememberSaveable { mutableStateOf(false) }
    val idle = state != BackupUiState.Working

    SectionLabel(stringResource(R.string.backup_title), Modifier.padding(top = 8.dp))
    SoftCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.backup_body), style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                stringResource(R.string.backup_export_json),
                onClick = { onExport(BackupFormat.JSON) },
                enabled = idle,
                height = 48.dp,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                stringResource(R.string.backup_export_csv),
                onClick = { onExport(BackupFormat.CSV) },
                enabled = idle,
                height = 48.dp,
                modifier = Modifier.weight(1f),
            )
        }
        PillButton(
            stringResource(R.string.backup_import),
            onClick = { choosePolicy = true },
            enabled = idle,
            outlined = true,
            height = 48.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )
        if (!idle) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
    }

    if (choosePolicy) {
        var policy by rememberSaveable { mutableStateOf(DuplicatePolicy.SKIP) }
        AlertDialog(
            onDismissRequest = { choosePolicy = false },
            title = { Text(stringResource(R.string.backup_import)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Choices(
                        stringResource(R.string.backup_duplicates),
                        DuplicatePolicy.entries,
                        policy,
                        {
                            when (it) {
                                DuplicatePolicy.SKIP -> R.string.backup_skip
                                DuplicatePolicy.REPLACE -> R.string.backup_replace
                            }
                        },
                        { policy = it },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    choosePolicy = false
                    onImport(policy)
                }) { Text(stringResource(R.string.backup_pick_file)) }
            },
            dismissButton = {
                TextButton(onClick = { choosePolicy = false }) { Text(stringResource(R.string.dialog_cancel)) }
            },
        )
    }

    val message = when (state) {
        BackupUiState.Idle, BackupUiState.Working -> null
        is BackupUiState.Exported -> when (val r = state.result) {
            is ExportResult.Done -> stringResource(R.string.backup_exported, r.words)
            ExportResult.Failed -> stringResource(R.string.backup_export_failed)
        }
        is BackupUiState.Imported -> when (val r = state.result) {
            is ImportResult.Done -> stringResource(R.string.backup_imported, r.added, r.replaced, r.skipped)
            ImportResult.Failed -> stringResource(R.string.backup_import_failed)
            is ImportResult.Invalid -> when (val e = r.error) {
                BackupError.NotABackup -> stringResource(R.string.backup_error_format)
                BackupError.NewerVersion -> stringResource(R.string.backup_error_version)
                BackupError.TooLarge -> stringResource(R.string.backup_error_too_large)
                is BackupError.BadWord -> stringResource(R.string.backup_error_word, e.position)
            }
        }
    }
    if (message != null) {
        AlertDialog(
            onDismissRequest = onDismissResult,
            title = { Text(stringResource(R.string.backup_title)) },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = onDismissResult) { Text(stringResource(R.string.dialog_done)) } },
        )
    }
}
