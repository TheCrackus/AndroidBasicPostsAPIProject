package com.example.androidbasicpostsapiproject.ui.session

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEvent

/**
 * Global session actions dispatched from the application shell to [SessionViewModel].
 */
sealed interface SessionEvent : BaseEvent {

    /**
     * Dispatched when the user taps `Logout` in the top app bar to immediately clear the session
     * and return to Login without an intermediate confirmation dialog.
     */
    data object LogoutClick : SessionEvent

    /**
     * Dispatched when the user confirms or dismisses the global session-expired dialog.
     */
    data object DismissSessionExpiredDialog : SessionEvent
}
