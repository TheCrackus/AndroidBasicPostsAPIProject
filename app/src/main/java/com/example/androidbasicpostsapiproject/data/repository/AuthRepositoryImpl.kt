package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.core.constants.EMPTY_RESPONSE_ERROR_TITLE
import com.example.androidbasicpostsapiproject.core.constants.SESSION_DURATION_MILLIS
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.mapper.toDomain
import com.example.androidbasicpostsapiproject.data.mapper.toDomainOrNull
import com.example.androidbasicpostsapiproject.data.remote.datasource.AuthRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.model.LoginRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdateUserStatusRequestDto
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.model.UpdateUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.model.GetUserStatusResult
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import com.example.androidbasicpostsapiproject.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Default [AuthRepository] implementation backed by [AuthRemoteDataSource] and [SessionRepository].
 *
 * Emits [NetworkResult.Loading] before executing remote authentication requests, trims
 * user-supplied fields into request DTOs, persists validated [UserSession] instances on successful
 * login before emitting [NetworkResult.Success], and executes upstream work on
 * [DispatcherProvider.io].
 *
 * @param remoteDataSource Remote data source executing authentication requests.
 * @param sessionRepository Session repository persisting authenticated JWT sessions.
 * @param dispatchers Injectable [DispatcherProvider] controlling upstream execution context.
 * @param timeProvider Injectable clock returning current epoch milliseconds for deterministic
 * session expiration calculation and unit testing.
 */
class AuthRepositoryImpl(
    private val remoteDataSource: AuthRemoteDataSource,
    private val sessionRepository: SessionRepository,
    private val dispatchers: DispatcherProvider,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) : AuthRepository {

    override fun login(
        email: String,
        password: String
    ): Flow<NetworkResult<UserSession>> = flow {
        emit(value = NetworkResult.Loading)

        val request = LoginRequestDto(
            email = email.trim(),
            password = password.trim()
        )

        when (val result = remoteDataSource.login(request = request)) {
            is NetworkResult.Success -> {
                val expiresAtMillis = timeProvider() + SESSION_DURATION_MILLIS
                val session = result.data.toDomainOrNull(expiresAtMillis = expiresAtMillis)

                if (session != null) {
                    sessionRepository.saveSession(session = session)
                    emit(
                        value = NetworkResult.Success(
                            data = session
                        )
                    )
                } else {
                    emit(
                        value = NetworkResult.Error(
                            errorTitle = EMPTY_RESPONSE_ERROR_TITLE
                        )
                    )
                }
            }

            is NetworkResult.Error -> emit(
                value = result
            )

            is NetworkResult.Loading -> Unit
        }
    }.flowOn(context = dispatchers.io)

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

    override fun getUserStatus(): Flow<NetworkResult<GetUserStatusResult>> =
        flow {
            emit(value = NetworkResult.Loading)

            when (val result = remoteDataSource.getUserStatus()) {
                is NetworkResult.Success -> emit(
                    value = NetworkResult.Success(
                        data = result.data.toDomain()
                    )
                )

                is NetworkResult.Error -> emit(
                    value = result
                )

                NetworkResult.Loading -> Unit
            }
        }.flowOn(context = dispatchers.io)

    override fun updateUserStatus(
        status: String
    ): Flow<NetworkResult<UpdateUserStatusResult>> = flow {
        emit(value = NetworkResult.Loading)

        val request = UpdateUserStatusRequestDto(
            status = status.trim()
        )

        when (
            val result = remoteDataSource.updateUserStatus(
                request = request
            )
        ) {
            is NetworkResult.Success -> emit(
                value = NetworkResult.Success(
                    data = result.data.toDomain()
                )
            )

            is NetworkResult.Error -> emit(
                value = result
            )

            NetworkResult.Loading -> Unit
        }
    }.flowOn(context = dispatchers.io)
}
