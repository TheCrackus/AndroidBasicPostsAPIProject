package com.example.androidbasicpostsapiproject.ui.auth.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import com.example.androidbasicpostsapiproject.core.constants.ALPHA_DISABLED_CONTAINER
import com.example.androidbasicpostsapiproject.core.constants.ALPHA_DISABLED_CONTENT
import com.example.androidbasicpostsapiproject.core.constants.AUTH_CARD_MAX_WIDTH
import com.example.androidbasicpostsapiproject.core.constants.BORDER_WIDTH_THIN
import com.example.androidbasicpostsapiproject.core.constants.CORNER_RADIUS_EXTRA_SMALL
import com.example.androidbasicpostsapiproject.core.constants.CORNER_RADIUS_SMALL
import com.example.androidbasicpostsapiproject.core.constants.SINGLE_LINE_MAX
import com.example.androidbasicpostsapiproject.core.constants.SPACING_DEFAULT
import com.example.androidbasicpostsapiproject.core.constants.SPACING_LARGE
import com.example.androidbasicpostsapiproject.core.constants.SPACING_SMALL

/**
 * Centered MessageNode-styled container card for authentication forms (Login and Signup).
 *
 * Uses a thin primary-colored border, small rounded corners, and a constrained maximum width so
 * the form remains balanced across phones, foldables, and tablets.
 *
 * @param modifier [Modifier] applied to the outer [OutlinedCard].
 * @param content Form fields and submit action arranged vertically inside the card.
 */
@Composable
fun AuthFormCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    OutlinedCard(
        modifier = modifier
            .widthIn(max = AUTH_CARD_MAX_WIDTH)
            .fillMaxWidth(),
        shape = RoundedCornerShape(size = CORNER_RADIUS_SMALL),
        border = BorderStroke(
            width = BORDER_WIDTH_THIN,
            color = MaterialTheme.colorScheme.primary
        ),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = SPACING_LARGE),
            verticalArrangement = Arrangement.spacedBy(space = SPACING_DEFAULT),
            content = content
        )
    }
}

/**
 * Reusable MessageNode-styled labeled input field for authentication forms.
 *
 * Renders an upper-case label above a single-line [OutlinedTextField] with optional inline
 * validation error messaging and configurable [visualTransformation] / IME options.
 *
 * @param label Visible field label displayed above the input box.
 * @param value Current text value of the input field.
 * @param onValueChange Callback invoked whenever the input text changes.
 * @param modifier [Modifier] applied to the outer [Column].
 * @param enabled Controls whether the field accepts user input.
 * @param isError When `true`, renders the field border and [errorMessage] in error styling.
 * @param errorMessage Optional inline validation message displayed when [isError] is `true`.
 * @param visualTransformation Visual transformation applied to the text (e.g. password masking).
 * @param keyboardOptions Soft keyboard configuration (type, capitalization, IME action).
 * @param keyboardActions Callbacks triggered by IME actions.
 */
@Composable
fun AuthInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(height = SPACING_SMALL))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = true,
            maxLines = SINGLE_LINE_MAX,
            isError = isError,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            supportingText = if (isError && !errorMessage.isNullOrBlank()) {
                {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                null
            },
            shape = RoundedCornerShape(size = CORNER_RADIUS_EXTRA_SMALL),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                errorBorderColor = MaterialTheme.colorScheme.error,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

/**
 * Primary solid purple submit button for authentication forms, styled after the MessageNode
 * reference UI with crisp extra-small rounded corners and accessible disabled alpha states.
 *
 * @param text Button label text (e.g. `LOGIN` or `SIGNUP`).
 * @param onClick Callback invoked when the button is tapped while enabled.
 * @param modifier [Modifier] applied to the underlying [Button].
 * @param enabled Controls whether the button is interactive.
 */
@Composable
fun AuthSubmitButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(size = CORNER_RADIUS_EXTRA_SMALL),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(
                alpha = ALPHA_DISABLED_CONTAINER
            ),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(
                alpha = ALPHA_DISABLED_CONTENT
            )
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
