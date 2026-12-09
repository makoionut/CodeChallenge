package com.challengeiberia.features.series.data.mapper

import com.challengeiberia.features.series.data.dto.CastEntryDto
import com.challengeiberia.features.series.data.dto.ShowDetailsDto
import com.challengeiberia.features.series.domain.model.CastMember
import com.challengeiberia.features.series.domain.model.SeriesDetails

/**
 * Maps a TVmaze [ShowDetailsDto] to the [SeriesDetails] domain model:
 * - strips HTML tags from `summary`,
 * - maps `network.name` with `webChannel.name` fallback,
 * - builds a human-readable schedule summary from `schedule.days` + `time`,
 * - maps `image.original` with `image.medium` fallback for the hero image.
 */
fun ShowDetailsDto.toDomain(): SeriesDetails = SeriesDetails(
    id = id,
    name = name,
    type = type,
    language = language,
    genres = genres,
    status = status,
    premieredDate = premiered,
    endedDate = ended,
    averageRuntimeMinutes = averageRuntime,
    rating = rating?.average,
    officialSite = officialSite,
    networkName = network?.name ?: webChannel?.name,
    scheduleSummary = schedule?.let { schedule ->
        listOfNotNull(
            schedule.days.joinToString(", ").takeIf { it.isNotEmpty() },
            schedule.time?.takeIf { it.isNotEmpty() },
        )
            .joinToString(" ")
            .takeIf { it.isNotEmpty() }
    },
    summary = summary?.let { HTML_TAGS_REGEX.replace(it, "").trim() },
    heroImageUrl = image?.original ?: image?.medium,
    posterUrl = image?.medium,
)

/**
 * Maps a TVmaze [CastEntryDto] to the [CastMember] domain model.
 */
fun CastEntryDto.toDomain(): CastMember = CastMember(
    personId = person.id,
    personName = person.name,
    characterName = character?.name,
    imageUrl = person.image?.medium,
)
