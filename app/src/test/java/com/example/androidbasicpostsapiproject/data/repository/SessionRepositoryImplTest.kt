package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.data.local.SessionLocalDataSource
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionRepositoryImplTest {

    @Test
    fun `saveSession, sessionFlow, and clearSession keep local store and memory cache synchronized`() =
        runTest {
            val localDataSource = FakeSessionLocalDataSource()
            val repository = SessionRepositoryImpl(
                localDataSource = localDataSource,
                externalScope = backgroundScope
            )
            runCurrent()

            assertNull(repository.getCachedToken())
            assertNull(repository.sessionFlow.first())

            val expectedSession = UserSession(
                token = "jwt-abc",
                userId = "user-1",
                expiresAtMillis = 9_999_999L
            )

            repository.saveSession(session = expectedSession)
            runCurrent()

            assertEquals("jwt-abc", repository.getCachedToken())
            assertEquals(expectedSession, repository.sessionFlow.first())
            assertEquals(expectedSession, localDataSource.storedSession.value)

            repository.clearSession()
            runCurrent()

            assertNull(repository.getCachedToken())
            assertNull(repository.sessionFlow.first())
            assertNull(localDataSource.storedSession.value)
        }

    @Test
    fun `notifySessionExpired is idempotent across concurrent 401 calls and emits once`() =
        runTest {
            val initialSession = UserSession(
                token = "jwt-active",
                userId = "user-1",
                expiresAtMillis = 9_999_999L
            )
            val localDataSource = FakeSessionLocalDataSource(initialSession = initialSession)
            val repository = SessionRepositoryImpl(
                localDataSource = localDataSource,
                externalScope = backgroundScope
            )
            runCurrent()

            assertEquals("jwt-active", repository.getCachedToken())

            val expiredEmissions = mutableListOf<Unit>()
            val collectorJob = backgroundScope.launch {
                repository.sessionExpiredEvents.collect { event ->
                    expiredEmissions.add(event)
                }
            }
            runCurrent()

            repository.notifySessionExpired()
            repository.notifySessionExpired()
            repository.notifySessionExpired()
            runCurrent()

            assertNull(repository.getCachedToken())
            assertNull(localDataSource.storedSession.value)
            assertEquals(1, localDataSource.clearCalls)
            assertEquals(1, expiredEmissions.size)

            collectorJob.cancel()
        }

    @Test
    fun `notifySessionExpired does nothing when no active session token is cached`() = runTest {
        val localDataSource = FakeSessionLocalDataSource(initialSession = null)
        val repository = SessionRepositoryImpl(
            localDataSource = localDataSource,
            externalScope = backgroundScope
        )
        runCurrent()

        val expiredEmissions = mutableListOf<Unit>()
        val collectorJob = backgroundScope.launch {
            repository.sessionExpiredEvents.collect { event ->
                expiredEmissions.add(event)
            }
        }
        runCurrent()

        repository.notifySessionExpired()
        runCurrent()

        assertEquals(0, localDataSource.clearCalls)
        assertEquals(0, expiredEmissions.size)

        collectorJob.cancel()
    }

    private class FakeSessionLocalDataSource(
        initialSession: UserSession? = null
    ) : SessionLocalDataSource {

        val storedSession = MutableStateFlow<UserSession?>(value = initialSession)
        var clearCalls: Int = 0

        override val sessionFlow: Flow<UserSession?> = storedSession

        override suspend fun saveSession(session: UserSession) {
            storedSession.value = session
        }

        override suspend fun clearSession() {
            clearCalls++
            storedSession.value = null
        }
    }
}
