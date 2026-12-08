package com.example.androidbasicpostsapiproject.ui.create.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseEffect

/**
 * One-off side effects emitted by [CreatePostViewModel].
 */
sealed interface CreatePostEffect : BaseEffect {
    /** Launches the Android Photo Picker (`PickVisualMedia`) so the user can choose an image. */
    data object LaunchImagePicker : CreatePostEffect

    /** Navigates back after a post has been successfully created or updated on the server. */
    data object NavigateBackWithSuccess : CreatePostEffect

    /** Navigates back when creation/editing was cancelled or closed without changes. */
    data object NavigateBack : CreatePostEffect
}
