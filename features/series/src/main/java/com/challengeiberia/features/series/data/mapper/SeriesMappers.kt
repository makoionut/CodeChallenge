package com.challengeiberia.features.series.data.mapper

import com.challengeiberia.features.series.data.dto.SearchShowDto
import com.challengeiberia.features.series.data.dto.ShowDto
import com.challengeiberia.features.series.domain.model.Series

/**
 * Regex-based HTML tag stripper for TVmaze `summary` fields.
 */
private val HTML_TAGS_REGEX = Regex("<[^>]*>")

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
