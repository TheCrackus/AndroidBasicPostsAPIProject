package com.example.androidbasicpostsapiproject.domain.model

/**
 * Pure domain result returned after updating the authenticated user's status via
 * `PATCH /auth/status`.
 *
 * @property message Server confirmation message.
 * @property status Updated normalized user status text reported by the server.
 */
data class UpdateUserStatusResult(
    val message: String,
    val status: String
)
