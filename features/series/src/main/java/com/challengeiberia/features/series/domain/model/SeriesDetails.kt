package com.challengeiberia.features.series.domain.model

/**
 * Domain model for the full TV series record, mapped from the TVmaze
 * `Show` JSON (detail payload). Carries no Android dependencies.
 */
data class SeriesDetails(
    val id: Long,
    val name: String,
    val type: String?,
    val language: String?,
    val genres: List<String>,
    val status: String?,
    val premieredDate: String?,
    val endedDate: String?,
    val averageRuntimeMinutes: Int?,
    val rating: Double?,
    val officialSite: String?,
    val networkName: String?,
    val scheduleSummary: String?,
    val summary: String?,
    val heroImageUrl: String?,
    val posterUrl: String?,
)

/**
 * Domain model for a cast member, mapped from the TVmaze `Cast` JSON.
 */
data class CastMember(
    val personId: Long,
    val personName: String,
    val characterName: String?,
    val imageUrl: String?,
)
