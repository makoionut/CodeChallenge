package com.challengeiberia.core.common.network

import android.util.Log

/**
 * Lightweight console logger for network/cache diagnostics.
 *
 * Uses [Log] on Android; falls back to stdout on JVM unit tests, where
 * `android.util.Log` is a stub that throws (or is a no-op) outside an
 * instrumented environment.
 */
object ApiLogger {

    private const val TAG = "ApiLogger"

    /** True when running on an Android runtime (not a plain JVM unit test). */
    private val isAndroidRuntime: Boolean = try {
        Class.forName("android.util.Log")
            .getMethod("isLoggable", String::class.java, Int::class.javaPrimitiveType)
            .invoke(null, TAG, Log.DEBUG) as Boolean
        true
    } catch (_: Throwable) {
        false
    }

    fun d(message: String) {
        if (isAndroidRuntime) {
            Log.d(TAG, message)
        } else {
            println("D/$TAG: $message")
        }
    }

    fun w(message: String) {
        if (isAndroidRuntime) {
            Log.w(TAG, message)
        } else {
            println("W/$TAG: $message")
        }
    }
}
