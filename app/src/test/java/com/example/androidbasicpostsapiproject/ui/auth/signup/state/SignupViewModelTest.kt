package com.example.androidbasicpostsapiproject.ui.auth.signup.state

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.TIME_ERROR_MESSAGE
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.domain.model.GetUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.model.UpdateUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import com.example.androidbasicpostsapiproject.domain.usecase.SignupUseCase
import com.example.androidbasicpostsapiproject.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SignupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initial state shows no inline errors and disables submit button`() {
        val viewModel = createViewModel()
        val state = viewModel.uiState.value

        assertFalse(state.emailTouched)
        assertFalse(state.nameTouched)
        assertFalse(state.passwordTouched)
        assertFalse(state.showEmailError)
        assertFalse(state.showNameError)
        assertFalse(state.showPasswordError)
        assertFalse(state.isSubmitEnabled)
    }

    @Test
    fun `reactive validations surface inline errors only after interaction and enable submit when valid`() {
        val viewModel = createViewModel()

        viewModel.onAction(event = SignupEvent.OnEmailChange(email = "invalid-email"))
        assertTrue(viewModel.uiState.value.showEmailError)
        assertFalse(viewModel.uiState.value.showNameError)
        assertFalse(viewModel.uiState.value.showPasswordError)
        assertFalse(viewModel.uiState.value.isSubmitEnabled)

        viewModel.onAction(event = SignupEvent.OnNameChange(name = "   "))
        assertTrue(viewModel.uiState.value.showNameError)

        viewModel.onAction(event = SignupEvent.OnPasswordChange(password = "1234"))
        assertTrue(viewModel.uiState.value.showPasswordError)
        assertFalse(viewModel.uiState.value.isSubmitEnabled)

        viewModel.onAction(event = SignupEvent.OnEmailChange(email = "test@test.com"))
        viewModel.onAction(event = SignupEvent.OnNameChange(name = "Maximilian"))
        viewModel.onAction(event = SignupEvent.OnPasswordChange(password = "secret"))

        val validState = viewModel.uiState.value
        assertFalse(validState.showEmailError)
        assertFalse(validState.showNameError)
        assertFalse(validState.showPasswordError)
        assertTrue(validState.isSubmitEnabled)
    }

    @Test
    fun `submitSignup ignores submission when form data is invalid`() = runTest {
        var invocationCount = 0
        val viewModel = createViewModel(
            onSignup = { _, _, _ ->
                invocationCount++
                flow { emit(value = NetworkResult.Loading) }
            }
        )

        viewModel.onAction(event = SignupEvent.OnEmailChange(email = "not-an-email"))
        viewModel.onAction(event = SignupEvent.OnNameChange(name = "Max"))
        viewModel.onAction(event = SignupEvent.OnPasswordChange(password = "123"))
        viewModel.onAction(event = SignupEvent.SubmitSignup)
        advanceUntilIdle()

        assertEquals(0, invocationCount)
        assertFalse(viewModel.uiState.value.baseData.isLoading)
    }

    @Test
    fun `submitSignup enforces drop-while-active policy against rapid double clicks`() = runTest {
        var invocationCount = 0
        val gate = CompletableDeferred<Unit>()
        val viewModel = createViewModel(
            onSignup = { _, _, _ ->
                invocationCount++
                flow {
                    emit(value = NetworkResult.Loading)
                    gate.await()
                    emit(
                        value = NetworkResult.Success(
                            data = SignupResult(
                                message = "User was created!",
                                userId = "user-1"
                            )
                        )
                    )
                }
            }
        )

        fillValidForm(viewModel = viewModel)

        viewModel.onAction(event = SignupEvent.SubmitSignup)
        viewModel.onAction(event = SignupEvent.SubmitSignup)

        assertEquals(1, invocationCount)
        assertTrue(viewModel.uiState.value.baseData.isLoading)
        assertFalse(viewModel.uiState.value.isSubmitEnabled)

        gate.complete(value = Unit)
        advanceUntilIdle()

        assertEquals(1, invocationCount)
        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertTrue(viewModel.uiState.value.isSignupCompleted)
    }

    @Test
    fun `successful signup shows success dialog and ConfirmSuccessDialog clears state and navigates to Login`() =
        runTest {
            val viewModel = createViewModel(
                onSignup = { _, _, _ ->
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Success(
                                data = SignupResult(
                                    message = "User was created!",
                                    userId = "675c1234"
                                )
                            )
                        )
                    }
                }
            )

            fillValidForm(viewModel = viewModel)
            viewModel.onAction(event = SignupEvent.SubmitSignup)
            advanceUntilIdle()

            val successState = viewModel.uiState.value
            assertFalse(successState.baseData.isLoading)
            assertTrue(successState.isSignupCompleted)
            assertNull(successState.baseData.error)
            val dialog = successState.baseData.dialog
            assertNotNull(dialog)
            assertEquals(BaseDialogType.SUCCESS, dialog?.type)
            assertEquals(
                UiText.StringResource(resId = R.string.auth_signup_success_title),
                dialog?.title
            )
            assertEquals(
                UiText.StringResource(resId = R.string.auth_signup_success_message),
                dialog?.message
            )

            viewModel.onAction(event = SignupEvent.ConfirmSuccessDialog)
            val effect = viewModel.uiEffects.first()

            assertEquals(SignupEffect.NavigateToLogin, effect)
            val clearedState = viewModel.uiState.value
            assertNull(clearedState.baseData.dialog)
            assertFalse(clearedState.isSignupCompleted)
            assertEquals(BASE_EMPTY_STRING, clearedState.email)
            assertEquals(BASE_EMPTY_STRING, clearedState.name)
            assertEquals(BASE_EMPTY_STRING, clearedState.password)
        }

    @Test
    fun `DismissSuccessDialog after signup completion also navigates to Login once`() = runTest {
        val viewModel = createViewModel(
            onSignup = { _, _, _ ->
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = SignupResult(
                                message = "User was created!",
                                userId = "675c1234"
                            )
                        )
                    )
                }
            }
        )

        val collectedEffects = mutableListOf<SignupEffect>()
        val collectorJob = launch {
            viewModel.uiEffects.collect { collectedEffects.add(it) }
        }

        fillValidForm(viewModel = viewModel)
        viewModel.onAction(event = SignupEvent.SubmitSignup)
        advanceUntilIdle()

        viewModel.onAction(event = SignupEvent.DismissSuccessDialog)
        viewModel.onAction(event = SignupEvent.DismissSuccessDialog)
        advanceUntilIdle()

        assertEquals(listOf(SignupEffect.NavigateToLogin), collectedEffects)
        assertNull(viewModel.uiState.value.baseData.dialog)
        assertFalse(viewModel.uiState.value.isSignupCompleted)

        collectorJob.cancel()
    }

    @Test
    fun `422 error displays validation details and DismissError preserves captured inputs`() =
        runTest {
            val viewModel = createViewModel(
                onSignup = { _, _, _ ->
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Error(
                                code = 422,
                                errorTitle = "$ERROR_HTTP_PREFIX 422",
                                errorBody = "Validation failed!\n• Email address already exists!"
                            )
                        )
                    }
                }
            )

            fillValidForm(viewModel = viewModel)
            viewModel.onAction(event = SignupEvent.SubmitSignup)
            advanceUntilIdle()

            val errorState = viewModel.uiState.value
            assertFalse(errorState.baseData.isLoading)
            assertFalse(errorState.isSignupCompleted)
            assertNull(errorState.baseData.dialog)
            assertEquals(
                UiText.DynamicString(value = "$ERROR_HTTP_PREFIX 422"),
                errorState.baseData.error?.errorTitle
            )
            assertEquals(
                UiText.DynamicString(
                    value = "Validation failed!\n• Email address already exists!"
                ),
                errorState.baseData.error?.errorBody
            )

            viewModel.onAction(event = SignupEvent.DismissError)

            val afterDismiss = viewModel.uiState.value
            assertNull(afterDismiss.baseData.error)
            assertEquals("test@test.com", afterDismiss.email)
            assertEquals("Maximilian", afterDismiss.name)
            assertEquals("secret", afterDismiss.password)
        }

    @Test
    fun `500 server error and IO timeout map cleanly via toBaseError and preserve form inputs`() =
        runTest {
            val serverViewModel = createViewModel(
                onSignup = { _, _, _ ->
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Error(
                                code = 500,
                                errorTitle = "$ERROR_HTTP_PREFIX 500",
                                errorBody = "Internal server error"
                            )
                        )
                    }
                }
            )
            fillValidForm(viewModel = serverViewModel)
            serverViewModel.onAction(event = SignupEvent.SubmitSignup)
            advanceUntilIdle()

            assertEquals(
                UiText.DynamicString(value = "$ERROR_HTTP_PREFIX 500"),
                serverViewModel.uiState.value.baseData.error?.errorTitle
            )
            assertEquals(
                UiText.DynamicString(value = "Internal server error"),
                serverViewModel.uiState.value.baseData.error?.errorBody
            )

            val timeoutViewModel = createViewModel(
                onSignup = { _, _, _ ->
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Error(
                                code = null,
                                errorTitle = TIME_ERROR_MESSAGE,
                                errorBody = null
                            )
                        )
                    }
                }
            )
            fillValidForm(viewModel = timeoutViewModel)
            timeoutViewModel.onAction(event = SignupEvent.SubmitSignup)
            advanceUntilIdle()

            assertEquals(
                UiText.StringResource(resId = R.string.default_error_title),
                timeoutViewModel.uiState.value.baseData.error?.errorTitle
            )
            assertEquals(
                UiText.DynamicString(value = TIME_ERROR_MESSAGE),
                timeoutViewModel.uiState.value.baseData.error?.errorBody
            )
            assertEquals("test@test.com", timeoutViewModel.uiState.value.email)
            assertEquals("Maximilian", timeoutViewModel.uiState.value.name)
            assertEquals("secret", timeoutViewModel.uiState.value.password)
        }

    private fun fillValidForm(viewModel: SignupViewModel) {
        viewModel.onAction(event = SignupEvent.OnEmailChange(email = "test@test.com"))
        viewModel.onAction(event = SignupEvent.OnNameChange(name = "Maximilian"))
        viewModel.onAction(event = SignupEvent.OnPasswordChange(password = "secret"))
    }

    private fun createViewModel(
        onSignup: (String, String, String) -> Flow<NetworkResult<SignupResult>> = { _, _, _ ->
            flow { emit(value = NetworkResult.Loading) }
        }
    ): SignupViewModel {
        val repository = object : AuthRepository {
            override fun login(
                email: String,
                password: String
            ): Flow<NetworkResult<UserSession>> = flow { emit(value = NetworkResult.Loading) }

            override fun signup(
                email: String,
                password: String,
                name: String
            ): Flow<NetworkResult<SignupResult>> = onSignup(email, password, name)

            override fun getUserStatus(): Flow<NetworkResult<GetUserStatusResult>> =
                flow { emit(value = NetworkResult.Loading) }

            override fun updateUserStatus(status: String): Flow<NetworkResult<UpdateUserStatusResult>> =
                flow { emit(value = NetworkResult.Loading) }
        }
        return SignupViewModel(
            signupUseCase = SignupUseCase(repository = repository)
        )
    }
}
