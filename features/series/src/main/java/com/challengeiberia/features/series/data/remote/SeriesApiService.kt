package com.challengeiberia.features.series.data.remote

import com.challengeiberia.features.series.data.dto.SearchShowDto
import com.challengeiberia.features.series.data.dto.ShowDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit contract for the TVmaze API endpoints used by the feature.
 */
interface SeriesApiService {

    /** Search shows by free-text query. Returns `[{ score, show }]`. */
    @GET("search/shows")
    suspend fun searchShows(@Query("q") query: String): List<SearchShowDto>

    /** Full show catalog (250 shows/page). */
    @GET("shows")
    suspend fun getShows(@Query("page") page: Int): List<ShowDto>
}
