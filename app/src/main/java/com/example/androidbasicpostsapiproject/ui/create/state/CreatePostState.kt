package com.example.androidbasicpostsapiproject.ui.create.state

import androidx.annotation.StringRes
import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.constants.POST_MIN_TEXT_LENGTH
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseState
import com.example.androidbasicpostsapiproject.core.utils.resolvePostImageUrl

private const val UNIX_PATH_SEPARATOR = '/'
private const val WINDOWS_PATH_SEPARATOR = '\\'

/**
 * Immutable UI state representing the Create / Edit Post modal screen following UDF/MVI.
 *
 * @property baseData Core UI overlay flags including loading, error, and notification dialogs.
 * @property title Text entered in the post title field.
 * @property content Text entered in the post content body field.
 * @property selectedImageUri String URI of the newly picked and validated image, or `null` when
 * none is selected.
 * @property selectedImageName Sanitized display file name of the newly selected image, or `null`.
 * @property selectedImageMimeType Validated lowercase MIME type of the newly selected image, or
 * `null`.
 * @property imageErrorRes Optional localized string resource describing an image selection or
 * format validation error.
 * @property isReadingImageMetadata `true` while image metadata and MIME type are being resolved
 * off the main thread.
 * @property editingPostId Identifier of the post being edited, or `null` when creating a new post.
 * @property initialTitle Original post title fetched for edit mode, used for dirty-check
 * comparison.
 * @property initialContent Original post content fetched for edit mode, used for dirty-check
 * comparison.
 * @property existingImageUrl Raw relative image path stored on the server for the post being
 * edited (preserved intact for `PUT /feed/post/:postId` when no new image is picked).
 * @property isLoadingInitialPost `true` while fetching the post details to preload edit mode.
 * @property hasLoadError `true` when fetching the initial post for editing failed.
 * @property shouldRefreshFeedOnExit `true` when the server state diverged from the feed (post
 * created/updated or `404 Not Found` because the edited post was deleted externally), signalling
 * the parent dashboard to refresh when resumed.
 */
data class CreatePostState(
    override val baseData: BaseData = BaseData(),
    val title: String = BASE_EMPTY_STRING,
    val content: String = BASE_EMPTY_STRING,
    val selectedImageUri: String? = null,
    val selectedImageName: String? = null,
    val selectedImageMimeType: String? = null,
    @param:StringRes val imageErrorRes: Int? = null,
    val isReadingImageMetadata: Boolean = false,
    val editingPostId: String? = null,
    val initialTitle: String = BASE_EMPTY_STRING,
    val initialContent: String = BASE_EMPTY_STRING,
    val existingImageUrl: String? = null,
    val isLoadingInitialPost: Boolean = false,
    val hasLoadError: Boolean = false,
    val shouldRefreshFeedOnExit: Boolean = false
) : BaseState {
    val isEditMode: Boolean
        get() = !editingPostId.isNullOrBlank()

    val hasChanges: Boolean
        get() = !isEditMode ||
            title.trim() != initialTitle.trim() ||
            content.trim() != initialContent.trim() ||
            !selectedImageUri.isNullOrBlank()

    val displayedImageModel: String?
        get() = selectedImageUri ?: resolvePostImageUrl(imageUrl = existingImageUrl)

    val displayedImageName: String?
        get() = selectedImageName ?: existingImageUrl
            ?.takeIf { it.isNotBlank() }
            ?.substringAfterLast(delimiter = UNIX_PATH_SEPARATOR)
            ?.substringAfterLast(delimiter = WINDOWS_PATH_SEPARATOR)
            ?.takeIf { it.isNotBlank() }

    val isTitleValid: Boolean
        get() = title.trim().length >= POST_MIN_TEXT_LENGTH

    val isContentValid: Boolean
        get() = content.trim().length >= POST_MIN_TEXT_LENGTH

    val isImageValid: Boolean
        get() = imageErrorRes == null &&
            (!selectedImageUri.isNullOrBlank() || (isEditMode && !existingImageUrl.isNullOrBlank()))

    val showTitleLengthError: Boolean
        get() = title.isNotEmpty() && !isTitleValid

    val showContentLengthError: Boolean
        get() = content.isNotEmpty() && !isContentValid

    val isSubmitEnabled: Boolean
        get() = isTitleValid &&
            isContentValid &&
            isImageValid &&
            hasChanges &&
            !isReadingImageMetadata &&
            !isLoadingInitialPost &&
            !hasLoadError &&
            !baseData.isLoading
}
