package com.example.androidbasicpostsapiproject.ui.create.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_NOT_FOUND
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_UNAUTHORIZED
import com.example.androidbasicpostsapiproject.core.constants.MAX_POST_IMAGE_SIZE_BYTES
import com.example.androidbasicpostsapiproject.core.constants.POST_ID_PATH_PARAM
import com.example.androidbasicpostsapiproject.core.constants.SUPPORTED_IMAGE_MIME_TYPES
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialog
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.BaseError
import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.core.ui.state.toBaseError
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.repository.ImageContentReader
import com.example.androidbasicpostsapiproject.domain.usecase.CreatePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostByIdUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.UpdatePostUseCase
import com.example.androidbasicpostsapiproject.ui.navigation.CreatePost
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ViewModel managing both Create Post (`POST /feed/post`) and Edit Post (`PUT /feed/post/:postId`)
 * multipart flows following the [BaseViewModel] UDF/MVI contract.
 *
 * Responsibilities:
 * - Reads optional [CreatePost.postId] from [SavedStateHandle] via [POST_ID_PATH_PARAM] (populated
 *   by Navigation Compose's type-safe [CreatePost] route and directly testable in pure JVM unit
 *   tests without Android `Bundle` stubs). When `postId` is present, enters edit mode and preloads
 *   the authoritative post via [GetPostByIdUseCase] using *last-one-wins* job cancellation
 *   ([fetchPostJob]).
 * - Emits [CreatePostEffect.LaunchImagePicker] when the user chooses to attach or replace an image.
 * - Resolves selected image metadata off the main thread via [ImageContentReader], rejecting
 *   unsupported MIME types (outside [SUPPORTED_IMAGE_MIME_TYPES]) and oversized files before
 *   allowing submission while preserving [CreatePostState.existingImageUrl] in edit mode and
 *   cancelling overlapping [imageMetadataJob] lookups (*last-one-wins*).
 * - In edit mode, keeps the submit button disabled via [CreatePostState.isSubmitEnabled] and
 *   ignores [CreatePostEvent.SubmitPost] without issuing any HTTP call while
 *   [CreatePostState.hasChanges] is `false`.
 * - Guards write submissions with an active [submitJob] check (*drop-while-active*) so rapid taps
 *   cannot trigger duplicate server writes, preserving form inputs on failure and mapping backend
 *   HTTP errors via [toBaseError] without exposing raw JSON payloads.
 * - Displays a generic [BaseDialog] on success and emits [CreatePostEffect.NavigateBackWithSuccess]
 *   after user confirmation via [CreatePostEvent.ConfirmSuccessDialog].
 *
 * @param savedStateHandle Navigation back stack [SavedStateHandle] holding the [CreatePost] route.
 * @param getPostByIdUseCase Domain use case fetching the post to preload when editing.
 * @param createPostUseCase Domain use case submitting multipart post creation to the repository.
 * @param updatePostUseCase Domain use case submitting multipart post updates to the repository.
 * @param imageContentReader Pure domain reader for image metadata and upload bytes.
 */
class CreatePostViewModel(
    savedStateHandle: SavedStateHandle,
    private val getPostByIdUseCase: GetPostByIdUseCase,
    private val createPostUseCase: CreatePostUseCase,
    private val updatePostUseCase: UpdatePostUseCase,
    private val imageContentReader: ImageContentReader
) : BaseViewModel<CreatePostState, CreatePostEvent, CreatePostEffect>(
    initialState = CreatePostState()
) {
    private val editingPostId: String? = savedStateHandle
        .get<String>(key = POST_ID_PATH_PARAM)
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    private var fetchPostJob: Job? = null
    private var submitJob: Job? = null
    private var imageMetadataJob: Job? = null

    init {
        val postId = editingPostId

        if (postId != null) {
            updateState {
                copy(editingPostId = postId)
            }

            fetchPostForEdit()
        }
    }

    override fun onAction(event: CreatePostEvent) {
        when (event) {
            is CreatePostEvent.OnTitleChange ->
                updateState {
                    copy(title = event.title)
                }

            is CreatePostEvent.OnContentChange ->
                updateState {
                    copy(content = event.content)
                }

            CreatePostEvent.SelectImageClick -> {
                val state = uiState.value
                if (!state.baseData.isLoading && !state.isLoadingInitialPost) {
                    sendEffect(effect = CreatePostEffect.LaunchImagePicker)
                }
            }

            is CreatePostEvent.OnImageSelected ->
                handleImageSelected(uriString = event.uriString)

            CreatePostEvent.SubmitPost ->
                submitPost()

            CreatePostEvent.RetryLoadPost -> {
                if (editingPostId != null) {
                    fetchPostForEdit()
                }
            }

            CreatePostEvent.DismissError ->
                updateState {
                    copy(
                        baseData = baseData.copy(error = null)
                    )
                }

            CreatePostEvent.DismissDialog -> {
                val isSuccessDialog = uiState.value.baseData.dialog?.type == BaseDialogType.SUCCESS
                updateState {
                    copy(
                        baseData = baseData.copy(dialog = null)
                    )
                }

                if (isSuccessDialog) {
                    sendEffect(effect = CreatePostEffect.NavigateBackWithSuccess)
                }
            }

            CreatePostEvent.ConfirmSuccessDialog -> {
                updateState {
                    copy(
                        baseData = baseData.copy(dialog = null)
                    )
                }

                sendEffect(effect = CreatePostEffect.NavigateBackWithSuccess)
            }

            CreatePostEvent.CancelClick ->
                sendEffect(effect = CreatePostEffect.NavigateBack)
        }
    }

    private fun fetchPostForEdit() {
        val postId = editingPostId ?: return

        fetchPostJob?.cancel()

        fetchPostJob = viewModelScope.launch {
            getPostByIdUseCase(postId = postId).collect { result ->
                when (result) {
                    NetworkResult.Loading ->
                        updateState {
                            copy(
                                baseData = BaseData(isLoading = true),
                                isLoadingInitialPost = true,
                                hasLoadError = false
                            )
                        }

                    is NetworkResult.Success ->
                        updateState {
                            copy(
                                baseData = BaseData(),
                                title = result.data.title,
                                content = result.data.content,
                                initialTitle = result.data.title,
                                initialContent = result.data.content,
                                existingImageUrl = result.data.imageUrl,
                                selectedImageUri = null,
                                selectedImageName = null,
                                selectedImageMimeType = null,
                                imageErrorRes = null,
                                isLoadingInitialPost = false,
                                hasLoadError = false
                            )
                        }

                    is NetworkResult.Error ->
                        updateState {
                            val resolvedError = if (result.code == HTTP_STATUS_UNAUTHORIZED) {
                                null
                            } else {
                                result.toBaseError()
                            }

                            copy(
                                baseData = BaseData(
                                    error = resolvedError
                                ),
                                isLoadingInitialPost = false,
                                hasLoadError = result.code != HTTP_STATUS_UNAUTHORIZED,
                                shouldRefreshFeedOnExit = shouldRefreshFeedOnExit ||
                                    result.code == HTTP_STATUS_NOT_FOUND
                            )
                        }
                }
            }
        }
    }

    private fun handleImageSelected(uriString: String) {
        imageMetadataJob?.cancel()

        imageMetadataJob = viewModelScope.launch {
            updateState {
                copy(
                    isReadingImageMetadata = true,
                    imageErrorRes = null
                )
            }

            val metadata = imageContentReader.readMetadata(uriString = uriString)

            when {
                metadata == null ->
                    updateState {
                        copy(
                            selectedImageUri = null,
                            selectedImageName = null,
                            selectedImageMimeType = null,
                            imageErrorRes = R.string.create_post_image_read_error,
                            isReadingImageMetadata = false
                        )
                    }

                metadata.mimeType !in SUPPORTED_IMAGE_MIME_TYPES ->
                    updateState {
                        copy(
                            selectedImageUri = null,
                            selectedImageName = null,
                            selectedImageMimeType = null,
                            imageErrorRes = R.string.create_post_image_unsupported_format,
                            isReadingImageMetadata = false
                        )
                    }

                metadata.sizeBytes != null && metadata.sizeBytes > MAX_POST_IMAGE_SIZE_BYTES ->
                    updateState {
                        copy(
                            selectedImageUri = null,
                            selectedImageName = null,
                            selectedImageMimeType = null,
                            imageErrorRes = R.string.create_post_image_too_large_error,
                            isReadingImageMetadata = false
                        )
                    }

                else ->
                    updateState {
                        copy(
                            selectedImageUri = metadata.uriString,
                            selectedImageName = metadata.fileName,
                            selectedImageMimeType = metadata.mimeType,
                            imageErrorRes = null,
                            isReadingImageMetadata = false
                        )
                    }
            }
        }
    }

    private fun submitPost() {
        val currentState = uiState.value

        if (!currentState.isSubmitEnabled) return
        if (submitJob?.isActive == true) return

        if (currentState.isEditMode) {
            submitEditPost(currentState = currentState)
        } else {
            submitCreatePost(currentState = currentState)
        }
    }

    private fun submitCreatePost(currentState: CreatePostState) {
        val selectedUri = currentState.selectedImageUri

        if (selectedUri.isNullOrBlank()) return

        submitJob = viewModelScope.launch {
            updateState {
                copy(
                    baseData = BaseData(isLoading = true)
                )
            }

            val imageUpload = readValidatedImageUpload(uriString = selectedUri) ?: return@launch

            createPostUseCase(
                title = currentState.title.trim(),
                content = currentState.content.trim(),
                image = imageUpload
            ).collect { result ->
                handleSubmissionResult(
                    result = result,
                    successTitleRes = R.string.create_post_success_title,
                    successMessageRes = R.string.create_post_success_message
                )
            }
        }
    }

    private fun submitEditPost(currentState: CreatePostState) {
        val postId = editingPostId ?: return
        val selectedUri = currentState.selectedImageUri

        submitJob = viewModelScope.launch {
            updateState {
                copy(
                    baseData = BaseData(isLoading = true)
                )
            }

            val newImageUpload = if (!selectedUri.isNullOrBlank()) {
                readValidatedImageUpload(uriString = selectedUri) ?: return@launch
            } else {
                null
            }

            val preservedImageUrl = if (newImageUpload == null) {
                currentState.existingImageUrl
            } else {
                null
            }

            updatePostUseCase(
                postId = postId,
                title = currentState.title.trim(),
                content = currentState.content.trim(),
                existingImageUrl = preservedImageUrl,
                newImage = newImageUpload
            ).collect { result ->
                handleSubmissionResult(
                    result = result,
                    successTitleRes = R.string.edit_post_success_title,
                    successMessageRes = R.string.edit_post_success_message
                )
            }
        }
    }

    private suspend fun readValidatedImageUpload(uriString: String): PostImageUpload? {
        val imageUpload = imageContentReader.readImageUpload(uriString = uriString)

        return when {
            imageUpload == null || imageUpload.bytes.isEmpty() -> {
                updateState {
                    copy(
                        baseData = BaseData(
                            error = BaseError(
                                errorBody = UiText.StringResource(
                                    resId = R.string.create_post_image_read_error
                                )
                            )
                        )
                    )
                }
                null
            }

            imageUpload.bytes.size > MAX_POST_IMAGE_SIZE_BYTES -> {
                updateState {
                    copy(
                        baseData = BaseData(
                            error = BaseError(
                                errorBody = UiText.StringResource(
                                    resId = R.string.create_post_image_too_large_error
                                )
                            )
                        )
                    )
                }
                null
            }

            imageUpload.mimeType !in SUPPORTED_IMAGE_MIME_TYPES -> {
                updateState {
                    copy(
                        baseData = BaseData(
                            error = BaseError(
                                errorBody = UiText.StringResource(
                                    resId = R.string.create_post_image_unsupported_format
                                )
                            )
                        )
                    )
                }
                null
            }

            else -> imageUpload
        }
    }

    private fun handleSubmissionResult(
        result: NetworkResult<*>,
        successTitleRes: Int,
        successMessageRes: Int
    ) {
        when (result) {
            NetworkResult.Loading ->
                updateState {
                    copy(
                        baseData = BaseData(isLoading = true)
                    )
                }

            is NetworkResult.Success ->
                updateState {
                    copy(
                        baseData = BaseData(
                            dialog = BaseDialog(
                                title = UiText.StringResource(resId = successTitleRes),
                                message = UiText.StringResource(resId = successMessageRes),
                                confirmButtonText = UiText.StringResource(resId = R.string.btn_accept),
                                type = BaseDialogType.SUCCESS
                            )
                        ),
                        shouldRefreshFeedOnExit = true
                    )
                }

            is NetworkResult.Error ->
                updateState {
                    val resolvedError = if (result.code == HTTP_STATUS_UNAUTHORIZED) {
                        null
                    } else {
                        result.toBaseError()
                    }

                    copy(
                        baseData = BaseData(
                            error = resolvedError
                        ),
                        shouldRefreshFeedOnExit = shouldRefreshFeedOnExit ||
                            result.code == HTTP_STATUS_NOT_FOUND
                    )
                }
        }
    }
}
