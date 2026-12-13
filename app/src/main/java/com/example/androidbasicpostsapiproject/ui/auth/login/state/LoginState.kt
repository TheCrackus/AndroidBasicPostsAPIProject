package com.example.androidbasicpostsapiproject.ui.auth.login.state

import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseState

/**
 * Immutable UI state snapshot for the Login screen.
 *
 * @property baseData Common loading, error, and dialog overlay state.
 * @property email Current value of the email input field.
 * @property password Current value of the password input field.
 */
data class LoginState(
    override val baseData: BaseData = BaseData(),
    val email: String = BASE_EMPTY_STRING,
    val password: String = BASE_EMPTY_STRING
) : BaseState
