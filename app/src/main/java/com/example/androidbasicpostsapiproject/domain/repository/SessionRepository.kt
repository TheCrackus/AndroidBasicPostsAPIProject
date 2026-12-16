package com.example.androidbasicpostsapiproject.domain.repository

import com.example.androidbasicpostsapiproject.domain.model.UserSession
import kotlinx.coroutines.flow.Flow

/**
 * Pure domain repository contract managing the authenticated [UserSession] as the single source
 * of truth and broadcasting one-off session-expiration notifications.
 */
interface SessionRepository {

    /**
     * Continuous stream of the currently persisted [UserSession], or `null` when unauthenticated.
     */
    val sessionFlow: Flow<UserSession?>

    /**
     * Hot stream emitting a signal whenever an active authenticated session expires on the server
     * (e.g. HTTP `401 Unauthorized` on a protected endpoint) and has been cleared automatically.
     */
    val sessionExpiredEvents: Flow<Unit>

    /**
     * Persists [session] and synchronizes any in-memory token cache before returning.
     *
     * @param session Authenticated [UserSession] to store.
     */
    suspend fun saveSession(session: UserSession)

    /**
     * Clears the persisted session and invalidates any in-memory token cache immediately.
     */
    suspend fun clearSession()

    /**
     * Idempotently clears the active session and notifies [sessionExpiredEvents] once when a
     * protected request fails due to an expired or rejected JWT.
     */
    fun notifySessionExpired()
}
