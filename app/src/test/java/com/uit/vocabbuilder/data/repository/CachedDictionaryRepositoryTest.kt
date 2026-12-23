package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.FakeClock
import com.uit.vocabbuilder.data.RecordingLogger
import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CachedDictionaryRepositoryTest {

    private class FakeRemote(var result: LookupResult) : DictionaryRepository {
        var calls = 0
        override suspend fun lookup(word: String): LookupResult {
            calls++
            return result
        }
    }

    private val hello = WordDetail(
        text = "hello",
        phonetic = "/həˈləʊ/",
        meanings = listOf(Meaning("noun", listOf(Definition("A greeting.", "hello there")))),
    )

    private lateinit var db: AppDatabase
    private lateinit var clock: FakeClock
    private lateinit var logger: RecordingLogger

    @Before
    fun setUp() {
        db = inMemoryDb()
        clock = FakeClock()
        logger = RecordingLogger()
    }

    @After
    fun tearDown() = db.close()

    private fun repo(remote: DictionaryRepository, maxEntries: Int = 200) =
        CachedDictionaryRepository(remote, db.wordCacheDao(), clock, logger, maxEntries)

    @Test
    fun found_isStoredAndReturnedUnchanged() = runTest {
        val remote = FakeRemote(LookupResult.Found(hello))
        assertEquals(LookupResult.Found(hello), repo(remote).lookup("hello"))
        assertEquals("hello", db.wordCacheDao().find("hello")?.word)
    }

    @Test
    fun network_fallsBackToCachedDetail() = runTest {
        val remote = FakeRemote(LookupResult.Found(hello))
        val repo = repo(remote)
        repo.lookup("Hello ")
        remote.result = LookupResult.Failed(LookupError.Network)
        assertEquals(LookupResult.Found(hello), repo.lookup("hello"))
    }

    @Test
    fun serverAndUnknownErrors_alsoFallBackToCache() = runTest {
        val remote = FakeRemote(LookupResult.Found(hello))
        val repo = repo(remote)
        repo.lookup("hello")
        listOf(LookupError.Server(503), LookupError.Unknown).forEach { error ->
            remote.result = LookupResult.Failed(error)
            assertEquals(LookupResult.Found(hello), repo.lookup("hello"))
        }
    }

    @Test
    fun notFound_isNeverServedFromCache() = runTest {
        val remote = FakeRemote(LookupResult.Found(hello))
        val repo = repo(remote)
        repo.lookup("hello")
        remote.result = LookupResult.Failed(LookupError.NotFound)
        assertEquals(LookupResult.Failed(LookupError.NotFound), repo.lookup("hello"))
    }

    @Test
    fun failureWithoutCache_keepsTheOriginalError() = runTest {
        val remote = FakeRemote(LookupResult.Failed(LookupError.Network))
        assertEquals(LookupResult.Failed(LookupError.Network), repo(remote).lookup("never-seen"))
    }

    @Test
    fun blankWord_isPassedThroughAndNotCached() = runTest {
        val remote = FakeRemote(LookupResult.Failed(LookupError.NotFound))
        assertEquals(LookupResult.Failed(LookupError.NotFound), repo(remote).lookup("  "))
        assertNull(db.wordCacheDao().find(""))
    }

    @Test
    fun cache_keepsOnlyTheMostRecentEntries() = runTest {
        val remote = FakeRemote(LookupResult.Found(hello))
        val repo = repo(remote, maxEntries = 2)
        listOf("one", "two", "three").forEachIndexed { i, word ->
            clock.time = 100L + i
            repo.lookup(word)
        }
        assertNull(db.wordCacheDao().find("one"))
        assertTrue(db.wordCacheDao().find("two") != null && db.wordCacheDao().find("three") != null)
    }

    @Test
    fun unreadableCache_isLoggedAndOriginalErrorReturned() = runTest {
        db.wordCacheDao().upsert(com.uit.vocabbuilder.data.local.entity.WordCacheEntity("hello", "not json {", 1))
        val remote = FakeRemote(LookupResult.Failed(LookupError.Network))
        assertEquals(LookupResult.Failed(LookupError.Network), repo(remote).lookup("hello"))
        assertEquals(1, logger.errors.size)
    }
}
