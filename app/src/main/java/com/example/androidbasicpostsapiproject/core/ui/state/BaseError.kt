package com.example.androidbasicpostsapiproject.core.ui.state

import com.example.androidbasicpostsapiproject.R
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
 * Uses [UiText] so local validation/UI errors resolve through `strings.xml`
 * ([UiText.StringResource]) while server-originated messages are represented explicitly as
 * [UiText.DynamicString].
 *
 * @property errorTitle Short summary shown as the dialog title (defaults to
 * `R.string.default_error_title`).
 * @property errorBody Detailed error description shown in the dialog body.
 * @property type Classification of the error for custom presentation or recovery behavior.
 */
data class BaseError(
    val errorTitle: UiText = UiText.StringResource(resId = R.string.default_error_title),
    val errorBody: UiText = UiText.DynamicString(value = BASE_EMPTY_STRING),
    val type: BaseErrorType = BaseErrorType.GENERIC
)

/**
 * Maps a data-layer [NetworkResult.Error] into a presentation-ready [BaseError] without leaking
 * raw JSON payloads into user-visible dialogs.
 *
 * Mapping rules:
 * - If [NetworkResult.Error.errorBody] is non-blank and does not look like a raw JSON payload
 *   (`{...}` or `[...]`), preserves [NetworkResult.Error.errorTitle] (falling back to
 *   `R.string.default_error_title` if blank) and [NetworkResult.Error.errorBody].
 * - Otherwise, promotes the human-readable [NetworkResult.Error.errorTitle] into
 *   [BaseError.errorBody] and derives an HTTP status title (`"Error HTTP <code>"`) when available
 *   without duplicating identical title and body strings (falling back to
 *   `R.string.default_error_title`).
 */
fun NetworkResult.Error.toBaseError(): BaseError {
    val parsedTitle = errorTitle?.trim().orEmpty()
    val rawBody = errorBody?.trim().orEmpty()
    val isRawJsonBody = rawBody.startsWith(prefix = "{") || rawBody.startsWith(prefix = "[")

    if (rawBody.isNotEmpty() && !isRawJsonBody) {
        val resolvedTitle = if (parsedTitle.isNotEmpty()) {
            UiText.DynamicString(value = parsedTitle)
        } else {
            UiText.StringResource(resId = R.string.default_error_title)
        }

        return BaseError(
            errorTitle = resolvedTitle,
            errorBody = UiText.DynamicString(value = rawBody)
        )
    }

    val httpTitle = code?.let { "$ERROR_HTTP_PREFIX $it" }.orEmpty()

    val resolvedTitle = if (
        httpTitle.isNotEmpty() && !httpTitle.equals(other = parsedTitle, ignoreCase = true)
    ) {
        UiText.DynamicString(value = httpTitle)
    } else {
        UiText.StringResource(resId = R.string.default_error_title)
    }

    return BaseError(
        errorTitle = resolvedTitle,
        errorBody = UiText.DynamicString(value = parsedTitle)
    )
}
