package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case that authenticates an existing user via [AuthRepository.login].
 *
 * @param authRepository Authentication repository executing the login request and persisting the
 * resulting [UserSession].
 */
class LoginUseCase(
    private val authRepository: AuthRepository
) {

    /**
     * Triggers user login with the supplied [email] and [password].
     *
     * @param email User email address.
     * @param password User password.
     * @return Cold [Flow] emitting [NetworkResult.Loading], followed by [NetworkResult.Success]
     * with the persisted [UserSession] or [NetworkResult.Error].
     */
    operator fun invoke(
        email: String,
        password: String
    ): Flow<NetworkResult<UserSession>> {
        return authRepository.login(
            email = email,
            password = password
        )
    }
}
