package com.challengeiberia.core.common.network

/**
 * Error codes used by [safeApiCall] when mapping network failures to [Resource.Error].
 */
object NetworkErrorCodes {
    const val NETWORK_UNAVAILABLE = 1001
    const val TIMEOUT = 1002
    const val HTTP_ERROR = 1003
    const val UNKNOWN = 1099

    /** The requested series id is not a valid (positive) identifier. */
    const val INVALID_SERIES_ID = 1100
}
