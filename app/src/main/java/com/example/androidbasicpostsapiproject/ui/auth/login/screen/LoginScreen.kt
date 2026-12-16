package com.example.androidbasicpostsapiproject.ui.auth.login.screen

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.AUTH_TOP_SPACER_HEIGHT
import com.example.androidbasicpostsapiproject.core.constants.SPACING_EXTRA_LARGE
import com.example.androidbasicpostsapiproject.core.constants.SPACING_LARGE
import com.example.androidbasicpostsapiproject.core.ui.screen.BaseScreenOverlay
import com.example.androidbasicpostsapiproject.core.ui.screen.ObserveAsEvents
import com.example.androidbasicpostsapiproject.ui.auth.components.AuthFormCard
import com.example.androidbasicpostsapiproject.ui.auth.components.AuthInputField
import com.example.androidbasicpostsapiproject.ui.auth.components.AuthSubmitButton
import com.example.androidbasicpostsapiproject.ui.auth.login.state.LoginEffect
import com.example.androidbasicpostsapiproject.ui.auth.login.state.LoginEvent
import com.example.androidbasicpostsapiproject.ui.auth.login.state.LoginState
import com.example.androidbasicpostsapiproject.ui.auth.login.state.LoginViewModel
import com.example.androidbasicpostsapiproject.ui.theme.AndroidBasicPostsAPIProjectTheme
import org.koin.androidx.compose.koinViewModel

/**
 * Stateful entry point for the Login navigation destination.
 *
 * Obtains [LoginViewModel] via Koin, collects [LoginViewModel.uiState] with lifecycle awareness,
 * observes one-off [LoginEffect] navigation events through [ObserveAsEvents], and delegates
 * rendering to the stateless [LoginScreen].
 *
 * @param viewModel Feature ViewModel managing Login screen state and submission.
 * @param onLoginSuccess Callback invoked once authentication succeeds and the session is persisted.
 */
@Composable
fun LoginRoot(
    viewModel: LoginViewModel = koinViewModel(),
    onLoginSuccess: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ObserveAsEvents(
        flow = viewModel.uiEffects
    ) { effect ->
        when (effect) {
            LoginEffect.NavigateToFeed -> onLoginSuccess()
        }
    }

    LoginScreen(
        uiState = uiState,
        onAction = viewModel::onAction
    )
}

/**
 * Stateless presentation composable for the MessageNode Login screen.
 *
 * Renders a vertically scrollable centered card containing `YOUR E-MAIL`, masked `PASSWORD` (with
 * per-field inline validation once interacted with), and a left-aligned solid purple `LOGIN`
 * button, wrapped in [BaseScreenOverlay] with IME inset handling for compact screens.
 *
 * @param uiState Current immutable [LoginState] snapshot.
 * @param onAction Callback dispatching user [LoginEvent] actions to the ViewModel.
 * @param modifier [Modifier] applied to the root scrollable container.
 */
@Composable
fun LoginScreen(
    uiState: LoginState,
    onAction: (LoginEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    BaseScreenOverlay(
        baseData = uiState.baseData,
        onErrorDismiss = {
            onAction(LoginEvent.DismissError)
        }
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(color = MaterialTheme.colorScheme.background)
                .imePadding()
                .verticalScroll(state = rememberScrollState())
                .padding(
                    horizontal = SPACING_LARGE,
                    vertical = SPACING_EXTRA_LARGE
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(height = AUTH_TOP_SPACER_HEIGHT))

            AuthFormCard {
                AuthInputField(
                    label = stringResource(id = R.string.auth_label_email),
                    value = uiState.email,
                    onValueChange = { updatedEmail ->
                        onAction(
                            LoginEvent.OnEmailChange(email = updatedEmail)
                        )
                    },
                    enabled = !uiState.baseData.isLoading,
                    isError = uiState.showEmailError,
                    errorMessage = stringResource(id = R.string.auth_error_invalid_email),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    )
                )

                AuthInputField(
                    label = stringResource(id = R.string.auth_label_password),
                    value = uiState.password,
                    onValueChange = { updatedPassword ->
                        onAction(
                            LoginEvent.OnPasswordChange(password = updatedPassword)
                        )
                    },
                    enabled = !uiState.baseData.isLoading,
                    isError = uiState.showPasswordError,
                    errorMessage = stringResource(id = R.string.auth_error_empty_password),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onAction(LoginEvent.LoginClick)
                        }
                    )
                )

                AuthSubmitButton(
                    text = stringResource(id = R.string.auth_btn_login),
                    onClick = {
                        onAction(LoginEvent.LoginClick)
                    },
                    enabled = uiState.isSubmitEnabled
                )
            }
        }
    }
}

@Preview(
    name = "Login Light",
    showBackground = true
)
@Composable
private fun LoginScreenLightPreview() {
    AndroidBasicPostsAPIProjectTheme(darkTheme = false) {
        LoginScreen(
            uiState = LoginState(
                email = "test@test.com",
                password = "secret"
            ),
            onAction = {}
        )
    }
}

@Preview(
    name = "Login Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun LoginScreenDarkPreview() {
    AndroidBasicPostsAPIProjectTheme(darkTheme = true) {
        LoginScreen(
            uiState = LoginState(
                email = "invalid-email",
                password = "",
                emailTouched = true,
                passwordTouched = true
            ),
            onAction = {}
        )
    }
}
