package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.UpdateUserStatusResult
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case that updates the authenticated user's status message.
 *
 * @param authRepository Domain repository executing user status operations.
 */
class UpdateUserStatusUseCase(
    private val authRepository: AuthRepository
) {
    /**
     * Executes the status update operation for the active user.
     *
     * @param status New status message to submit.
     * @return Cold [Flow] emitting [NetworkResult.Loading] followed by [NetworkResult.Success]
     * with [UpdateUserStatusResult] or [NetworkResult.Error].
     */
    operator fun invoke(
        status: String
    ): Flow<NetworkResult<UpdateUserStatusResult>> {
        return authRepository.updateUserStatus(
            status = status
        )
    }
}
