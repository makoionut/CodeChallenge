package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.features.series.domain.model.Series
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetTopPopularUseCaseTest {

    private val useCase = GetTopPopularUseCase()

    private fun series(id: Long, rating: Double?) = Series(
        id = id,
        name = "Show $id",
        genres = listOf("Drama"),
        premieredYear = 2020,
        rating = rating,
        summary = null,
        posterUrl = null,
    )

    @Test
    fun `given catalog with 10 shows (2 unrated) when invoke then returns 7 ordered by rating desc`() {
        val catalog = listOf(
            series(1, 5.0),
            series(2, 9.5),
            series(3, null),
            series(4, 7.0),
            series(5, 8.0),
            series(6, null),
            series(7, 6.5),
            series(8, 9.0),
            series(9, 7.5),
            series(10, 8.5),
        )

        val result = useCase(catalog)

        assertEquals(7, result.size)
        assertEquals(
            listOf(9.5, 9.0, 8.5, 8.0, 7.5, 7.0, 6.5),
            result.map { it.rating },
        )
        assertTrue(result.none { it.rating == null })
    }

    @Test
    fun `given catalog with fewer than 7 rated shows when invoke then returns all rated shows`() {
        val catalog = listOf(
            series(1, 5.0),
            series(2, null),
            series(3, 7.0),
        )

        val result = useCase(catalog)

        assertEquals(2, result.size)
        assertEquals(listOf(7.0, 5.0), result.map { it.rating })
    }
}
