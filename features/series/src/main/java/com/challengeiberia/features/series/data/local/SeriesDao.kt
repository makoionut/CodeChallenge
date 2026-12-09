package com.challengeiberia.features.series.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for the `favorite_series` table.
 */
@Dao
interface SeriesDao {

    /** Observe all favorite rows, newest first. */
    @Query("SELECT * FROM favorite_series ORDER BY toggledAt DESC")
    fun observeFavoriteSeries(): Flow<List<FavoriteSeriesEntity>>

    /** Observe all favorite series ids as a cold Flow. */
    @Query("SELECT seriesId FROM favorite_series")
    fun observeFavoriteIds(): Flow<List<Long>>

    /** Insert (or replace) a favorite row. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteSeriesEntity)

    /** Remove a favorite row by series id. */
    @Query("DELETE FROM favorite_series WHERE seriesId = :seriesId")
    suspend fun removeFavorite(seriesId: Long)
}
