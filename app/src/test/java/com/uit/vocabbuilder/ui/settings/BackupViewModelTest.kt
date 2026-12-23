package com.uit.vocabbuilder.ui.settings

import com.uit.vocabbuilder.domain.backup.BackupFormat
import com.uit.vocabbuilder.domain.backup.BackupRepository
import com.uit.vocabbuilder.domain.backup.DuplicatePolicy
import com.uit.vocabbuilder.domain.backup.ExportResult
import com.uit.vocabbuilder.domain.backup.ImportResult
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val exported = CompletableDeferred<ExportResult>()
    private val policies = mutableListOf<DuplicatePolicy>()
    private val vm = BackupViewModel(object : BackupRepository {
        override suspend fun export(format: BackupFormat, open: () -> OutputStream?) = exported.await()
        override suspend fun import(policy: DuplicatePolicy, open: () -> InputStream?): ImportResult {
            policies += policy
            return ImportResult.Done(1, 0, 0)
        }
    })

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `only one file operation runs at a time and its result stays until dismissed`() = runTest(dispatcher) {
        vm.export(BackupFormat.JSON) { null }
        vm.import(DuplicatePolicy.REPLACE) { null }
        vm.dismissResult()
        advanceUntilIdle()
        assertEquals(BackupUiState.Working, vm.state.value)
        assertEquals(emptyList<DuplicatePolicy>(), policies)

        exported.complete(ExportResult.Done(2))
        advanceUntilIdle()
        assertEquals(BackupUiState.Exported(ExportResult.Done(2)), vm.state.value)
        vm.dismissResult()
        assertEquals(BackupUiState.Idle, vm.state.value)

        vm.import(DuplicatePolicy.REPLACE) { null }
        advanceUntilIdle()
        assertEquals(BackupUiState.Imported(ImportResult.Done(1, 0, 0)), vm.state.value)
        assertEquals(listOf(DuplicatePolicy.REPLACE), policies)
    }
}
