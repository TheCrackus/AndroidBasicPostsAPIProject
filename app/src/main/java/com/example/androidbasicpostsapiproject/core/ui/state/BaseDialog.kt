package com.example.androidbasicpostsapiproject.core.ui.state

import androidx.annotation.StringRes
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
 * Supports both localized string resource IDs (`*Res`) and runtime text values. When a resource ID
 * is provided, it takes precedence over the corresponding raw string; if neither is provided for
 * title or confirm label, the dialog composable falls back to default localized strings. When both
 * [dismissButtonTextRes] and [dismissButtonText] are absent/empty, the dialog renders only the
 * confirm button to remain backwards-compatible with single-button notices.
 *
 * @property title Raw dialog title used when [titleRes] is `null`.
 * @property message Raw dialog body used when [messageRes] is `null`.
 * @property confirmButtonText Raw confirm button label used when [confirmButtonTextRes] is `null`.
 * @property dismissButtonText Raw optional cancel/dismiss button label used when
 * [dismissButtonTextRes] is `null`.
 * @property titleRes Optional string resource ID for the dialog title.
 * @property messageRes Optional string resource ID for the dialog message body.
 * @property confirmButtonTextRes Optional string resource ID for the confirm button label.
 * @property dismissButtonTextRes Optional string resource ID for the cancel/dismiss button label.
 * @property type Semantic category of the dialog controlling button presentation.
 */
data class BaseDialog(
    val title: String = BASE_EMPTY_STRING,
    val message: String = BASE_EMPTY_STRING,
    val confirmButtonText: String = BASE_EMPTY_STRING,
    val dismissButtonText: String = BASE_EMPTY_STRING,
    @param:StringRes val titleRes: Int? = null,
    @param:StringRes val messageRes: Int? = null,
    @param:StringRes val confirmButtonTextRes: Int? = null,
    @param:StringRes val dismissButtonTextRes: Int? = null,
    val type: BaseDialogType = BaseDialogType.INFO
)
