package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case that exposes the persisted [UserSession] stream from [SessionRepository].
 *
 * @param sessionRepository Repository providing the single source of truth for session state.
 */
class ObserveSessionUseCase(
    private val sessionRepository: SessionRepository
) {

    /**
     * Returns a continuous [Flow] emitting the current [UserSession] or `null` when signed out.
     */
    operator fun invoke(): Flow<UserSession?> = sessionRepository.sessionFlow
}
