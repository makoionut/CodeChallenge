package com.challengeiberia.features.series.data.mapper

import com.challengeiberia.features.series.data.dto.SearchShowDto
import com.challengeiberia.features.series.data.dto.ShowDto
import com.challengeiberia.features.series.data.local.FavoriteSeriesEntity
import com.challengeiberia.features.series.domain.model.Series

/**
 * Regex-based HTML tag stripper for TVmaze `summary` fields.
 * Shared by the library and details mappers.
 */
internal val HTML_TAGS_REGEX = Regex("<[^>]*>")

/**
 * Parses the leading `yyyy` segment of the TVmaze `premiered` ISO date.
 */
private val PREMIERED_YEAR_REGEX = Regex("^(\\d{4})")

/**
 * Maps a TVmaze [ShowDto] to the [Series] domain model:
 * - strips HTML tags from `summary`,
 * - parses the year from `premiered`,
 * - maps `image.medium` as the poster URL.
 */
fun ShowDto.toDomain(): Series = Series(
    id = id,
    name = name,
    genres = genres,
    premieredYear = premiered?.let { PREMIERED_YEAR_REGEX.find(it)?.groupValues?.get(1)?.toIntOrNull() },
    rating = rating?.average,
    summary = summary?.let { HTML_TAGS_REGEX.replace(it, "").trim() },
    posterUrl = image?.medium,
)

fun SearchShowDto.toDomain(): Series = show.toDomain()

/**
 * Maps a [Series] to its Room [FavoriteSeriesEntity] snapshot:
 * genres are stored as a comma-separated string.
 */
fun Series.toEntity(toggledAt: Long): FavoriteSeriesEntity = FavoriteSeriesEntity(
    seriesId = id,
    name = name,
    posterUrl = posterUrl,
    genres = genres.joinToString(SEPARATOR),
    premieredYear = premieredYear,
    rating = rating,
    summary = summary,
    toggledAt = toggledAt,
)

/**
 * Maps a [FavoriteSeriesEntity] back to the [Series] domain model.
 */
fun FavoriteSeriesEntity.toDomain(): Series = Series(
    id = seriesId,
    name = name,
    genres = genres.split(SEPARATOR).filter { it.isNotBlank() },
    premieredYear = premieredYear,
    rating = rating,
    summary = summary,
    posterUrl = posterUrl,
    isFavorite = true,
)

private const val SEPARATOR = ",\u0001"
