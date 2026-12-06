package com.challengeiberia.features.series.data.dto

import kotlinx.serialization.Serializable

/**
 * Mirrors the TVmaze `Show` JSON shape (only the fields the feature uses).
 */
@Serializable
data class ShowDto(
    val id: Long,
    val name: String,
    val genres: List<String> = emptyList(),
    val premiered: String? = null,
    val rating: RatingDto? = null,
    val summary: String? = null,
    val image: ImageDto? = null,
)

@Serializable
data class RatingDto(
    val average: Double? = null,
)

@Serializable
data class ImageDto(
    val medium: String? = null,
    val original: String? = null,
)

@Serializable
data class SearchShowDto(
    val score: Double = 0.0,
    val show: ShowDto,
)
