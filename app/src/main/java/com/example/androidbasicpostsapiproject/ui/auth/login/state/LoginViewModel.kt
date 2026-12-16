package com.example.androidbasicpostsapiproject.ui.auth.login.state

import androidx.lifecycle.viewModelScope
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel
import com.example.androidbasicpostsapiproject.core.ui.state.toBaseError
import com.example.androidbasicpostsapiproject.domain.usecase.LoginUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ViewModel orchestrating the user login (`POST /auth/login`) flow under the [BaseViewModel]
 * UDF/MVI contract.
 *
 * Responsibilities:
 * - Tracks form inputs and per-field touch flags in [LoginState] for reactive inline validation.
 * - Guards [LoginEvent.LoginClick] with a *drop-while-active* [loginJob] check, marks fields as
 *   touched when submitted with invalid input, and prevents malformed server calls.
 * - Executes [LoginUseCase], emits [LoginEffect.NavigateToFeed] once the session is persisted on
 *   `200 OK`, and surfaces credential (`401`), server (`500`), or connectivity failures through
 *   [toBaseError].
 *
 * @param loginUseCase Domain use case authenticating credentials and persisting the JWT session.
 */
class LoginViewModel(
    private val loginUseCase: LoginUseCase
) : BaseViewModel<LoginState, LoginEvent, LoginEffect>(
    initialState = LoginState()
) {

    private var loginJob: Job? = null

    override fun onAction(event: LoginEvent) {
        when (event) {
            is LoginEvent.OnEmailChange -> updateState {
                copy(
                    email = event.email,
                    emailTouched = true
                )
            }

            is LoginEvent.OnPasswordChange -> updateState {
                copy(
                    password = event.password,
                    passwordTouched = true
                )
            }

            LoginEvent.LoginClick -> submitLogin()

            LoginEvent.DismissError -> updateState {
                copy(baseData = baseData.copy(error = null))
            }
        }
    }

    private fun submitLogin() {
        if (loginJob?.isActive == true) return

        val currentState = uiState.value
        if (!currentState.isEmailValid || !currentState.isPasswordValid) {
            updateState {
                copy(
                    emailTouched = true,
                    passwordTouched = true
                )
            }
            return
        }

        loginJob = viewModelScope.launch {
            loginUseCase(
                email = currentState.email.trim(),
                password = currentState.password.trim()
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> updateState {
                        copy(
                            baseData = baseData.copy(
                                isLoading = true,
                                error = null
                            )
                        )
                    }

                    is NetworkResult.Success -> {
                        updateState {
                            copy(
                                baseData = baseData.copy(
                                    isLoading = false,
                                    error = null
                                )
                            )
                        }
                        sendEffect(effect = LoginEffect.NavigateToFeed)
                    }

                    is NetworkResult.Error -> updateState {
                        copy(
                            baseData = baseData.copy(
                                isLoading = false,
                                error = result.toBaseError()
                            )
                        )
                    }
                }
            }
        }
    }
}
