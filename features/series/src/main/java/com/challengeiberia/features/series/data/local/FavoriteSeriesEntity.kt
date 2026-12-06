package com.challengeiberia.features.series.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for a favorited series.
 */
@Entity(tableName = "favorite_series")
data class FavoriteSeriesEntity(
    @PrimaryKey val seriesId: Long,
    val name: String,
    val posterUrl: String?,
    val toggledAt: Long,
)
