package com.challengeiberia.features.series.data.cache

import com.challengeiberia.features.series.domain.model.Series

/**
 * In-memory, per-query search result cache with a 5-minute TTL.
 *
 * Time is injected via the `now` parameter so TTL expiry is deterministic
 * and unit-testable.
 */
class SearchResultCache {

    data class CacheEntry(
        val query: String,
        val results: List<Series>,
        val cachedAt: Long,
    )

    private val entries = HashMap<String, CacheEntry>()

    /**
     * Returns the cached results for [query], or null if absent or older than
     * [CACHE_TTL_MS] relative to [now].
     */
    fun get(query: String, now: Long): List<Series>? {
        val entry = entries[query] ?: return null
        return if (now - entry.cachedAt < CACHE_TTL_MS) entry.results else null
    }

    /** Stores [results] for [query] with [now] as the cache timestamp. */
    fun put(query: String, results: List<Series>, now: Long) {
        entries[query] = CacheEntry(query = query, results = results, cachedAt = now)
    }

    companion object {
        const val CACHE_TTL_MS = 5 * 60 * 1000L
    }
}
