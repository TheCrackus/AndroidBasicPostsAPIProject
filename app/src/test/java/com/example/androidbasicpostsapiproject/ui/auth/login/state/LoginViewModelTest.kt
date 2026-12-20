package com.example.androidbasicpostsapiproject.ui.auth.login.state

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_UNAUTHORIZED
import com.example.androidbasicpostsapiproject.core.constants.TIME_ERROR_MESSAGE
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.domain.model.GetUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.model.UpdateUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import com.example.androidbasicpostsapiproject.domain.usecase.LoginUseCase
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
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initial state shows no inline errors and disables submit`() {
        val viewModel = createViewModel()
        val state = viewModel.uiState.value

        assertFalse(state.emailTouched)
        assertFalse(state.passwordTouched)
        assertFalse(state.showEmailError)
        assertFalse(state.showPasswordError)
        assertFalse(state.isSubmitEnabled)
    }

    @Test
    fun `LoginClick with invalid input marks fields touched and does not invoke use case`() =
        runTest {
            var loginCalls = 0
            val viewModel = createViewModel(
                onLogin = { _, _ ->
                    loginCalls++
                    flow { emit(value = NetworkResult.Loading) }
                }
            )

            viewModel.onAction(event = LoginEvent.OnEmailChange(email = "invalid"))
            viewModel.onAction(event = LoginEvent.LoginClick)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(0, loginCalls)
            assertTrue(state.emailTouched)
            assertTrue(state.passwordTouched)
            assertTrue(state.showEmailError)
            assertTrue(state.showPasswordError)
            assertFalse(state.isSubmitEnabled)
        }

    @Test
    fun `LoginClick enforces drop-while-active policy against rapid double clicks`() = runTest {
        var loginCalls = 0
        val gate = CompletableDeferred<Unit>()
        val viewModel = createViewModel(
            onLogin = { _, _ ->
                loginCalls++
                flow {
                    emit(value = NetworkResult.Loading)
                    gate.await()
                    emit(
                        value = NetworkResult.Success(
                            data = UserSession(
                                token = "jwt-1",
                                userId = "user-1",
                                expiresAtMillis = 9_999_999L
                            )
                        )
                    )
                }
            }
        )

        fillValidCredentials(viewModel = viewModel)

        viewModel.onAction(event = LoginEvent.LoginClick)
        viewModel.onAction(event = LoginEvent.LoginClick)

        assertEquals(1, loginCalls)
        assertTrue(viewModel.uiState.value.baseData.isLoading)
        assertFalse(viewModel.uiState.value.isSubmitEnabled)

        gate.complete(value = Unit)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.baseData.isLoading)
    }

    @Test
    fun `LoginClick emits NavigateToFeed effect and trims credentials on success`() = runTest {
        var capturedEmail: String? = null
        var capturedPassword: String? = null
        val viewModel = createViewModel(
            onLogin = { email, password ->
                capturedEmail = email
                capturedPassword = password
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = UserSession(
                                token = "jwt-ok",
                                userId = "user-99",
                                expiresAtMillis = 9_999_999L
                            )
                        )
                    )
                }
            }
        )

        val collectedEffects = mutableListOf<LoginEffect>()
        val effectJob = launch {
            collectedEffects.add(viewModel.uiEffects.first())
        }

        viewModel.onAction(event = LoginEvent.OnEmailChange(email = "  test@test.com  "))
        viewModel.onAction(event = LoginEvent.OnPasswordChange(password = "  secret  "))
        viewModel.onAction(event = LoginEvent.LoginClick)
        advanceUntilIdle()

        assertEquals("test@test.com", capturedEmail)
        assertEquals("secret", capturedPassword)
        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertNull(viewModel.uiState.value.baseData.error)
        assertEquals(listOf(LoginEffect.NavigateToFeed), collectedEffects)

        effectJob.cancel()
    }

    @Test
    fun `LoginClick maps 401 credential failure and network timeout via toBaseError and clears on DismissError`() =
        runTest {
            val unauthorizedViewModel = createViewModel(
                onLogin = { _, _ ->
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Error(
                                code = HTTP_STATUS_UNAUTHORIZED,
                                errorTitle = "$ERROR_HTTP_PREFIX $HTTP_STATUS_UNAUTHORIZED",
                                errorBody = "Password does not match!"
                            )
                        )
                    }
                }
            )

            fillValidCredentials(viewModel = unauthorizedViewModel)
            unauthorizedViewModel.onAction(event = LoginEvent.LoginClick)
            advanceUntilIdle()

            val authError = unauthorizedViewModel.uiState.value.baseData.error
            assertNotNull(authError)
            assertEquals(
                UiText.DynamicString(value = "$ERROR_HTTP_PREFIX $HTTP_STATUS_UNAUTHORIZED"),
                authError?.errorTitle
            )
            assertEquals(
                UiText.DynamicString(value = "Password does not match!"),
                authError?.errorBody
            )

            unauthorizedViewModel.onAction(event = LoginEvent.DismissError)
            assertNull(unauthorizedViewModel.uiState.value.baseData.error)

            val timeoutViewModel = createViewModel(
                onLogin = { _, _ ->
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

            fillValidCredentials(viewModel = timeoutViewModel)
            timeoutViewModel.onAction(event = LoginEvent.LoginClick)
            advanceUntilIdle()

            assertEquals(
                UiText.StringResource(resId = R.string.default_error_title),
                timeoutViewModel.uiState.value.baseData.error?.errorTitle
            )
            assertEquals(
                UiText.DynamicString(value = TIME_ERROR_MESSAGE),
                timeoutViewModel.uiState.value.baseData.error?.errorBody
            )
        }

    private fun fillValidCredentials(viewModel: LoginViewModel) {
        viewModel.onAction(event = LoginEvent.OnEmailChange(email = "test@test.com"))
        viewModel.onAction(event = LoginEvent.OnPasswordChange(password = "secret"))
    }

    private fun createViewModel(
        onLogin: (String, String) -> Flow<NetworkResult<UserSession>> = { _, _ ->
            flow { emit(value = NetworkResult.Loading) }
        }
    ): LoginViewModel {
        val repository = object : AuthRepository {
            override fun login(
                email: String,
                password: String
            ): Flow<NetworkResult<UserSession>> = onLogin(email, password)

            override fun signup(
                email: String,
                password: String,
                name: String
            ): Flow<NetworkResult<SignupResult>> = flow { emit(value = NetworkResult.Loading) }

            override fun getUserStatus(): Flow<NetworkResult<GetUserStatusResult>> =
                flow { emit(value = NetworkResult.Loading) }

            override fun updateUserStatus(status: String): Flow<NetworkResult<UpdateUserStatusResult>> =
                flow { emit(value = NetworkResult.Loading) }
        }
        return LoginViewModel(
            loginUseCase = LoginUseCase(authRepository = repository)
        )
    }
}
