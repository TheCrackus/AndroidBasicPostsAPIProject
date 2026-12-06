package com.example.androidbasicpostsapiproject.core.ui.state

import androidx.annotation.StringRes
import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.screen.BaseScreenOverlay

/**
 * Categorizes presentation-level errors rendered by [BaseScreenOverlay].
 */
enum class BaseErrorType {
    GENERIC
}

/**
 * UI-ready representation of an error displayed inside an error dialog.
 *
 * Supports both localized string resource IDs (`*Res`) and runtime text values. When a resource ID
 * is provided, it takes precedence over the corresponding raw string.
 *
 * @property errorTitle Short summary shown as the dialog title (falls back to a localized default
 * resource if blank).
 * @property errorBody Detailed error description shown in the dialog body.
 * @property errorTitleRes Optional localized string resource ID for the dialog title.
 * @property errorBodyRes Optional localized string resource ID for the dialog body.
 * @property type Classification of the error for custom presentation or recovery behavior.
 */
data class BaseError(
    val errorTitle: String = BASE_EMPTY_STRING,
    val errorBody: String = BASE_EMPTY_STRING,
    @param:StringRes val errorTitleRes: Int? = null,
    @param:StringRes val errorBodyRes: Int? = null,
    val type: BaseErrorType = BaseErrorType.GENERIC
)

/**
 * Maps a data-layer [NetworkResult.Error] into a presentation-ready [BaseError] without leaking
 * raw JSON payloads into user-visible dialogs.
 *
 * Mapping rules:
 * - If [NetworkResult.Error.errorBody] is non-blank and does not look like a raw JSON payload
 *   (`{...}` or `[...]`), preserves [NetworkResult.Error.errorTitle] and [NetworkResult.Error.errorBody].
 * - Otherwise, promotes the human-readable [NetworkResult.Error.errorTitle] into
 *   [BaseError.errorBody] and derives an HTTP status title (`"Error HTTP <code>"`) when available
 *   without duplicating identical title and body strings.
 */
fun NetworkResult.Error.toBaseError(): BaseError {
    val parsedTitle = errorTitle?.trim().orEmpty()
    val rawBody = errorBody?.trim().orEmpty()
    val isRawJsonBody = rawBody.startsWith(prefix = "{") || rawBody.startsWith(prefix = "[")

    if (rawBody.isNotEmpty() && !isRawJsonBody) {
        return BaseError(
            errorTitle = parsedTitle,
            errorBody = rawBody
        )
    }

    val httpTitle = code?.let { "$ERROR_HTTP_PREFIX $it" }.orEmpty()
    val resolvedTitle = if (httpTitle.isNotEmpty() && !httpTitle.equals(other = parsedTitle, ignoreCase = true)) {
        httpTitle
    } else {
        BASE_EMPTY_STRING
    }

    return BaseError(
        errorTitle = resolvedTitle,
        errorBody = parsedTitle
    )
}
