package com.example.androidbasicpostsapiproject.ui.auth.login.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEffect

/**
 * One-off side effects emitted by [LoginViewModel] for lifecycle-aware UI consumption.
 *
 * Prepared for future post-authentication navigation effects once JWT login is integrated.
 */
sealed interface LoginEffect : BaseEffect
