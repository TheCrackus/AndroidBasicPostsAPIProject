package com.example.androidbasicpostsapiproject.ui.session

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.repository.SessionRepository
import com.example.androidbasicpostsapiproject.domain.usecase.LogoutUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.ObserveSessionExpiredUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.ObserveSessionUseCase
import com.example.androidbasicpostsapiproject.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `cold start with valid non-expired session transitions to AUTHENTICATED without dialog`() =
        runTest {
            val now = 1_000_000L
            val repository = FakeSessionRepository(
                initialSession = UserSession(
                    token = "jwt-valid",
                    userId = "user-1",
                    expiresAtMillis = now + 60_000L
                )
            )
            val viewModel = buildViewModel(
                repository = repository,
                nowMillis = now
            )
            advanceUntilIdle()

            assertEquals(SessionStatus.AUTHENTICATED, viewModel.uiState.value.status)
            assertNull(viewModel.uiState.value.baseData.dialog)
            assertEquals(0, repository.clearCalls)
        }

    @Test
    fun `cold start without session transitions to UNAUTHENTICATED without dialog`() = runTest {
        val repository = FakeSessionRepository(initialSession = null)
        val viewModel = buildViewModel(repository = repository)
        advanceUntilIdle()

        assertEquals(SessionStatus.UNAUTHENTICATED, viewModel.uiState.value.status)
        assertNull(viewModel.uiState.value.baseData.dialog)
    }

    @Test
    fun `cold start with expired session clears storage, sets UNAUTHENTICATED, and shows INFO dialog`() =
        runTest {
            val now = 5_000_000L
            val repository = FakeSessionRepository(
                initialSession = UserSession(
                    token = "jwt-expired",
                    userId = "user-1",
                    expiresAtMillis = now
                )
            )
            val viewModel = buildViewModel(
                repository = repository,
                nowMillis = now
            )
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(SessionStatus.UNAUTHENTICATED, state.status)
            assertEquals(1, repository.clearCalls)
            assertNull(repository.sessionState.value)

            val dialog = state.baseData.dialog
            assertNotNull(dialog)
            assertEquals(BaseDialogType.INFO, dialog?.type)
            assertEquals(UiText.StringResource(resId = R.string.session_expired_title), dialog?.title)
            assertEquals(
                UiText.StringResource(resId = R.string.session_expired_message),
                dialog?.message
            )

            viewModel.onAction(event = SessionEvent.DismissSessionExpiredDialog)
            assertNull(viewModel.uiState.value.baseData.dialog)
        }

    @Test
    fun `LogoutClick clears session directly without confirmation dialog and emits NavigateToLogin`() =
        runTest {
            val now = 1_000_000L
            val repository = FakeSessionRepository(
                initialSession = UserSession(
                    token = "jwt-valid",
                    userId = "user-1",
                    expiresAtMillis = now + 60_000L
                )
            )
            val viewModel = buildViewModel(
                repository = repository,
                nowMillis = now
            )
            advanceUntilIdle()

            val effects = mutableListOf<SessionEffect>()
            val effectJob = launch {
                effects.add(viewModel.uiEffects.first())
            }

            viewModel.onAction(event = SessionEvent.LogoutClick)
            advanceUntilIdle()

            assertEquals(1, repository.clearCalls)
            assertNull(repository.sessionState.value)
            assertEquals(SessionStatus.UNAUTHENTICATED, viewModel.uiState.value.status)
            assertNull(viewModel.uiState.value.baseData.dialog)
            assertEquals(listOf(SessionEffect.NavigateToLogin), effects)

            effectJob.cancel()
        }

    @Test
    fun `sessionExpiredEvents transitions to UNAUTHENTICATED, shows expiration dialog, and emits NavigateToLogin`() =
        runTest {
            val now = 1_000_000L
            val repository = FakeSessionRepository(
                initialSession = UserSession(
                    token = "jwt-valid",
                    userId = "user-1",
                    expiresAtMillis = now + 60_000L
                )
            )
            val viewModel = buildViewModel(
                repository = repository,
                nowMillis = now
            )
            advanceUntilIdle()

            val effects = mutableListOf<SessionEffect>()
            val effectJob = launch {
                effects.add(viewModel.uiEffects.first())
            }

            repository.emitSessionExpired()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(SessionStatus.UNAUTHENTICATED, state.status)
            assertNotNull(state.baseData.dialog)
            assertEquals(BaseDialogType.INFO, state.baseData.dialog?.type)
            assertEquals(
                UiText.StringResource(resId = R.string.session_expired_title),
                state.baseData.dialog?.title
            )
            assertEquals(listOf(SessionEffect.NavigateToLogin), effects)

            effectJob.cancel()
        }

    private fun buildViewModel(
        repository: SessionRepository,
        nowMillis: Long = 1_000_000L
    ): SessionViewModel {
        return SessionViewModel(
            observeSessionUseCase = ObserveSessionUseCase(sessionRepository = repository),
            observeSessionExpiredUseCase = ObserveSessionExpiredUseCase(
                sessionRepository = repository
            ),
            logoutUseCase = LogoutUseCase(sessionRepository = repository),
            timeProvider = { nowMillis }
        )
    }

    private class FakeSessionRepository(
        initialSession: UserSession? = null
    ) : SessionRepository {

        val sessionState = MutableStateFlow<UserSession?>(value = initialSession)
        private val expiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        var clearCalls: Int = 0

        override val sessionFlow: Flow<UserSession?> = sessionState
        override val sessionExpiredEvents: Flow<Unit> = expiredEvents

        override suspend fun saveSession(session: UserSession) {
            sessionState.value = session
        }

        override suspend fun clearSession() {
            clearCalls++
            sessionState.value = null
        }

        override fun notifySessionExpired() {
            sessionState.value = null
            expiredEvents.tryEmit(value = Unit)
        }

        fun emitSessionExpired() {
            sessionState.value = null
            expiredEvents.tryEmit(value = Unit)
        }
    }
}
