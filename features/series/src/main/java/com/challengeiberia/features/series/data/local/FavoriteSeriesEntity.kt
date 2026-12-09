package com.challengeiberia.features.series.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for a favorite series. Stores the full snapshot of the show
 * so favorites can be rendered without any remote or in-memory data.
 */
@Entity(tableName = "favorite_series")
data class FavoriteSeriesEntity(
    @PrimaryKey val seriesId: Long,
    val name: String,
    val posterUrl: String?,
    val genres: String,
    val premieredYear: Int?,
    val rating: Double?,
    val summary: String?,
    val toggledAt: Long,
)
