package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.mapper.toDomain
import com.example.androidbasicpostsapiproject.data.remote.datasource.AuthRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.model.SignupRequestDto
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Default [AuthRepository] implementation backed by [AuthRemoteDataSource].
 *
 * Emits [NetworkResult.Loading] before executing the remote signup call, trims user-supplied input
 * fields into [SignupRequestDto], maps successful DTO responses to [SignupResult] via [toDomain],
 * and executes upstream work on [DispatcherProvider.io].
 *
 * @param remoteDataSource Remote data source executing authentication requests.
 * @param dispatchers Injectable [DispatcherProvider] controlling upstream execution context.
 */
class AuthRepositoryImpl(
    private val remoteDataSource: AuthRemoteDataSource,
    private val dispatchers: DispatcherProvider
) : AuthRepository {

    override fun signup(
        email: String,
        password: String,
        name: String
    ): Flow<NetworkResult<SignupResult>> = flow {
        emit(value = NetworkResult.Loading)

        val request = SignupRequestDto(
            email = email.trim(),
            password = password.trim(),
            name = name.trim()
        )

        when (val result = remoteDataSource.signup(request = request)) {
            is NetworkResult.Success -> emit(
                value = NetworkResult.Success(
                    data = result.data.toDomain()
                )
            )

            is NetworkResult.Error -> emit(
                value = result
            )

            is NetworkResult.Loading -> Unit
        }
    }.flowOn(context = dispatchers.io)
}
