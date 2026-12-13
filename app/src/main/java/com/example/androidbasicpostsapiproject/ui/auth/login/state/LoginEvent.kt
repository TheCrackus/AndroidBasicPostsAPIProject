package com.example.androidbasicpostsapiproject.ui.auth.login.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEvent

/**
 * User actions and UI intents dispatched from the Login screen to [LoginViewModel].
 */
sealed interface LoginEvent : BaseEvent {

    /**
     * Dispatched when the user updates the email input field.
     *
     * @property email Updated email string.
     */
    data class OnEmailChange(val email: String) : LoginEvent

    /**
     * Dispatched when the user updates the password input field.
     *
     * @property password Updated password string.
     */
    data class OnPasswordChange(val password: String) : LoginEvent

    /**
     * Dispatched when the user taps the `LOGIN` button or confirms via keyboard IME.
     *
     * Currently a no-op placeholder until `POST /auth/login` JWT integration is implemented.
     */
    data object LoginClick : LoginEvent

    /** Dispatched when the user dismisses the error dialog rendered by the base overlay. */
    data object DismissError : LoginEvent
}
