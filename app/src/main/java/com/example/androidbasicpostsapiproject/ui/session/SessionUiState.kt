package com.example.androidbasicpostsapiproject.ui.session

import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseState

/**
 * High-level authentication lifecycle status driving app startup routing and global session state.
 *
 * - [LOADING]: Initial DataStore hydration in progress; app waits before choosing start destination.
 * - [AUTHENTICATED]: Valid non-expired session is active; feed destinations are accessible.
 * - [UNAUTHENTICATED]: No active session or session has expired; login destination is active.
 */
enum class SessionStatus {
    LOADING,
    AUTHENTICATED,
    UNAUTHENTICATED
}

/**
 * Immutable UI state snapshot managed by [SessionViewModel] at the application shell level.
 *
 * @property baseData Shared overlay state carrying global notification dialogs (e.g. token
 * expiration notice).
 * @property status Current authentication status resolved from DataStore.
 */
data class SessionUiState(
    override val baseData: BaseData = BaseData(),
    val status: SessionStatus = SessionStatus.LOADING
) : BaseState
