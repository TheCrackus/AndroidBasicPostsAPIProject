package com.example.androidbasicpostsapiproject.data.remote.datasource

import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.network.safeApiCall
import com.example.androidbasicpostsapiproject.data.remote.api.AuthApiService
import com.example.androidbasicpostsapiproject.data.remote.model.LoginRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto
import kotlinx.serialization.json.Json

/**
 * Default [AuthRemoteDataSource] implementation delegating authentication HTTP requests to
 * [AuthApiService] through [safeApiCall] on [DispatcherProvider.io].
 *
 * @param apiService Retrofit service executing authentication endpoints.
 * @param dispatchers Injectable [DispatcherProvider] supplying the IO dispatcher.
 * @param json Shared [Json] instance used to parse structured API error responses.
 */
class AuthRemoteDataSourceImpl(
    private val apiService: AuthApiService,
    private val dispatchers: DispatcherProvider,
    private val json: Json
) : AuthRemoteDataSource {

    override suspend fun login(request: LoginRequestDto): NetworkResult<LoginResponseDto> {
        return safeApiCall(
            dispatcher = dispatchers.io,
            json = json
        ) {
            apiService.login(request = request)
        }
    }

    override suspend fun signup(request: SignupRequestDto): NetworkResult<SignupResponseDto> {
        return safeApiCall(
            dispatcher = dispatchers.io,
            json = json
        ) {
            apiService.signup(request = request)
        }
    }
}
