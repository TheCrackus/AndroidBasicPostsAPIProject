package com.example.androidbasicpostsapiproject.data.local

import com.example.androidbasicpostsapiproject.domain.model.UserSession
import kotlinx.coroutines.flow.Flow

/**
 * Local data source contract encapsulating asynchronous persistence of [UserSession].
 */
interface SessionLocalDataSource {

    /**
     * Stream emitting the stored [UserSession], or `null` when no valid session is persisted.
     */
    val sessionFlow: Flow<UserSession?>

    /**
     * Persists [session] transactionally to local storage.
     *
     * @param session Authenticated [UserSession] to store.
     */
    suspend fun saveSession(session: UserSession)

    /**
     * Removes all persisted session fields from local storage.
     */
    suspend fun clearSession()
}
