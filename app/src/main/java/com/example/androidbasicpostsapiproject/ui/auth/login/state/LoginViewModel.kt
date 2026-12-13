package com.example.androidbasicpostsapiproject.ui.auth.login.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel

/**
 * ViewModel managing local form state for the Login screen under the [BaseViewModel] UDF/MVI
 * contract.
 *
 * In the current iteration, this ViewModel strictly manages input state (`email`, `password`) and
 * error dismissal without performing network calls; [LoginEvent.LoginClick] is intentionally a
 * no-op until JWT login is implemented.
 */
class LoginViewModel : BaseViewModel<LoginState, LoginEvent, LoginEffect>(
    initialState = LoginState()
) {

    override fun onAction(event: LoginEvent) {
        when (event) {
            is LoginEvent.OnEmailChange -> updateState {
                copy(email = event.email)
            }

            is LoginEvent.OnPasswordChange -> updateState {
                copy(password = event.password)
            }

            LoginEvent.LoginClick -> Unit

            LoginEvent.DismissError -> updateState {
                copy(baseData = baseData.copy(error = null))
            }
        }
    }
}
