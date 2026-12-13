package com.example.androidbasicpostsapiproject.ui.auth.signup.state

import com.example.androidbasicpostsapiproject.core.constants.AUTH_EMAIL_REGEX_PATTERN
import com.example.androidbasicpostsapiproject.core.constants.AUTH_PASSWORD_MIN_LENGTH
import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseState

private val AUTH_EMAIL_REGEX = Regex(pattern = AUTH_EMAIL_REGEX_PATTERN)

/**
 * Immutable UI state snapshot for the Signup screen (`PUT /auth/signup`).
 *
 * Encapsulates reactive client-side validation rules mirrored from the backend (`routes/auth.js`)
 * using pure Kotlin regex validation so it remains fully testable in local JVM unit tests without
 * Android framework dependencies. Inline error visibility is gated on per-field interaction flags
 * (`*Touched`) so freshly opened empty forms do not display premature validation errors.
 *
 * @property baseData Common loading, error, and notification dialog overlay state.
 * @property email Current value of the email input field.
 * @property name Current value of the user name input field.
 * @property password Current value of the password input field.
 * @property emailTouched `true` once the user has modified [email].
 * @property nameTouched `true` once the user has modified [name].
 * @property passwordTouched `true` once the user has modified [password].
 * @property isSignupCompleted `true` after a `201 Created` response while awaiting success dialog
 * confirmation or dismissal before navigating to Login.
 */
data class SignupState(
    override val baseData: BaseData = BaseData(),
    val email: String = BASE_EMPTY_STRING,
    val name: String = BASE_EMPTY_STRING,
    val password: String = BASE_EMPTY_STRING,
    val emailTouched: Boolean = false,
    val nameTouched: Boolean = false,
    val passwordTouched: Boolean = false,
    val isSignupCompleted: Boolean = false
) : BaseState {

    /** `true` when trimmed [email] is non-empty and matches [AUTH_EMAIL_REGEX_PATTERN]. */
    val isEmailValid: Boolean
        get() = email.trim().let { trimmed ->
            trimmed.isNotEmpty() && AUTH_EMAIL_REGEX.matches(input = trimmed)
        }

    /** `true` when trimmed [name] is non-empty. */
    val isNameValid: Boolean
        get() = name.trim().isNotEmpty()

    /** `true` when trimmed [password] meets [AUTH_PASSWORD_MIN_LENGTH]. */
    val isPasswordValid: Boolean
        get() = password.trim().length >= AUTH_PASSWORD_MIN_LENGTH

    /** `true` when the email field should display its inline validation error. */
    val showEmailError: Boolean
        get() = emailTouched && !isEmailValid

    /** `true` when the name field should display its inline validation error. */
    val showNameError: Boolean
        get() = nameTouched && !isNameValid

    /** `true` when the password field should display its inline validation error. */
    val showPasswordError: Boolean
        get() = passwordTouched && !isPasswordValid

    /** `true` when all fields are valid and no signup submission is currently in progress. */
    val isSubmitEnabled: Boolean
        get() = isEmailValid && isNameValid && isPasswordValid && !baseData.isLoading
}
