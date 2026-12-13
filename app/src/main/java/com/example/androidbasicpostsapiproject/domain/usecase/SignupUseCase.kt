package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case responsible for registering a new user account via [AuthRepository].
 *
 * @param repository Authentication repository executing the signup request.
 */
class SignupUseCase(
    private val repository: AuthRepository
) {

    /**
     * Executes the user signup flow for the given [email], [password], and [name].
     *
     * @param email User email address.
     * @param password User password.
     * @param name User display name.
     * @return Cold [Flow] emitting [NetworkResult.Loading] followed by [NetworkResult.Success]
     * with [SignupResult] or [NetworkResult.Error].
     */
    operator fun invoke(
        email: String,
        password: String,
        name: String
    ): Flow<NetworkResult<SignupResult>> {
        return repository.signup(
            email = email,
            password = password,
            name = name
        )
    }
}
