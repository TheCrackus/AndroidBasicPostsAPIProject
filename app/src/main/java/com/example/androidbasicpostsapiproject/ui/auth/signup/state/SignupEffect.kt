package com.example.androidbasicpostsapiproject.ui.auth.signup.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEffect

/**
 * One-off side effects emitted by [SignupViewModel] for lifecycle-aware UI consumption.
 */
sealed interface SignupEffect : BaseEffect {

    /** Navigates the user to the Login screen after acknowledging account creation. */
    data object NavigateToLogin : SignupEffect
}
