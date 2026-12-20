package com.example.androidbasicpostsapiproject.data.remote.datasource

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.remote.model.GetUserStatusResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdateUserStatusRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdateUserStatusResponseDto

/**
 * Remote data source contract abstracting authentication HTTP requests.
 */
interface AuthRemoteDataSource {

    /**
     * Submits a user login [request] to the remote backend.
     *
     * @param request Serialized login credentials (`email` and `password`).
     * @return [NetworkResult.Success] with [LoginResponseDto] or [NetworkResult.Error].
     */
    suspend fun login(request: LoginRequestDto): NetworkResult<LoginResponseDto>

    /**
     * Submits a user signup [request] to the remote backend.
     *
     * @param request Serialized signup credentials and display name.
     * @return [NetworkResult.Success] with [SignupResponseDto] or [NetworkResult.Error].
     */
    suspend fun signup(request: SignupRequestDto): NetworkResult<SignupResponseDto>

    /**
     * Executes `GET /auth/status` to retrieve the authenticated user's current status.
     *
     * @return [NetworkResult.Success] with [GetUserStatusResponseDto] or [NetworkResult.Error].
     */
    suspend fun getUserStatus(): NetworkResult<GetUserStatusResponseDto>

    /**
     * Executes `PATCH /auth/status` with the supplied [request] payload.
     *
     * @param request Serialized status update payload.
     * @return [NetworkResult.Success] with [UpdateUserStatusResponseDto] or [NetworkResult.Error].
     */
    suspend fun updateUserStatus(
        request: UpdateUserStatusRequestDto
    ): NetworkResult<UpdateUserStatusResponseDto>
}
