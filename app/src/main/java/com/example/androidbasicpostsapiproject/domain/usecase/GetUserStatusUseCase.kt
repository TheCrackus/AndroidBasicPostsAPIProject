package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.GetUserStatusResult
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case that retrieves the authenticated user's current status message.
 *
 * @param authRepository Domain repository executing user status operations.
 */
class GetUserStatusUseCase(
    private val authRepository: AuthRepository
) {
    /**
     * Executes the status retrieval operation.
     *
     * @return Cold [Flow] emitting [NetworkResult.Loading] followed by [NetworkResult.Success]
     * with [GetUserStatusResult] or [NetworkResult.Error].
     */
    operator fun invoke(): Flow<NetworkResult<GetUserStatusResult>> {
        return authRepository.getUserStatus()
    }
}
