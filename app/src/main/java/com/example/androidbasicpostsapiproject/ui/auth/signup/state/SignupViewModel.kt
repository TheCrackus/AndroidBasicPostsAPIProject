package com.example.androidbasicpostsapiproject.ui.auth.signup.state

import androidx.lifecycle.viewModelScope
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialog
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.core.ui.state.toBaseError
import com.example.androidbasicpostsapiproject.domain.usecase.SignupUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ViewModel orchestrating the user registration (`PUT /auth/signup`) flow under the [BaseViewModel]
 * UDF/MVI contract.
 *
 * Responsibilities:
 * - Tracks form input state and per-field touch flags in [SignupState] for reactive inline
 *   validation.
 * - Guards [SignupEvent.SubmitSignup] with a *drop-while-active* [signupJob] check and
 *   [SignupState.isSubmitEnabled] validation so rapid taps or invalid forms cannot trigger
 *   duplicate or malformed server requests.
 * - Displays a [BaseDialog] (`BaseDialogType.SUCCESS`) upon `201 Created` and maps validation,
 *   server, or connectivity errors via [toBaseError] while preserving form inputs for correction.
 * - Emits [SignupEffect.NavigateToLogin] once and clears signup state upon either confirming or
 *   dismissing the success dialog.
 *
 * @param signupUseCase Domain use case executing account registration.
 */
class SignupViewModel(
    private val signupUseCase: SignupUseCase
) : BaseViewModel<SignupState, SignupEvent, SignupEffect>(
    initialState = SignupState()
) {

    private var signupJob: Job? = null

    override fun onAction(event: SignupEvent) {
        when (event) {
            is SignupEvent.OnEmailChange -> updateState {
                copy(
                    email = event.email,
                    emailTouched = true
                )
            }

            is SignupEvent.OnNameChange -> updateState {
                copy(
                    name = event.name,
                    nameTouched = true
                )
            }

            is SignupEvent.OnPasswordChange -> updateState {
                copy(
                    password = event.password,
                    passwordTouched = true
                )
            }

            SignupEvent.SubmitSignup -> submitSignup()

            SignupEvent.DismissError -> updateState {
                copy(baseData = baseData.copy(error = null))
            }

            SignupEvent.ConfirmSuccessDialog,
            SignupEvent.DismissSuccessDialog -> handleSuccessDialogClosed()
        }
    }

    private fun submitSignup() {
        if (signupJob?.isActive == true) return

        val currentState = uiState.value
        if (!currentState.isSubmitEnabled) return

        signupJob = viewModelScope.launch {
            signupUseCase(
                email = currentState.email.trim(),
                password = currentState.password.trim(),
                name = currentState.name.trim()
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

                    is NetworkResult.Success -> updateState {
                        copy(
                            isSignupCompleted = true,
                            baseData = baseData.copy(
                                isLoading = false,
                                error = null,
                                dialog = BaseDialog(
                                    title = UiText.StringResource(
                                        resId = R.string.auth_signup_success_title
                                    ),
                                    message = UiText.StringResource(
                                        resId = R.string.auth_signup_success_message
                                    ),
                                    confirmButtonText = UiText.StringResource(
                                        resId = R.string.btn_accept
                                    ),
                                    type = BaseDialogType.SUCCESS
                                )
                            )
                        )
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

    private fun handleSuccessDialogClosed() {
        val shouldNavigateToLogin = uiState.value.isSignupCompleted

        if (shouldNavigateToLogin) {
            updateState {
                copy(
                    email = BASE_EMPTY_STRING,
                    name = BASE_EMPTY_STRING,
                    password = BASE_EMPTY_STRING,
                    emailTouched = false,
                    nameTouched = false,
                    passwordTouched = false,
                    isSignupCompleted = false,
                    baseData = baseData.copy(dialog = null)
                )
            }

            sendEffect(effect = SignupEffect.NavigateToLogin)
        } else {
            updateState {
                copy(baseData = baseData.copy(dialog = null))
            }
        }
    }
}
