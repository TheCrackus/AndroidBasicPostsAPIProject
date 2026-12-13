package com.example.androidbasicpostsapiproject.ui.auth.signup.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEvent

/**
 * User actions and UI intents dispatched from the Signup screen to [SignupViewModel].
 */
sealed interface SignupEvent : BaseEvent {

    /**
     * Dispatched when the user modifies the email input field.
     *
     * @property email Updated email string.
     */
    data class OnEmailChange(val email: String) : SignupEvent

    /**
     * Dispatched when the user modifies the name input field.
     *
     * @property name Updated display name string.
     */
    data class OnNameChange(val name: String) : SignupEvent

    /**
     * Dispatched when the user modifies the password input field.
     *
     * @property password Updated password string.
     */
    data class OnPasswordChange(val password: String) : SignupEvent

    /** Dispatched when the user taps `SIGNUP` or triggers keyboard IME Done. */
    data object SubmitSignup : SignupEvent

    /** Dispatched when the user dismisses an active error dialog. */
    data object DismissError : SignupEvent

    /** Dispatched when the user taps the confirm button on the signup success dialog. */
    data object ConfirmSuccessDialog : SignupEvent

    /**
     * Dispatched when the user dismisses the signup success dialog via outside tap or system Back.
     */
    data object DismissSuccessDialog : SignupEvent
}
