package com.challengeiberia.features.series.domain.model

/**
 * Domain error codes for the Series feature. Mapped to user-facing strings
 * in the UI layer; carries no Android dependencies.
 */
enum class SeriesError {
    NETWORK,
    TIMEOUT,
    HTTP,
    UNKNOWN,
}
