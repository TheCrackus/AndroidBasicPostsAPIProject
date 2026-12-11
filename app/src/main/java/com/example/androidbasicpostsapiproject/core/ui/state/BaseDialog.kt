package com.example.androidbasicpostsapiproject.core.ui.state

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.ui.screen.BaseNotificationDialog

/**
 * Categorizes presentation-level dialogs rendered by [BaseNotificationDialog].
 *
 * - [INFO]: Single-action informational notice.
 * - [SUCCESS]: Single-action confirmation of a completed operation.
 * - [CONFIRMATION]: Two-action confirmation prompt using the standard primary confirm styling.
 * - [DESTRUCTIVE]: Two-action confirmation prompt highlighting an irreversible action with Material
 *   3 error button colors.
 */
enum class BaseDialogType {
    INFO,
    SUCCESS,
    CONFIRMATION,
    DESTRUCTIVE
}

/**
 * UI-ready representation of a generic notification or confirmation dialog that can be displayed
 * on any screen.
 *
 * Uses [UiText] for all user-visible labels so static copy is strongly typed as
 * [UiText.StringResource] while still allowing runtime [UiText.DynamicString] content when needed.
 * When [dismissButtonText] is `null`, the dialog renders only the confirm button to preserve
 * single-button notice behavior.
 *
 * @property title Localized or dynamic dialog title (defaults to `R.string.default_notification_title`).
 * @property message Localized or dynamic dialog message body.
 * @property confirmButtonText Localized or dynamic confirm button label (defaults to `R.string.btn_accept`).
 * @property dismissButtonText Optional localized or dynamic cancel/dismiss button label.
 * @property type Semantic category of the dialog controlling button presentation.
 */
data class BaseDialog(
    val title: UiText = UiText.StringResource(resId = R.string.default_notification_title),
    val message: UiText = UiText.DynamicString(value = BASE_EMPTY_STRING),
    val confirmButtonText: UiText = UiText.StringResource(resId = R.string.btn_accept),
    val dismissButtonText: UiText? = null,
    val type: BaseDialogType = BaseDialogType.INFO
)
