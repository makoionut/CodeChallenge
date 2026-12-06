package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.features.series.domain.model.Series

/**
 * Pure function deriving the Top 7 popular shows from the catalog:
 * ordered by `rating` descending, skipping shows without a rating.
 */
class GetTopPopularUseCase {

    operator fun invoke(catalog: List<Series>): List<Series> =
        catalog
            .filter { it.rating != null }
            .sortedByDescending { it.rating }
            .take(TOP_POPULAR_COUNT)

    companion object {
        const val TOP_POPULAR_COUNT = 7
    }
}
