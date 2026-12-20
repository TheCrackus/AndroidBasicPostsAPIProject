package com.example.androidbasicpostsapiproject.core.network

import com.example.androidbasicpostsapiproject.core.constants.AUTHORIZATION_HEADER
import com.example.androidbasicpostsapiproject.core.constants.BEARER_TOKEN_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_FORBIDDEN
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_UNAUTHORIZED
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class AuthInterceptorTest {

    @Test
    fun `intercept attaches Bearer Authorization header on protected feed endpoints`() {
        var expiredCount = 0
        val interceptor = AuthInterceptor(
            tokenProvider = { "my-jwt-token" },
            onSessionExpired = { expiredCount++ }
        )
        val chain = FakeInterceptorChain(
            initialRequest = Request.Builder()
                .url(url = "http://10.0.2.2:8080/feed/posts?page=1")
                .build(),
            responseCode = 200
        )

        val response = interceptor.intercept(chain = chain)

        assertEquals(200, response.code)
        assertEquals(
            "${BEARER_TOKEN_PREFIX}my-jwt-token",
            chain.proceededRequest?.header(name = AUTHORIZATION_HEADER)
        )
        assertEquals(0, expiredCount)
    }

    @Test
    fun `intercept omits Authorization header and 401 expiration callback on auth login and signup`() {
        var expiredCount = 0
        val interceptor = AuthInterceptor(
            tokenProvider = { "stale-token" },
            onSessionExpired = { expiredCount++ }
        )

        val loginChain = FakeInterceptorChain(
            initialRequest = Request.Builder()
                .url(url = "http://10.0.2.2:8080/auth/login")
                .build(),
            responseCode = HTTP_STATUS_UNAUTHORIZED
        )
        val signupChain = FakeInterceptorChain(
            initialRequest = Request.Builder()
                .url(url = "http://10.0.2.2:8080/auth/signup")
                .build(),
            responseCode = HTTP_STATUS_UNAUTHORIZED
        )

        val loginResponse = interceptor.intercept(chain = loginChain)
        val signupResponse = interceptor.intercept(chain = signupChain)

        assertEquals(HTTP_STATUS_UNAUTHORIZED, loginResponse.code)
        assertEquals(HTTP_STATUS_UNAUTHORIZED, signupResponse.code)
        assertNull(loginChain.proceededRequest?.header(name = AUTHORIZATION_HEADER))
        assertNull(signupChain.proceededRequest?.header(name = AUTHORIZATION_HEADER))
        assertEquals(0, expiredCount)
    }

    @Test
    fun `intercept invokes onSessionExpired on 401 response for protected feed routes`() {
        var expiredCount = 0
        val interceptor = AuthInterceptor(
            tokenProvider = { "expired-jwt" },
            onSessionExpired = { expiredCount++ }
        )
        val chain = FakeInterceptorChain(
            initialRequest = Request.Builder()
                .url(url = "http://10.0.2.2:8080/feed/posts?page=1")
                .build(),
            responseCode = HTTP_STATUS_UNAUTHORIZED
        )

        val response = interceptor.intercept(chain = chain)

        assertEquals(HTTP_STATUS_UNAUTHORIZED, response.code)
        assertEquals(
            "${BEARER_TOKEN_PREFIX}expired-jwt",
            chain.proceededRequest?.header(name = AUTHORIZATION_HEADER)
        )
        assertEquals(1, expiredCount)
    }

    @Test
    fun `intercept does not invoke onSessionExpired on 403 Forbidden for protected feed routes`() {
        var expiredCount = 0
        val interceptor = AuthInterceptor(
            tokenProvider = { "valid-jwt" },
            onSessionExpired = { expiredCount++ }
        )
        val chain = FakeInterceptorChain(
            initialRequest = Request.Builder()
                .url(url = "http://10.0.2.2:8080/feed/post/post-99")
                .build(),
            responseCode = HTTP_STATUS_FORBIDDEN
        )

        val response = interceptor.intercept(chain = chain)

        assertEquals(HTTP_STATUS_FORBIDDEN, response.code)
        assertEquals(
            "${BEARER_TOKEN_PREFIX}valid-jwt",
            chain.proceededRequest?.header(name = AUTHORIZATION_HEADER)
        )
        assertEquals(0, expiredCount)
    }

    @Test
    fun `intercept omits Authorization header when tokenProvider returns null or blank`() {
        val interceptor = AuthInterceptor(
            tokenProvider = { "   " },
            onSessionExpired = {}
        )
        val chain = FakeInterceptorChain(
            initialRequest = Request.Builder()
                .url(url = "http://10.0.2.2:8080/feed/posts")
                .build(),
            responseCode = 200
        )

        interceptor.intercept(chain = chain)

        assertNull(chain.proceededRequest?.header(name = AUTHORIZATION_HEADER))
    }

    @Test
    fun `intercept attaches Bearer header and invokes onSessionExpired on 401 for auth status endpoint`() {
        var expiredCount = 0
        val interceptor = AuthInterceptor(
            tokenProvider = { "active-jwt" },
            onSessionExpired = { expiredCount++ }
        )

        val getStatusChain = FakeInterceptorChain(
            initialRequest = Request.Builder()
                .url(url = "http://10.0.2.2:8080/auth/status")
                .build(),
            responseCode = 200
        )
        val patchStatusChain = FakeInterceptorChain(
            initialRequest = Request.Builder()
                .url(url = "http://10.0.2.2:8080/auth/status")
                .build(),
            responseCode = HTTP_STATUS_UNAUTHORIZED
        )

        val getResponse = interceptor.intercept(chain = getStatusChain)
        val patchResponse = interceptor.intercept(chain = patchStatusChain)

        assertEquals(200, getResponse.code)
        assertEquals(
            "${BEARER_TOKEN_PREFIX}active-jwt",
            getStatusChain.proceededRequest?.header(name = AUTHORIZATION_HEADER)
        )
        assertEquals(HTTP_STATUS_UNAUTHORIZED, patchResponse.code)
        assertEquals(
            "${BEARER_TOKEN_PREFIX}active-jwt",
            patchStatusChain.proceededRequest?.header(name = AUTHORIZATION_HEADER)
        )
        assertEquals(1, expiredCount)
    }

    private class FakeInterceptorChain(
        private val initialRequest: Request,
        private val responseCode: Int
    ) : Interceptor.Chain {

        var proceededRequest: Request? = null

        override fun request(): Request = initialRequest

        override fun proceed(request: Request): Response {
            proceededRequest = request
            return Response.Builder()
                .request(request = request)
                .protocol(protocol = Protocol.HTTP_1_1)
                .code(code = responseCode)
                .message(message = "Test")
                .body(body = "".toResponseBody())
                .build()
        }

        override fun call(): Call = throw UnsupportedOperationException()
        override fun connection(): Connection? = null
        override fun connectTimeoutMillis(): Int = 0
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun readTimeoutMillis(): Int = 0
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 0
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }
}
