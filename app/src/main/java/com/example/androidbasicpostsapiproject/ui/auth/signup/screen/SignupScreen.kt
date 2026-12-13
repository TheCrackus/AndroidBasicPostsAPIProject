package com.example.androidbasicpostsapiproject.ui.auth.signup.screen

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
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialog
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.ui.auth.components.AuthFormCard
import com.example.androidbasicpostsapiproject.ui.auth.components.AuthInputField
import com.example.androidbasicpostsapiproject.ui.auth.components.AuthSubmitButton
import com.example.androidbasicpostsapiproject.ui.auth.signup.state.SignupEffect
import com.example.androidbasicpostsapiproject.ui.auth.signup.state.SignupEvent
import com.example.androidbasicpostsapiproject.ui.auth.signup.state.SignupState
import com.example.androidbasicpostsapiproject.ui.auth.signup.state.SignupViewModel
import com.example.androidbasicpostsapiproject.ui.theme.AndroidBasicPostsAPIProjectTheme
import org.koin.androidx.compose.koinViewModel

/**
 * Stateful entry point for the Signup navigation destination.
 *
 * Obtains [SignupViewModel] via Koin, collects [SignupViewModel.uiState] with lifecycle awareness,
 * observes one-off [SignupEffect] navigation events through [ObserveAsEvents], and delegates
 * rendering to the stateless [SignupScreen].
 *
 * @param viewModel Feature ViewModel managing Signup form state and submission.
 * @param onNavigateToLogin Callback invoked once signup succeeds and the user closes the success
 * confirmation dialog.
 */
@Composable
fun SignupRoot(
    viewModel: SignupViewModel = koinViewModel(),
    onNavigateToLogin: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ObserveAsEvents(
        flow = viewModel.uiEffects
    ) { effect ->
        when (effect) {
            SignupEffect.NavigateToLogin -> onNavigateToLogin()
        }
    }

    SignupScreen(
        uiState = uiState,
        onAction = viewModel::onAction
    )
}

/**
 * Stateless presentation composable for the MessageNode Signup screen.
 *
 * Renders a vertically scrollable centered card containing `YOUR E-MAIL`, `YOUR NAME`, masked
 * `PASSWORD` (with per-field inline validation once interacted with), and a left-aligned solid
 * purple `SIGNUP` button, wrapped in [BaseScreenOverlay] for loading, error, and success dialogs.
 *
 * @param uiState Current immutable [SignupState] snapshot.
 * @param onAction Callback dispatching user [SignupEvent] actions to the ViewModel.
 * @param modifier [Modifier] applied to the root scrollable container.
 */
@Composable
fun SignupScreen(
    uiState: SignupState,
    onAction: (SignupEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    BaseScreenOverlay(
        baseData = uiState.baseData,
        onErrorDismiss = {
            onAction(SignupEvent.DismissError)
        },
        onDialogDismiss = {
            onAction(SignupEvent.DismissSuccessDialog)
        },
        onDialogConfirm = {
            onAction(SignupEvent.ConfirmSuccessDialog)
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
                            SignupEvent.OnEmailChange(email = updatedEmail)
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
                    label = stringResource(id = R.string.auth_label_name),
                    value = uiState.name,
                    onValueChange = { updatedName ->
                        onAction(
                            SignupEvent.OnNameChange(name = updatedName)
                        )
                    },
                    enabled = !uiState.baseData.isLoading,
                    isError = uiState.showNameError,
                    errorMessage = stringResource(id = R.string.auth_error_empty_name),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    )
                )

                AuthInputField(
                    label = stringResource(id = R.string.auth_label_password),
                    value = uiState.password,
                    onValueChange = { updatedPassword ->
                        onAction(
                            SignupEvent.OnPasswordChange(password = updatedPassword)
                        )
                    },
                    enabled = !uiState.baseData.isLoading,
                    isError = uiState.showPasswordError,
                    errorMessage = stringResource(id = R.string.auth_error_short_password),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (uiState.isSubmitEnabled) {
                                onAction(SignupEvent.SubmitSignup)
                            }
                        }
                    )
                )

                AuthSubmitButton(
                    text = stringResource(id = R.string.auth_btn_signup),
                    onClick = {
                        onAction(SignupEvent.SubmitSignup)
                    },
                    enabled = uiState.isSubmitEnabled
                )
            }
        }
    }
}

@Preview(
    name = "Signup Light",
    showBackground = true
)
@Composable
private fun SignupScreenLightPreview() {
    AndroidBasicPostsAPIProjectTheme(darkTheme = false) {
        SignupScreen(
            uiState = SignupState(
                email = "test@test.com",
                name = "Maximilian",
                password = "secret"
            ),
            onAction = {}
        )
    }
}

@Preview(
    name = "Signup Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun SignupScreenDarkPreview() {
    AndroidBasicPostsAPIProjectTheme(darkTheme = true) {
        SignupScreen(
            uiState = SignupState(
                email = "invalid-email",
                name = "",
                password = "123",
                emailTouched = true,
                nameTouched = true,
                passwordTouched = true
            ),
            onAction = {}
        )
    }
}

@Preview(
    name = "Signup Success Dialog",
    showBackground = true
)
@Composable
private fun SignupScreenSuccessDialogPreview() {
    AndroidBasicPostsAPIProjectTheme(darkTheme = false) {
        SignupScreen(
            uiState = SignupState(
                email = "test@test.com",
                name = "Maximilian",
                password = "secret",
                isSignupCompleted = true,
                baseData = BaseData(
                    dialog = BaseDialog(
                        title = UiText.StringResource(resId = R.string.auth_signup_success_title),
                        message = UiText.StringResource(resId = R.string.auth_signup_success_message),
                        confirmButtonText = UiText.StringResource(resId = R.string.btn_accept),
                        type = BaseDialogType.SUCCESS
                    )
                )
            ),
            onAction = {}
        )
    }
}
