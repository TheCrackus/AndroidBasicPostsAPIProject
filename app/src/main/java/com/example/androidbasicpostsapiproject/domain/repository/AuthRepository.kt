package com.example.androidbasicpostsapiproject.domain.repository

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import kotlinx.coroutines.flow.Flow

/**
 * Pure domain repository contract for user authentication operations.
 */
interface AuthRepository {

    /**
     * Registers a new user account with the provided [email], [password], and display [name].
     *
     * Implementations should emit [NetworkResult.Loading] before executing the remote request,
     * followed by either [NetworkResult.Success] with the created [SignupResult] or
     * [NetworkResult.Error] on validation or network failure.
     *
     * @param email User email address.
     * @param password User password meeting backend length constraints.
     * @param name User display name.
     * @return Cold [Flow] emitting lifecycle states for the signup request.
     */
    fun signup(
        email: String,
        password: String,
        name: String
    ): Flow<NetworkResult<SignupResult>>
}
