package com.challengeiberia.core.common.navigation

import kotlinx.serialization.Serializable

/**
 * Global navigation route for the Series Details screen.
 *
 * @property seriesId the TVmaze show id whose details are displayed.
 */
@Serializable
data class SeriesDetailsRoute(val seriesId: Long)
