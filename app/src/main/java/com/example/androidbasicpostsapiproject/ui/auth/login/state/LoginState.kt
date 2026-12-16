package com.example.androidbasicpostsapiproject.ui.auth.login.state

import com.example.androidbasicpostsapiproject.core.constants.AUTH_EMAIL_REGEX_PATTERN
import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseState

private val LOGIN_EMAIL_REGEX = Regex(pattern = AUTH_EMAIL_REGEX_PATTERN)

/**
 * Immutable UI state snapshot for the Login screen (`POST /auth/login`).
 *
 * Encapsulates reactive client-side validation rules using pure Kotlin regex validation so it
 * remains fully testable in local JVM unit tests without Android framework dependencies. Inline
 * error visibility is gated on per-field interaction flags (`*Touched`) so freshly opened forms do
 * not show premature errors.
 *
 * @property baseData Common loading, error, and dialog overlay state.
 * @property email Current value of the email input field.
 * @property password Current value of the password input field.
 * @property emailTouched `true` once the user has modified [email] or attempted submission.
 * @property passwordTouched `true` once the user has modified [password] or attempted submission.
 */
data class LoginState(
    override val baseData: BaseData = BaseData(),
    val email: String = BASE_EMPTY_STRING,
    val password: String = BASE_EMPTY_STRING,
    val emailTouched: Boolean = false,
    val passwordTouched: Boolean = false
) : BaseState {

    /** `true` when trimmed [email] is non-empty and matches [AUTH_EMAIL_REGEX_PATTERN]. */
    val isEmailValid: Boolean
        get() = email.trim().let { trimmed ->
            trimmed.isNotEmpty() && LOGIN_EMAIL_REGEX.matches(input = trimmed)
        }

    /** `true` when trimmed [password] is non-empty. */
    val isPasswordValid: Boolean
        get() = password.trim().isNotEmpty()

    /** `true` when the email field should display its inline validation error. */
    val showEmailError: Boolean
        get() = emailTouched && !isEmailValid

    /** `true` when the password field should display its inline validation error. */
    val showPasswordError: Boolean
        get() = passwordTouched && !isPasswordValid

    /** `true` when both fields are valid and no login request is currently in progress. */
    val isSubmitEnabled: Boolean
        get() = isEmailValid && isPasswordValid && !baseData.isLoading
}
