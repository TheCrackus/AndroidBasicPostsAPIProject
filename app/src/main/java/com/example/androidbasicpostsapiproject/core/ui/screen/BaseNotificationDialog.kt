package com.example.androidbasicpostsapiproject.core.ui.screen

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialog
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.ui.theme.AndroidBasicPostsAPIProjectTheme

/**
 * Reusable Material 3 dialog for displaying informational notices, success messages, or two-button
 * confirmation/destructive prompts on any screen.
 *
 * Resolves [UiText] payloads from [dialog] at composition time with localized fallbacks for blank
 * titles or confirm labels. When [BaseDialog.dismissButtonText] resolves to a non-blank label,
 * renders a secondary [TextButton] wired to [onDismiss]; otherwise omits the dismiss button to
 * preserve single-button notice behavior. For [BaseDialogType.DESTRUCTIVE], styles the confirm
 * button with Material 3 error container and content colors.
 *
 * @param dialog Immutable [BaseDialog] payload describing title, message, labels, and type.
 * @param onDismiss Callback invoked when the dialog is dismissed (cancel button, outside tap, or
 * back press).
 * @param onConfirm Callback invoked when the user taps the confirm button.
 */
@Composable
fun BaseNotificationDialog(
    dialog: BaseDialog,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit = onDismiss
) {
    val resolvedTitle = dialog.title.asString().ifBlank {
        stringResource(id = R.string.default_notification_title)
    }

    val resolvedMessage = dialog.message.asString()

    val resolvedConfirmLabel = dialog.confirmButtonText.asString().ifBlank {
        stringResource(id = R.string.btn_accept)
    }

    val resolvedDismissLabel = dialog.dismissButtonText?.asString()?.takeIf { it.isNotBlank() }

    val confirmButtonColors = if (dialog.type == BaseDialogType.DESTRUCTIVE) {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        )
    } else {
        ButtonDefaults.buttonColors()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = resolvedTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = resolvedMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        dismissButton = resolvedDismissLabel?.let { dismissLabel ->
            {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = dismissLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = confirmButtonColors
            ) {
                Text(
                    text = resolvedConfirmLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun BaseNotificationDialogPreview() {
    AndroidBasicPostsAPIProjectTheme {
        BaseNotificationDialog(
            dialog = BaseDialog(
                title = UiText.StringResource(resId = R.string.create_post_success_title),
                message = UiText.StringResource(resId = R.string.create_post_success_message),
                confirmButtonText = UiText.StringResource(resId = R.string.btn_accept),
                type = BaseDialogType.SUCCESS
            ),
            onDismiss = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun BaseNotificationDialogDestructivePreview() {
    AndroidBasicPostsAPIProjectTheme {
        BaseNotificationDialog(
            dialog = BaseDialog(
                title = UiText.StringResource(resId = R.string.delete_post_dialog_title),
                message = UiText.StringResource(resId = R.string.delete_post_dialog_message),
                confirmButtonText = UiText.StringResource(resId = R.string.btn_delete_post_confirm),
                dismissButtonText = UiText.StringResource(resId = R.string.btn_delete_post_cancel),
                type = BaseDialogType.DESTRUCTIVE
            ),
            onDismiss = {},
            onConfirm = {}
        )
    }
}
