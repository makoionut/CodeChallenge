package com.challengeiberia.features.series.data.remote

import com.challengeiberia.features.series.data.dto.CastEntryDto
import com.challengeiberia.features.series.data.dto.SearchShowDto
import com.challengeiberia.features.series.data.dto.ShowDetailsDto
import com.challengeiberia.features.series.data.dto.ShowDto
import retrofit2.http.GET
import retrofit2.http.Path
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

    /** Full show record for the detail screen. */
    @GET("shows/{id}")
    suspend fun getShow(@Path("id") id: Long): ShowDetailsDto

    /** Cast list of a show. Returns `[{ person, character }]`. */
    @GET("shows/{id}/cast")
    suspend fun getShowCast(@Path("id") id: Long): List<CastEntryDto>
}
