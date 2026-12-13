package com.example.androidbasicpostsapiproject.domain.model

/**
 * Pure domain model representing the outcome of a successful user signup operation.
 *
 * @property message Server confirmation message returned upon account creation.
 * @property userId Unique identifier assigned to the newly created user.
 */
data class SignupResult(
    val message: String,
    val userId: String
)
