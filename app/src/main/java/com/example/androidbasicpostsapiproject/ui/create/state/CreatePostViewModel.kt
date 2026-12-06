package com.example.androidbasicpostsapiproject.ui.create.state

import androidx.lifecycle.viewModelScope
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.MAX_POST_IMAGE_SIZE_BYTES
import com.example.androidbasicpostsapiproject.core.constants.SUPPORTED_IMAGE_MIME_TYPES
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialog
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.BaseError
import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel
import com.example.androidbasicpostsapiproject.core.ui.state.toBaseError
import com.example.androidbasicpostsapiproject.domain.repository.ImageContentReader
import com.example.androidbasicpostsapiproject.domain.usecase.CreatePostUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ViewModel managing the Create Post multipart upload flow following the [BaseViewModel] contract.
 *
 * Responsibilities:
 * - Emits [CreatePostEffect.LaunchImagePicker] when the user chooses to attach an image.
 * - Resolves selected image metadata off the main thread via [ImageContentReader], rejecting
 *   unsupported MIME types (outside [SUPPORTED_IMAGE_MIME_TYPES]) and oversized files before
 *   allowing submission while cancelling overlapping [imageMetadataJob] lookups (*last-one-wins*).
 * - Guards non-idempotent `POST` submission with an active [submitJob] check (*drop-while-active*)
 *   so rapid taps cannot trigger duplicate server writes, preserving form inputs on failure and
 *   mapping backend HTTP errors via [toBaseError] without exposing raw JSON payloads.
 * - Displays a generic [BaseDialog] on success and emits [CreatePostEffect.NavigateBackWithSuccess]
 *   after user confirmation via [CreatePostEvent.ConfirmSuccessDialog].
 *
 * @param createPostUseCase Domain use case submitting multipart post creation to the repository.
 * @param imageContentReader Pure domain reader for image metadata and upload bytes.
 */
class CreatePostViewModel(
    private val createPostUseCase: CreatePostUseCase,
    private val imageContentReader: ImageContentReader
) : BaseViewModel<CreatePostState, CreatePostEvent, CreatePostEffect>(
    initialState = CreatePostState()
) {
    private var submitJob: Job? = null
    private var imageMetadataJob: Job? = null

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
                if (!uiState.value.baseData.isLoading) {
                    sendEffect(effect = CreatePostEffect.LaunchImagePicker)
                }
            }

            is CreatePostEvent.OnImageSelected ->
                handleImageSelected(uriString = event.uriString)

            CreatePostEvent.SubmitPost ->
                submitPost()

            CreatePostEvent.DismissError ->
                updateState {
                    copy(
                        baseData = baseData.copy(error = null)
                    )
                }

            CreatePostEvent.DismissDialog ->
                updateState {
                    copy(
                        baseData = baseData.copy(dialog = null)
                    )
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
        val selectedUri = currentState.selectedImageUri
        if (!currentState.isSubmitEnabled || selectedUri.isNullOrBlank()) return
        if (submitJob?.isActive == true) return

        submitJob = viewModelScope.launch {
            updateState {
                copy(
                    baseData = BaseData(isLoading = true)
                )
            }

            val imageUpload = imageContentReader.readImageUpload(uriString = selectedUri)

            when {
                imageUpload == null || imageUpload.bytes.isEmpty() -> {
                    updateState {
                        copy(
                            baseData = BaseData(
                                error = BaseError(
                                    errorBodyRes = R.string.create_post_image_read_error
                                )
                            )
                        )
                    }
                    return@launch
                }

                imageUpload.bytes.size > MAX_POST_IMAGE_SIZE_BYTES -> {
                    updateState {
                        copy(
                            baseData = BaseData(
                                error = BaseError(
                                    errorBodyRes = R.string.create_post_image_too_large_error
                                )
                            )
                        )
                    }
                    return@launch
                }

                imageUpload.mimeType !in SUPPORTED_IMAGE_MIME_TYPES -> {
                    updateState {
                        copy(
                            baseData = BaseData(
                                error = BaseError(
                                    errorBodyRes = R.string.create_post_image_unsupported_format
                                )
                            )
                        )
                    }
                    return@launch
                }
            }

            createPostUseCase(
                title = currentState.title.trim(),
                content = currentState.content.trim(),
                image = imageUpload
            ).collect { result ->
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
                                        titleRes = R.string.create_post_success_title,
                                        messageRes = R.string.create_post_success_message,
                                        confirmButtonTextRes = R.string.btn_accept,
                                        type = BaseDialogType.SUCCESS
                                    )
                                )
                            )
                        }

                    is NetworkResult.Error ->
                        updateState {
                            copy(
                                baseData = BaseData(
                                    error = result.toBaseError()
                                )
                            )
                        }
                }
            }
        }
    }
}
