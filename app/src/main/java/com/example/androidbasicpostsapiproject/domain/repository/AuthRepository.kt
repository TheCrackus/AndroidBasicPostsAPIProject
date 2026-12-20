package com.example.androidbasicpostsapiproject.domain.repository

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.model.UpdateUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.model.GetUserStatusResult
import kotlinx.coroutines.flow.Flow

/**
 * Pure domain repository contract for user authentication operations.
 */
interface AuthRepository {

    /**
     * Authenticates an existing user with [email] and [password] via `POST /auth/login`.
     *
     * Implementations should emit [NetworkResult.Loading] before executing the remote request,
     * persist the returned [UserSession] before emitting [NetworkResult.Success], or emit
     * [NetworkResult.Error] on credential, validation, or network failure.
     *
     * @param email User email address.
     * @param password User password.
     * @return Cold [Flow] emitting lifecycle states for the login request.
     */
    fun login(
        email: String,
        password: String
    ): Flow<NetworkResult<UserSession>>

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

    /**
     * Fetches the authenticated user's current status message via `GET /auth/status`.
     *
     * Implementations should emit [NetworkResult.Loading] before executing the remote request,
     * followed by either [NetworkResult.Success] with [GetUserStatusResult] or
     * [NetworkResult.Error] on authentication or network failure.
     *
     * @return Cold [Flow] emitting lifecycle states for the status fetch request.
     */
    fun getUserStatus(): Flow<NetworkResult<GetUserStatusResult>>

    /**
     * Updates the authenticated user's status message via `PATCH /auth/status`.
     *
     * Implementations should emit [NetworkResult.Loading] before executing the remote request,
     * followed by either [NetworkResult.Success] with [UpdateUserStatusResult] or
     * [NetworkResult.Error] on validation, authentication, or network failure.
     *
     * @param status New status message to persist for the active user.
     * @return Cold [Flow] emitting lifecycle states for the status update request.
     */
    fun updateUserStatus(
        status: String
    ): Flow<NetworkResult<UpdateUserStatusResult>>
}
