package com.challengeiberia.features.series.data.dto

import kotlinx.serialization.Serializable

/**
 * Mirrors the full TVmaze `Show` JSON shape for the detail payload
 * (superset of [ShowDto]). Only declares fields the screen uses;
 * unknown fields are ignored by kotlinx-serialization.
 */
@Serializable
data class ShowDetailsDto(
    val id: Long,
    val name: String,
    val type: String? = null,
    val language: String? = null,
    val genres: List<String> = emptyList(),
    val status: String? = null,
    val averageRuntime: Int? = null,
    val premiered: String? = null,
    val ended: String? = null,
    val officialSite: String? = null,
    val schedule: ScheduleDto? = null,
    val rating: RatingDto? = null,
    val network: NetworkDto? = null,
    val webChannel: NetworkDto? = null,
    val summary: String? = null,
    val image: ImageDto? = null,
)

@Serializable
data class ScheduleDto(
    val time: String? = null,
    val days: List<String> = emptyList(),
)

@Serializable
data class NetworkDto(
    val name: String? = null,
    val country: CountryDto? = null,
)

@Serializable
data class CountryDto(
    val name: String? = null,
    val code: String? = null,
)

@Serializable
data class PersonDto(
    val id: Long,
    val name: String,
    val image: ImageDto? = null,
)

@Serializable
data class CharacterDto(
    val name: String? = null,
)

@Serializable
data class CastEntryDto(
    val person: PersonDto,
    val character: CharacterDto? = null,
)
