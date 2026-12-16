package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.data.local.SessionLocalDataSource
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.repository.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference

/**
 * Default [SessionRepository] implementation combining transactional DataStore persistence via
 * [SessionLocalDataSource] with a non-blocking in-memory token cache ([AtomicReference]) for
 * synchronous OkHttp interceptor access.
 *
 * Guarantees:
 * - [getCachedToken] never blocks OkHttp threads on disk I/O and stays synchronized with
 *   [localDataSource] via [externalScope] as well as inline updates in [saveSession] and
 *   [clearSession].
 * - [notifySessionExpired] is idempotent across concurrent HTTP `401` responses: it atomically
 *   clears [cachedToken] via [AtomicReference.getAndSet], skips duplicate notifications once the
 *   token is already cleared, persists the cleanup in [externalScope], and emits a single signal
 *   on [sessionExpiredEvents].
 *
 * @param localDataSource DataStore-backed local session persistence layer.
 * @param externalScope Application-scoped [CoroutineScope] keeping the memory cache hydrated and
 * executing non-blocking cleanup on token expiration.
 */
class SessionRepositoryImpl(
    private val localDataSource: SessionLocalDataSource,
    private val externalScope: CoroutineScope
) : SessionRepository {

    private val cachedToken = AtomicReference<String?>(null)

    private val _sessionExpiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override val sessionExpiredEvents: Flow<Unit> = _sessionExpiredEvents.asSharedFlow()

    override val sessionFlow: Flow<UserSession?> = localDataSource.sessionFlow
        .onEach { session ->
            cachedToken.set(session?.token)
        }
        .shareIn(
            scope = externalScope,
            started = SharingStarted.Eagerly,
            replay = 1
        )

    /**
     * Returns the latest in-memory cached JWT bearer token without performing disk I/O.
     *
     * @return Active JWT token string, or `null` when unauthenticated.
     */
    fun getCachedToken(): String? = cachedToken.get()

    override suspend fun saveSession(session: UserSession) {
        localDataSource.saveSession(session = session)
        cachedToken.set(session.token)
    }

    override suspend fun clearSession() {
        cachedToken.set(null)
        localDataSource.clearSession()
    }

    override fun notifySessionExpired() {
        val previousToken = cachedToken.getAndSet(null) ?: return
        if (previousToken.isBlank()) return

        externalScope.launch {
            localDataSource.clearSession()
        }

        _sessionExpiredEvents.tryEmit(value = Unit)
    }
}
