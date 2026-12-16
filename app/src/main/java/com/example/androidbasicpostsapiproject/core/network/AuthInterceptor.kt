package com.example.androidbasicpostsapiproject.core.network

import com.example.androidbasicpostsapiproject.core.constants.AUTHORIZATION_HEADER
import com.example.androidbasicpostsapiproject.core.constants.AUTH_LOGIN_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.AUTH_SIGNUP_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.BEARER_TOKEN_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_UNAUTHORIZED
import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp application [Interceptor] that attaches the active JWT bearer token to protected API
 * requests and notifies the session layer when a protected endpoint responds with `401 Unauthorized`.
 *
 * Public authentication routes (`auth/login` and `auth/signup`) are passed through untouched so
 * credential failures (`401`) on login never trigger the global session-expiration flow.
 *
 * @param tokenProvider Non-blocking lambda returning the current in-memory cached JWT token, or
 * `null` when no authenticated session is active.
 * @param onSessionExpired Non-blocking callback invoked when a protected endpoint returns HTTP `401`.
 */
class AuthInterceptor(
    private val tokenProvider: () -> String?,
    private val onSessionExpired: () -> Unit
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val normalizedPath = originalRequest.url.encodedPath.trimStart(chars = charArrayOf('/'))

        if (isPublicAuthRoute(normalizedPath = normalizedPath)) {
            return chain.proceed(request = originalRequest)
        }

        val activeToken = tokenProvider()?.trim()?.takeIf { it.isNotEmpty() }

        val authenticatedRequest = if (activeToken != null) {
            originalRequest.newBuilder()
                .header(
                    name = AUTHORIZATION_HEADER,
                    value = "$BEARER_TOKEN_PREFIX$activeToken"
                )
                .build()
        } else {
            originalRequest
        }

        val response = chain.proceed(request = authenticatedRequest)

        if (response.code == HTTP_STATUS_UNAUTHORIZED) {
            onSessionExpired()
        }

        return response
    }

    private fun isPublicAuthRoute(normalizedPath: String): Boolean {
        return normalizedPath == AUTH_LOGIN_API_ENDPOINT ||
            normalizedPath == AUTH_SIGNUP_API_ENDPOINT
    }
}
