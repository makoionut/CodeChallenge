package com.challengeiberia.features.series.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room database for the Series feature (favorites persistence).
 */
@Database(
    entities = [FavoriteSeriesEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SeriesDatabase : RoomDatabase() {

    abstract fun seriesDao(): SeriesDao

    companion object {
        fun create(context: Context): SeriesDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SeriesDatabase::class.java,
                "series.db",
            ).build()
    }
}
