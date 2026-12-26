package com.uit.vocabbuilder.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.backup.BackupFormat
import com.uit.vocabbuilder.domain.backup.BackupRepository
import com.uit.vocabbuilder.domain.backup.DuplicatePolicy
import com.uit.vocabbuilder.domain.backup.ExportResult
import com.uit.vocabbuilder.domain.backup.ImportResult
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BackupUiState {
    data object Idle : BackupUiState

    /** Đang đọc / ghi file: khóa các nút. */
    data object Working : BackupUiState
    data class Exported(val result: ExportResult) : BackupUiState
    data class Imported(val result: ImportResult) : BackupUiState
}

/** Phần Sao lưu ở màn Cài đặt (S6 #52). */
class BackupViewModel(private val repo: BackupRepository) : ViewModel() {
    private val _state = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    fun export(format: BackupFormat, open: () -> OutputStream?) = run { BackupUiState.Exported(repo.export(format, open)) }

    fun import(policy: DuplicatePolicy, open: () -> InputStream?) = run { BackupUiState.Imported(repo.import(policy, open)) }

    fun dismissResult() {
        if (_state.value != BackupUiState.Working) _state.value = BackupUiState.Idle
    }

    private fun run(action: suspend () -> BackupUiState) {
        if (_state.value == BackupUiState.Working) return
        _state.value = BackupUiState.Working
        viewModelScope.launch { _state.value = action() }
    }
}
