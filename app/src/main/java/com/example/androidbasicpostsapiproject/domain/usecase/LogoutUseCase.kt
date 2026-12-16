package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.domain.repository.SessionRepository

/**
 * Domain use case that immediately clears the persisted user session and in-memory token cache.
 *
 * @param sessionRepository Repository owning session persistence.
 */
class LogoutUseCase(
    private val sessionRepository: SessionRepository
) {

    /**
     * Clears the active session via [SessionRepository.clearSession].
     */
    suspend operator fun invoke() = sessionRepository.clearSession()
}
