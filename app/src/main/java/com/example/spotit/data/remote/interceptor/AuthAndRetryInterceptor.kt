package com.example.spotit.data.remote.interceptor

import com.example.spotit.core.common.AppConstants
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Dynamically rewrites base URL from user preferences (if set), attaches
 * optional Bearer auth token, and retries transient 5xx / IO errors safely.
 */
@Singleton
class AuthAndRetryInterceptor @Inject constructor(
    private val preferencesDataStore: UserPreferencesDataStore
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val prefs = runBlocking { preferencesDataStore.getSnapshot() }
        var request = chain.request()

        val customBase = prefs.serverBaseUrl.trim().trimEnd('/')
        val parsedCustomBase = if (customBase.isNotBlank()) customBase.toHttpUrlOrNull() else null
        if (parsedCustomBase != null) {
            val newUrl = request.url.newBuilder()
                .scheme(parsedCustomBase.scheme)
                .host(parsedCustomBase.host)
                .port(parsedCustomBase.port)
                .build()
            request = request.newBuilder().url(newUrl).build()
        }

        val reqBuilder = request.newBuilder()
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
        if (prefs.authToken.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${prefs.authToken}")
        }
        val finalRequest = reqBuilder.build()

        var attempt = 0
        var lastException: IOException? = null
        while (attempt < AppConstants.SYNC_RETRY_MAX_ATTEMPTS) {
            try {
                val response = chain.proceed(finalRequest)
                if (response.code !in 500..599 || attempt == AppConstants.SYNC_RETRY_MAX_ATTEMPTS - 1) {
                    return response
                }
                response.close()
            } catch (e: IOException) {
                lastException = e
                if (attempt == AppConstants.SYNC_RETRY_MAX_ATTEMPTS - 1) throw e
            }
            attempt++
            Thread.sleep((300L * attempt))
        }
        throw lastException ?: IOException("Network request failed after retries")
    }
}
