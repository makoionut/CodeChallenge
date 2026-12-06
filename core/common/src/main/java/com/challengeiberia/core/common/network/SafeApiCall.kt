package com.challengeiberia.core.common.network

import com.challengeiberia.core.common.model.Resource
import kotlinx.coroutines.TimeoutCancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Wraps a suspend network call into a [Resource], mapping common failure types
 * to stable error codes:
 * - [UnknownHostException] / [IOException] -> [NetworkErrorCodes.NETWORK_UNAVAILABLE]
 * - [SocketTimeoutException] / timeout cancellation -> [NetworkErrorCodes.TIMEOUT]
 * - [HttpException] -> [NetworkErrorCodes.HTTP_ERROR]
 * - anything else -> [NetworkErrorCodes.UNKNOWN]
 *
 * Swallowing the original exception here is intentional: the wrapper's
 * contract is to translate failures into [Resource.Error] codes for the UI.
 */
@Suppress("TooGenericExceptionCaught", "SwallowedException")
suspend fun <T : Any> safeApiCall(apiCall: suspend () -> T): Resource<T> =
    try {
        Resource.Success(apiCall())
    } catch (e: SocketTimeoutException) {
        Resource.Error(NetworkErrorCodes.TIMEOUT)
    } catch (e: TimeoutCancellationException) {
        Resource.Error(NetworkErrorCodes.TIMEOUT)
    } catch (e: UnknownHostException) {
        Resource.Error(NetworkErrorCodes.NETWORK_UNAVAILABLE)
    } catch (e: IOException) {
        Resource.Error(NetworkErrorCodes.NETWORK_UNAVAILABLE)
    } catch (e: HttpException) {
        Resource.Error(NetworkErrorCodes.HTTP_ERROR)
    } catch (e: Exception) {
        Resource.Error(NetworkErrorCodes.UNKNOWN)
    }
