package com.example.androidbasicpostsapiproject.ui.auth.login.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEffect

/**
 * One-off side effects emitted by [LoginViewModel] for lifecycle-aware UI consumption.
 */
sealed interface LoginEffect : BaseEffect {

    /**
     * Signals that authentication succeeded and the session has been persisted, instructing the
     * navigation host to open the posts feed and clear Login from the back stack.
     */
    data object NavigateToFeed : LoginEffect
}
