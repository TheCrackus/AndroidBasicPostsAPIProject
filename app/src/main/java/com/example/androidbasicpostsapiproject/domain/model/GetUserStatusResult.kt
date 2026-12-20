package com.example.androidbasicpostsapiproject.domain.model

/**
 * Pure domain result representing the current authenticated user's status message fetched from
 * `GET /auth/status`.
 *
 * @property status Current normalized user status text.
 */
data class GetUserStatusResult(
    val status: String
)
