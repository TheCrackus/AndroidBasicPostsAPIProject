package com.example.androidbasicpostsapiproject.ui.create.state

import androidx.annotation.StringRes
import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.constants.POST_MIN_TEXT_LENGTH
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseState

/**
 * Immutable UI state representing the Create Post modal screen following UDF/MVI.
 *
 * @property baseData Core UI overlay flags including loading, error, and notification dialogs.
 * @property title Text entered in the post title field.
 * @property content Text entered in the post content body field.
 * @property selectedImageUri String URI of the currently validated image, or `null` when none is
 * selected.
 * @property selectedImageName Sanitized display file name of the selected image, or `null`.
 * @property selectedImageMimeType Validated lowercase MIME type of the selected image, or `null`.
 * @property imageErrorRes Optional localized string resource describing an image selection or
 * format validation error.
 * @property isReadingImageMetadata `true` while image metadata and MIME type are being resolved
 * off the main thread.
 */
data class CreatePostState(
    override val baseData: BaseData = BaseData(),
    val title: String = BASE_EMPTY_STRING,
    val content: String = BASE_EMPTY_STRING,
    val selectedImageUri: String? = null,
    val selectedImageName: String? = null,
    val selectedImageMimeType: String? = null,
    @param:StringRes val imageErrorRes: Int? = null,
    val isReadingImageMetadata: Boolean = false
) : BaseState {
    val isTitleValid: Boolean
        get() = title.trim().length >= POST_MIN_TEXT_LENGTH

    val isContentValid: Boolean
        get() = content.trim().length >= POST_MIN_TEXT_LENGTH

    val isImageValid: Boolean
        get() = !selectedImageUri.isNullOrBlank() && imageErrorRes == null

    val showTitleLengthError: Boolean
        get() = title.isNotEmpty() && !isTitleValid

    val showContentLengthError: Boolean
        get() = content.isNotEmpty() && !isContentValid

    val isSubmitEnabled: Boolean
        get() = isTitleValid &&
            isContentValid &&
            isImageValid &&
            !isReadingImageMetadata &&
            !baseData.isLoading
}
