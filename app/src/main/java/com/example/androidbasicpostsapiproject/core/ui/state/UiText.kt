package com.example.androidbasicpostsapiproject.core.ui.state

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource

/**
 * Type-safe representation of user-visible UI text created outside the Compose layer (such as in
 * ViewModels or error mappers) without holding an Android `Context`.
 *
 * Prefer [StringResource] for all static or parameterized UI copy defined in `strings.xml` so
 * localization is resolved dynamically at composition time. Reserve [DynamicString] exclusively
 * for runtime text coming from external sources such as backend responses or user input.
 */
@Immutable
sealed interface UiText {

    /**
     * Wraps a runtime text value that cannot be declared in `strings.xml` at compile time (for
     * example, a server-provided error message).
     *
     * @property value Raw displayable text value.
     */
    data class DynamicString(
        val value: String
    ) : UiText

    /**
     * Wraps a localized Android string resource identifier with optional format arguments.
     *
     * @property resId String resource identifier from `R.string`.
     * @property args Optional positional format arguments substituted into the string resource.
     */
    data class StringResource(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList()
    ) : UiText

    /**
     * Resolves this [UiText] into a localized [String] within a Compose hierarchy.
     */
    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringResource -> if (args.isEmpty()) {
            stringResource(id = resId)
        } else {
            stringResource(
                id = resId,
                formatArgs = args.toTypedArray()
            )
        }
    }
}
