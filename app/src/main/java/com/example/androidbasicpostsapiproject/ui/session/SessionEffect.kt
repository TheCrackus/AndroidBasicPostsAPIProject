package com.example.androidbasicpostsapiproject.ui.session

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEffect

/**
 * One-off global navigation effects emitted by [SessionViewModel].
 */
sealed interface SessionEffect : BaseEffect {

    /**
     * Instructs the app shell to navigate to Login while clearing the entire navigation back stack.
     */
    data object NavigateToLogin : SessionEffect
}
