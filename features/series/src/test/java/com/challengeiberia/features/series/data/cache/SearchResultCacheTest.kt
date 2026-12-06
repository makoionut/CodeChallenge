package com.challengeiberia.features.series.data.cache

import com.challengeiberia.features.series.domain.model.Series
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchResultCacheTest {

    private val cache = SearchResultCache()

    private fun series(id: Long) = Series(
        id = id,
        name = "Show $id",
        genres = listOf("Drama"),
        premieredYear = 2020,
        rating = 8.0,
        summary = null,
        posterUrl = null,
    )

    @Test
    fun `given entry cached 4 minutes ago when get then returns cached results`() {
        val now = 1_000_000L
        val results = listOf(series(1), series(2))
        cache.put("lost", results, now)

        val retrieved = cache.get("lost", now + 4 * 60 * 1000)

        assertEquals(results, retrieved)
    }

    @Test
    fun `given entry cached 6 minutes ago when get then returns null (expired)`() {
        val now = 1_000_000L
        cache.put("lost", listOf(series(1)), now)

        val retrieved = cache.get("lost", now + 6 * 60 * 1000)

        assertNull(retrieved)
    }

    @Test
    fun `given no entry for query when get then returns null`() {
        val retrieved = cache.get("unknown", 1_000_000L)

        assertNull(retrieved)
    }

    @Test
    fun `given put called twice for same query when get then returns latest results and timestamp`() {
        val firstPutTime = 1_000_000L
        val secondPutTime = 2_000_000L
        val firstResults = listOf(series(1))
        val secondResults = listOf(series(2), series(3))

        cache.put("lost", firstResults, firstPutTime)
        cache.put("lost", secondResults, secondPutTime)

        // Latest timestamp wins: 4 minutes after second put, still valid.
        assertEquals(secondResults, cache.get("lost", secondPutTime + 4 * 60 * 1000))
        // 6 minutes after the latest put, the entry has expired.
        assertNull(cache.get("lost", secondPutTime + 6 * 60 * 1000))
    }
}
