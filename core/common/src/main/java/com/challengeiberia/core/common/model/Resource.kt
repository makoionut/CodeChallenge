package com.challengeiberia.core.common.model

/**
 * Standard wrapper for async operation results across the app.
 *
 * @param T the type of the data being wrapped.
 */
sealed interface Resource<out T> {

    /** Operation completed successfully with [data]. */
    data class Success<T>(val data: T) : Resource<T>

    /** Operation failed with an error [code]. */
    data class Error(val code: Int) : Resource<Nothing>

    /** Operation in progress. */
    data object Loading : Resource<Nothing>
}
