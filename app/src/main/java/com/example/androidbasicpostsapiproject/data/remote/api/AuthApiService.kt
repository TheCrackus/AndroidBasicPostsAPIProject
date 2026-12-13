package com.example.androidbasicpostsapiproject.data.remote.api

import com.example.androidbasicpostsapiproject.core.constants.AUTH_SIGNUP_API_ENDPOINT
import com.example.androidbasicpostsapiproject.data.remote.model.SignupRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.PUT

/**
 * Retrofit service interface defining authentication endpoints on the Node.js REST API.
 */
interface AuthApiService {

    /**
     * Registers a new user account via `PUT /auth/signup`.
     *
     * @param request JSON payload containing `email`, `password`, and `name`.
     * @return Retrofit [Response] wrapping [SignupResponseDto] (`201 Created` on success).
     */
    @PUT(value = AUTH_SIGNUP_API_ENDPOINT)
    suspend fun signup(
        @Body request: SignupRequestDto
    ): Response<SignupResponseDto>
}
