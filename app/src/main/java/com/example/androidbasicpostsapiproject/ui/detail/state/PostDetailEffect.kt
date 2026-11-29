package com.example.androidbasicpostsapiproject.ui.detail.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEffect

/**
 * One-off navigation and UI side effects emitted by [PostDetailViewModel].
 */
sealed interface PostDetailEffect : BaseEffect {
    /** Navigates back to the previous destination in the back stack. */
    data object NavigateBack : PostDetailEffect
}
