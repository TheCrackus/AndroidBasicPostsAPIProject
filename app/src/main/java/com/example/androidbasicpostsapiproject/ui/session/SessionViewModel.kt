package com.example.androidbasicpostsapiproject.ui.session

import androidx.lifecycle.viewModelScope
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialog
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.domain.usecase.LogoutUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.ObserveSessionExpiredUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.ObserveSessionUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Application-level [BaseViewModel] coordinating persistent authentication state, direct logout,
 * and automatic session expiration (both local timestamp expiry on startup and server HTTP `401`
 * responses on protected routes).
 *
 * Responsibilities:
 * - Resolves startup [SessionStatus] (`LOADING` -> `AUTHENTICATED` or `UNAUTHENTICATED`) from
 *   [ObserveSessionUseCase] so the app shell avoids flashing Login when a valid session exists.
 * - Detects locally expired sessions via [timeProvider], clears them through [LogoutUseCase], and
 *   surfaces an informational [BaseDialog] notifying the user that the token expired.
 * - Observes [ObserveSessionExpiredUseCase] to redirect to Login and show the expiration notice
 *   when a protected request returns `401 Unauthorized`.
 * - Executes direct logout on [SessionEvent.LogoutClick] without confirmation dialogs, clearing
 *   session persistence and emitting [SessionEffect.NavigateToLogin].
 *
 * @param observeSessionUseCase Use case streaming the persisted session.
 * @param observeSessionExpiredUseCase Use case streaming server-triggered expiration signals.
 * @param logoutUseCase Use case clearing DataStore and the in-memory token cache.
 * @param timeProvider Injectable clock returning current epoch milliseconds for testability.
 */
class SessionViewModel(
    private val observeSessionUseCase: ObserveSessionUseCase,
    private val observeSessionExpiredUseCase: ObserveSessionExpiredUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) : BaseViewModel<SessionUiState, SessionEvent, SessionEffect>(
    initialState = SessionUiState()
) {

    private var logoutJob: Job? = null

    init {
        observeSession()
        observeSessionExpired()
    }

    override fun onAction(event: SessionEvent) {
        when (event) {
            SessionEvent.LogoutClick -> performDirectLogout()

            SessionEvent.DismissSessionExpiredDialog -> updateState {
                copy(
                    baseData = baseData.copy(
                        dialog = null
                    )
                )
            }
        }
    }

    private fun observeSession() {
        viewModelScope.launch {
            observeSessionUseCase().collect { session ->
                when {
                    session == null -> updateState {
                        copy(status = SessionStatus.UNAUTHENTICATED)
                    }

                    session.isExpired(nowMillis = timeProvider()) -> {
                        val wasAuthenticated = uiState.value.status == SessionStatus.AUTHENTICATED

                        logoutUseCase()

                        updateState {
                            copy(
                                status = SessionStatus.UNAUTHENTICATED,
                                baseData = baseData.copy(
                                    dialog = buildSessionExpiredDialog()
                                )
                            )
                        }

                        if (wasAuthenticated) {
                            sendEffect(effect = SessionEffect.NavigateToLogin)
                        }
                    }

                    else -> updateState {
                        copy(
                            status = SessionStatus.AUTHENTICATED,
                            baseData = baseData.copy(
                                dialog = null
                            )
                        )
                    }
                }
            }
        }
    }

    private fun observeSessionExpired() {
        viewModelScope.launch {
            observeSessionExpiredUseCase().collect {
                updateState {
                    copy(
                        status = SessionStatus.UNAUTHENTICATED,
                        baseData = baseData.copy(
                            dialog = buildSessionExpiredDialog()
                        )
                    )
                }

                sendEffect(effect = SessionEffect.NavigateToLogin)
            }
        }
    }

    private fun performDirectLogout() {
        if (logoutJob?.isActive == true) return

        logoutJob = viewModelScope.launch {
            logoutUseCase()

            updateState {
                copy(
                    status = SessionStatus.UNAUTHENTICATED,
                    baseData = baseData.copy(
                        dialog = null
                    )
                )
            }

            sendEffect(effect = SessionEffect.NavigateToLogin)
        }
    }

    private fun buildSessionExpiredDialog(): BaseDialog {
        return BaseDialog(
            title = UiText.StringResource(resId = R.string.session_expired_title),
            message = UiText.StringResource(resId = R.string.session_expired_message),
            confirmButtonText = UiText.StringResource(resId = R.string.btn_accept),
            type = BaseDialogType.INFO
        )
    }
}
