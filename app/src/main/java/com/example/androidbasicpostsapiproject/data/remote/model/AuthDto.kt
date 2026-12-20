package com.example.androidbasicpostsapiproject.data.remote.model

import com.example.androidbasicpostsapiproject.core.constants.AUTH_EMAIL_DTO
import com.example.androidbasicpostsapiproject.core.constants.AUTH_NAME_DTO
import com.example.androidbasicpostsapiproject.core.constants.AUTH_PASSWORD_DTO
import com.example.androidbasicpostsapiproject.core.constants.AUTH_RESPONSE_MESSAGE_DTO
import com.example.androidbasicpostsapiproject.core.constants.AUTH_TOKEN_DTO
import com.example.androidbasicpostsapiproject.core.constants.AUTH_USER_ID_DTO
import com.example.androidbasicpostsapiproject.core.constants.AUTH_USER_STATUS_DTO
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * JSON request payload sent to `POST /auth/login` to authenticate an existing user.
 *
 * @property email User email address.
 * @property password Plaintext password verified server-side against the stored hash.
 */
@Serializable
data class LoginRequestDto(
    @SerialName(value = AUTH_EMAIL_DTO)
    val email: String,
    @SerialName(value = AUTH_PASSWORD_DTO)
    val password: String
)

/**
 * JSON response envelope returned by `POST /auth/login` on `200 OK`.
 *
 * @property token Server-issued bearer JWT, if present.
 * @property userId Authenticated user identifier, if present.
 */
@Serializable
data class LoginResponseDto(
    @SerialName(value = AUTH_TOKEN_DTO)
    val token: String? = null,
    @SerialName(value = AUTH_USER_ID_DTO)
    val userId: String? = null
)

/**
 * JSON request payload sent to `PUT /auth/signup` to register a new user account.
 *
 * @property email User email address.
 * @property password Plaintext password transmitted over the request body for server-side hashing.
 * @property name User display name.
 */
@Serializable
data class SignupRequestDto(
    @SerialName(value = AUTH_EMAIL_DTO)
    val email: String,
    @SerialName(value = AUTH_PASSWORD_DTO)
    val password: String,
    @SerialName(value = AUTH_NAME_DTO)
    val name: String
)

/**
 * JSON response envelope returned by `PUT /auth/signup` on `201 Created`.
 *
 * @property message Server confirmation message, if present.
 * @property userId Identifier of the newly created user, if present.
 */
@Serializable
data class SignupResponseDto(
    @SerialName(value = AUTH_RESPONSE_MESSAGE_DTO)
    val message: String? = null,
    @SerialName(value = AUTH_USER_ID_DTO)
    val userId: String? = null
)

/**
 * JSON response envelope returned by `GET /auth/status` on `200 OK`.
 *
 * @property status Current status message of the authenticated user, if present.
 */
@Serializable
data class GetUserStatusResponseDto(
    @SerialName(value = AUTH_USER_STATUS_DTO)
    val status: String? = null
)

/**
 * JSON request payload sent to `PATCH /auth/status` to update the authenticated user's status.
 *
 * @property status New status text to persist server-side.
 */
@Serializable
data class UpdateUserStatusRequestDto(
    @SerialName(value = AUTH_USER_STATUS_DTO)
    val status: String
)

/**
 * JSON response envelope returned by `PATCH /auth/status` on `200 OK`.
 *
 * @property message Server confirmation message, if present.
 * @property status Updated status text echoed by the server, if present.
 */
@Serializable
data class UpdateUserStatusResponseDto(
    @SerialName(value = AUTH_RESPONSE_MESSAGE_DTO)
    val message: String? = null,
    @SerialName(value = AUTH_USER_STATUS_DTO)
    val status: String? = null
)
