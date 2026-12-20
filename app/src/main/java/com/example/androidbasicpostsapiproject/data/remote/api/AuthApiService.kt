package com.example.androidbasicpostsapiproject.data.remote.api

import com.example.androidbasicpostsapiproject.core.constants.AUTH_LOGIN_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.AUTH_SIGNUP_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.AUTH_USER_STATUS_API_ENDPOINT
import com.example.androidbasicpostsapiproject.data.remote.model.GetUserStatusResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdateUserStatusResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdateUserStatusRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT

/**
 * Retrofit service interface defining authentication endpoints on the Node.js REST API.
 */
interface AuthApiService {

    /**
     * Authenticates an existing user via `POST /auth/login`.
     *
     * @param request JSON payload containing `email` and `password`.
     * @return Retrofit [Response] wrapping [LoginResponseDto] (`200 OK` on success).
     */
    @POST(value = AUTH_LOGIN_API_ENDPOINT)
    suspend fun login(
        @Body request: LoginRequestDto
    ): Response<LoginResponseDto>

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

    /**
     * Fetches the authenticated user's status via `GET /auth/status`.
     *
     * @return Retrofit [Response] wrapping [GetUserStatusResponseDto] (`200 OK` on success).
     */
    @GET(value = AUTH_USER_STATUS_API_ENDPOINT)
    suspend fun getUserStatus(): Response<GetUserStatusResponseDto>

    /**
     * Updates the authenticated user's status via `PATCH /auth/status`.
     *
     * @param request JSON payload containing the new `status`.
     * @return Retrofit [Response] wrapping [UpdateUserStatusResponseDto] (`200 OK` on success).
     */
    @PATCH(value = AUTH_USER_STATUS_API_ENDPOINT)
    suspend fun updateUserStatus(
        @Body request: UpdateUserStatusRequestDto
    ): Response<UpdateUserStatusResponseDto>
}
