package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case that exposes one-off session-expiration events from [SessionRepository].
 *
 * @param sessionRepository Repository broadcasting automatic expiration signals.
 */
class ObserveSessionExpiredUseCase(
    private val sessionRepository: SessionRepository
) {

    /**
     * Returns a hot [Flow] emitting [Unit] whenever an active session is invalidated by the server.
     */
    operator fun invoke(): Flow<Unit> = sessionRepository.sessionExpiredEvents
}
