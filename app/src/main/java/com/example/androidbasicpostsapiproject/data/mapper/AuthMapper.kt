package com.example.androidbasicpostsapiproject.data.mapper

import com.example.androidbasicpostsapiproject.data.remote.model.GetUserStatusResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdateUserStatusResponseDto
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.model.UpdateUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.model.GetUserStatusResult

/**
 * Maps a network [LoginResponseDto] envelope into a pure domain [UserSession], or returns `null`
 * when either [LoginResponseDto.token] or [LoginResponseDto.userId] is null or blank.
 *
 * @param expiresAtMillis Epoch timestamp in milliseconds at which the session expires.
 * @return Validated domain [UserSession], or `null` if required fields are absent.
 */
fun LoginResponseDto.toDomainOrNull(expiresAtMillis: Long): UserSession? {
    val normalizedToken = this.token?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val normalizedUserId = this.userId?.trim()?.takeIf { it.isNotBlank() } ?: return null

    return UserSession(
        token = normalizedToken,
        userId = normalizedUserId,
        expiresAtMillis = expiresAtMillis
    )
}

/**
 * Maps a network [SignupResponseDto] envelope into a pure domain [SignupResult], trimming optional
 * text fields and normalizing missing values to empty strings.
 *
 * @return Domain [SignupResult] containing normalized `message` and `userId`.
 */
fun SignupResponseDto.toDomain(): SignupResult {
    return SignupResult(
        message = this.message?.trim().orEmpty(),
        userId = this.userId?.trim().orEmpty()
    )
}

/**
 * Maps a network [GetUserStatusResponseDto] envelope into a pure domain [GetUserStatusResult],
 * trimming optional status text and normalizing missing values to an empty string.
 *
 * @return Domain [GetUserStatusResult] containing the normalized `status`.
 */
fun GetUserStatusResponseDto.toDomain(): GetUserStatusResult {
    return GetUserStatusResult(
        status = this.status?.trim().orEmpty()
    )
}

/**
 * Maps a network [UpdateUserStatusResponseDto] envelope into a pure domain
 * [UpdateUserStatusResult], trimming optional text fields and normalizing missing values to empty
 * strings.
 *
 * @return Domain [UpdateUserStatusResult] containing normalized `message` and `status`.
 */
fun UpdateUserStatusResponseDto.toDomain(): UpdateUserStatusResult {
    return UpdateUserStatusResult(
        message = this.message?.trim().orEmpty(),
        status = this.status?.trim().orEmpty()
    )
}
