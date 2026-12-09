package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.core.common.network.NetworkErrorCodes
import com.challengeiberia.features.series.domain.model.SeriesDetails
import com.challengeiberia.features.series.domain.repository.SeriesRepository

/**
 * Fetches the full record of a single series. Validates that the id is
 * positive before delegating to the repository.
 */
class GetSeriesDetailsUseCase(
    private val seriesRepository: SeriesRepository,
) {

    suspend operator fun invoke(seriesId: Long): Resource<SeriesDetails> {
        if (seriesId <= 0) {
            return Resource.Error(NetworkErrorCodes.INVALID_SERIES_ID)
        }
        return seriesRepository.getSeriesDetails(seriesId)
    }
}
