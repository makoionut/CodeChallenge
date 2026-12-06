package com.challengeiberia.features.series.domain.model

/**
 * Domain model for a TV series, mapped from the TVmaze `Show` JSON.
 */
data class Series(
    val id: Long,
    val name: String,
    val genres: List<String>,
    val premieredYear: Int?,
    val rating: Double?,
    val summary: String?,
    val posterUrl: String?,
    val isFavorite: Boolean = false,
)
