package com.example.androidbasicpostsapiproject.domain.model

/**
 * Pure domain representation of an authenticated user session backed by a server-issued JWT.
 *
 * The JWT [token] is treated as an opaque credential on the client; ownership checks rely on the
 * explicit [userId] returned by `POST /auth/login` and local expiration checks compare against
 * [expiresAtMillis].
 *
 * @property token Opaque bearer JWT sent in the `Authorization` header on protected requests.
 * @property userId Authenticated user identifier used to evaluate post ownership in the UI.
 * @property expiresAtMillis Epoch timestamp in milliseconds at which the session expires.
 */
data class UserSession(
    val token: String,
    val userId: String,
    val expiresAtMillis: Long
) {

    /**
     * Evaluates whether this session has reached or passed its expiration timestamp.
     *
     * @param nowMillis Current epoch timestamp in milliseconds.
     * @return `true` when [nowMillis] is greater than or equal to [expiresAtMillis].
     */
    fun isExpired(nowMillis: Long): Boolean = nowMillis >= expiresAtMillis
}
