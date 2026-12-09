package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.features.series.domain.model.CastMember
import com.challengeiberia.features.series.domain.repository.SeriesRepository

/**
 * Fetches the cast list of a single series, delegating to the repository.
 */
class GetSeriesCastUseCase(
    private val seriesRepository: SeriesRepository,
) {

    suspend operator fun invoke(seriesId: Long): Resource<List<CastMember>> =
        seriesRepository.getCast(seriesId)
}
