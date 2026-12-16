package com.example.androidbasicpostsapiproject.data.remote.datasource

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.remote.model.LoginRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto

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
}
