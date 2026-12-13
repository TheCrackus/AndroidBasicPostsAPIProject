package com.example.androidbasicpostsapiproject.data.mapper

import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto
import com.example.androidbasicpostsapiproject.domain.model.SignupResult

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
