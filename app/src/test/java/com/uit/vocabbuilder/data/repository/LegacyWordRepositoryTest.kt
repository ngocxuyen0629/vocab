package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WordRepository cũ và SavedWordRepositoryImpl dùng chung bảng nên phải cùng một khóa. */
@RunWith(RobolectricTestRunner::class)
class LegacyWordRepositoryTest {
    private lateinit var db: AppDatabase

    private val unusedApi = object : DictionaryApi {
        override suspend fun lookup(word: String): List<DictionaryEntryDto> = error("not used")
    }

    @Before
    fun setUp() {
        db = inMemoryDb()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun legacySave_usesSameNormalizedKeyAsNewRepository() = runTest {
        val legacy = WordRepository(unusedApi, db.wordDao())
        val repo = SavedWordRepositoryImpl(db.wordDao())

        legacy.save(SavedWord(word = " Apple ", definition = "a fruit"))
        legacy.save(SavedWord(word = "APPLE", definition = "again"))

        assertEquals(listOf("apple"), repo.savedWords.first().map { it.text })
        assertTrue(repo.isSaved("apple").first())
        assertTrue(legacy.isSaved("Apple"))
    }
}
