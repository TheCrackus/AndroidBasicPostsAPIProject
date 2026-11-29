package com.example.androidbasicpostsapiproject.ui.detail.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEvent

/**
 * User actions and lifecycle events handled by [PostDetailViewModel].
 */
sealed interface PostDetailEvent : BaseEvent {
    /** Triggers the initial or manual load of the post detail. */
    data object LoadPost : PostDetailEvent

    /** Triggered when the user taps the inline retry button after a failed load. */
    data object RetryClick : PostDetailEvent

    /** Triggered when the user dismisses the error dialog overlay. */
    data object DismissError : PostDetailEvent

    /** Triggered when the user taps the inline back-to-feed recovery button. */
    data object NavigateBackClick : PostDetailEvent
}
