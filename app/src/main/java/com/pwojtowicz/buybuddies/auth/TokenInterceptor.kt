package com.pwojtowicz.buybuddies.auth

import android.util.Log
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import javax.inject.Inject

class TokenInterceptor @Inject constructor(
    private val authClient: AuthorizationClient
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Guests have no Firebase user, so their requests go out without a token
        val response = makeRequestWithToken(chain, originalRequest)

        if (response.code == 401 && response.request.header(AUTHORIZATION) != null) {
            Log.d(TAG, "Got 401, refreshing token and retrying")
            response.close()
            return makeRequestWithToken(chain, originalRequest, forceRefresh = true)
        }

        return response
    }

    private fun makeRequestWithToken(
        chain: Interceptor.Chain,
        originalRequest: Request,
        forceRefresh: Boolean = false
    ): Response {
        val token = runBlocking {
            try {
                authClient.getIdToken(forceRefresh)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get token", e)
                null
            }
        }

        val newRequest = if (token != null) {
            originalRequest.newBuilder()
                .header(AUTHORIZATION, "Bearer $token")
                .build()
        } else {
            originalRequest
        }

        return chain.proceed(newRequest)
    }

    companion object {
        private const val TAG = "TokenInterceptor"
        private const val AUTHORIZATION = "Authorization"
    }
}