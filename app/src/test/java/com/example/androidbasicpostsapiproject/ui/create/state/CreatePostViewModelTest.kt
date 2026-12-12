package com.example.androidbasicpostsapiproject.ui.create.state

import androidx.lifecycle.SavedStateHandle
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_NOT_FOUND
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_PNG
import com.example.androidbasicpostsapiproject.core.constants.MAX_POST_IMAGE_SIZE_BYTES
import com.example.androidbasicpostsapiproject.core.constants.POST_ID_PATH_PARAM
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.domain.model.Creator
import com.example.androidbasicpostsapiproject.domain.model.PaginatedPosts
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.model.SelectedImageMetadata
import com.example.androidbasicpostsapiproject.domain.repository.ImageContentReader
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import com.example.androidbasicpostsapiproject.domain.usecase.CreatePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostByIdUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.UpdatePostUseCase
import com.example.androidbasicpostsapiproject.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CreatePostViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val existingPost = Post(
        id = "post-edit-1",
        title = "Original Title",
        content = "Original post content",
        imageUrl = "images/2026-12-06T02:05:57.263Z-22.jpg",
        creator = Creator(name = "Edgar CF"),
        createdAt = "2026-12-06T02:05:57.263Z"
    )

    @Test
    fun `SelectImageClick emits LaunchImagePicker effect`() = runTest {
        val viewModel = buildViewModel()

        viewModel.onAction(event = CreatePostEvent.SelectImageClick)

        val effect = viewModel.uiEffects.first()
        assertEquals(CreatePostEffect.LaunchImagePicker, effect)
    }

    @Test
    fun `OnImageSelected rejects unsupported MIME type early and clears previous selection`() = runTest {
        val reader = FakeImageContentReader(
            onReadMetadata = { uri ->
                if (uri.endsWith("valid.png")) {
                    SelectedImageMetadata(
                        uriString = uri,
                        fileName = "valid.png",
                        mimeType = IMAGE_MIME_TYPE_PNG
                    )
                } else {
                    SelectedImageMetadata(
                        uriString = uri,
                        fileName = "animation.webp",
                        mimeType = "image/webp"
                    )
                }
            }
        )
        val viewModel = buildViewModel(imageContentReader = reader)

        viewModel.onAction(
            event = CreatePostEvent.OnImageSelected(uriString = "content://media/valid.png")
        )
        assertEquals("content://media/valid.png", viewModel.uiState.value.selectedImageUri)

        viewModel.onAction(
            event = CreatePostEvent.OnImageSelected(uriString = "content://media/animation.webp")
        )

        val state = viewModel.uiState.value
        assertNull(state.selectedImageUri)
        assertNull(state.selectedImageName)
        assertNull(state.selectedImageMimeType)
        assertEquals(R.string.create_post_image_unsupported_format, state.imageErrorRes)
        assertFalse(state.isReadingImageMetadata)
    }

    @Test
    fun `OnImageSelected rejects oversized image early`() = runTest {
        val reader = FakeImageContentReader(
            onReadMetadata = { uri ->
                SelectedImageMetadata(
                    uriString = uri,
                    fileName = "huge.png",
                    mimeType = IMAGE_MIME_TYPE_PNG,
                    sizeBytes = MAX_POST_IMAGE_SIZE_BYTES.toLong() + 1L
                )
            }
        )
        val viewModel = buildViewModel(imageContentReader = reader)

        viewModel.onAction(
            event = CreatePostEvent.OnImageSelected(uriString = "content://media/huge.png")
        )

        val state = viewModel.uiState.value
        assertNull(state.selectedImageUri)
        assertEquals(R.string.create_post_image_too_large_error, state.imageErrorRes)
    }

    @Test
    fun `SubmitPost surfaces read error without calling repository when image bytes cannot be read`() = runTest {
        var repositoryCalled = false
        val repository = FakePostRepository(
            onCreatePost = { _, _, _ ->
                repositoryCalled = true
                flow { emit(value = NetworkResult.Loading) }
            }
        )
        val reader = FakeImageContentReader(
            onReadMetadata = { uri ->
                SelectedImageMetadata(
                    uriString = uri,
                    fileName = "valid.png",
                    mimeType = IMAGE_MIME_TYPE_PNG
                )
            },
            onReadImageUpload = { null }
        )
        val viewModel = buildViewModel(
            postRepository = repository,
            imageContentReader = reader
        )

        fillValidForm(viewModel = viewModel)
        viewModel.onAction(event = CreatePostEvent.SubmitPost)

        val state = viewModel.uiState.value
        assertFalse(repositoryCalled)
        assertFalse(state.baseData.isLoading)
        assertEquals(
            UiText.StringResource(resId = R.string.create_post_image_read_error),
            state.baseData.error?.errorBody
        )
    }

    @Test
    fun `SubmitPost retains form fields and hides raw JSON on HTTP 422 error`() = runTest {
        val repository = FakePostRepository(
            onCreatePost = { _, _, _ ->
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Error(
                            code = 422,
                            errorTitle = "Validation failed!",
                            errorBody = "{\"message\":\"Validation failed!\"}"
                        )
                    )
                }
            }
        )
        val viewModel = buildViewModel(postRepository = repository)

        fillValidForm(viewModel = viewModel)
        viewModel.onAction(event = CreatePostEvent.SubmitPost)

        val state = viewModel.uiState.value
        assertFalse(state.baseData.isLoading)
        assertEquals("My valid title", state.title)
        assertEquals("My valid post content", state.content)
        assertEquals("content://media/valid.png", state.selectedImageUri)
        assertEquals("valid.png", state.selectedImageName)
        assertNotNull(state.baseData.error)
        assertEquals(
            UiText.DynamicString(value = "$ERROR_HTTP_PREFIX 422"),
            state.baseData.error?.errorTitle
        )
        assertEquals(
            UiText.DynamicString(value = "Validation failed!"),
            state.baseData.error?.errorBody
        )
    }

    @Test
    fun `SubmitPost shows success dialog and ConfirmSuccessDialog emits NavigateBackWithSuccess`() = runTest {
        var submittedTitle: String? = null
        var submittedContent: String? = null
        var submittedImage: PostImageUpload? = null

        val repository = FakePostRepository(
            onCreatePost = { title, content, image ->
                submittedTitle = title
                submittedContent = content
                submittedImage = image
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = Post(
                                id = "post-201",
                                title = title,
                                content = content,
                                imageUrl = "images/2026-12-03T19:20:00.000Z-valid.png",
                                creator = Creator(name = "Edgar CF"),
                                createdAt = "2026-12-03T19:20:00.000Z"
                            )
                        )
                    )
                }
            }
        )
        val viewModel = buildViewModel(postRepository = repository)

        fillValidForm(viewModel = viewModel)
        viewModel.onAction(event = CreatePostEvent.SubmitPost)

        val state = viewModel.uiState.value
        assertEquals("My valid title", submittedTitle)
        assertEquals("My valid post content", submittedContent)
        assertEquals("valid.png", submittedImage?.fileName)
        assertEquals(BaseDialogType.SUCCESS, state.baseData.dialog?.type)
        assertEquals(
            UiText.StringResource(resId = R.string.create_post_success_title),
            state.baseData.dialog?.title
        )

        viewModel.onAction(event = CreatePostEvent.ConfirmSuccessDialog)

        assertNull(viewModel.uiState.value.baseData.dialog)
        assertEquals(CreatePostEffect.NavigateBackWithSuccess, viewModel.uiEffects.first())
    }

    @Test
    fun `SubmitPost drops duplicate submit events while an upload is already active`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var createPostCalls = 0

        val repository = FakePostRepository(
            onCreatePost = { title, content, _ ->
                createPostCalls++
                flow {
                    emit(value = NetworkResult.Loading)
                    gate.await()
                    emit(
                        value = NetworkResult.Success(
                            data = Post(
                                id = "post-202",
                                title = title,
                                content = content,
                                imageUrl = "images/valid.png",
                                creator = Creator(name = "Edgar CF"),
                                createdAt = "2026-12-03T19:20:00.000Z"
                            )
                        )
                    )
                }
            }
        )
        val viewModel = buildViewModel(postRepository = repository)

        fillValidForm(viewModel = viewModel)
        viewModel.onAction(event = CreatePostEvent.SubmitPost)
        viewModel.onAction(event = CreatePostEvent.SubmitPost)

        assertEquals(1, createPostCalls)
        assertTrue(viewModel.uiState.value.baseData.isLoading)

        gate.complete(value = Unit)

        assertEquals(1, createPostCalls)
        assertEquals(BaseDialogType.SUCCESS, viewModel.uiState.value.baseData.dialog?.type)
    }

    @Test
    fun `edit mode preloads existing post fields successfully on init`() = runTest {
        val repository = FakePostRepository(
            onGetPostById = { postId ->
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = existingPost.copy(id = postId)))
                }
            }
        )

        val viewModel = buildViewModel(
            postId = existingPost.id,
            postRepository = repository
        )

        val state = viewModel.uiState.value
        assertTrue(state.isEditMode)
        assertEquals(existingPost.id, state.editingPostId)
        assertEquals(existingPost.title, state.title)
        assertEquals(existingPost.content, state.content)
        assertEquals(existingPost.title, state.initialTitle)
        assertEquals(existingPost.content, state.initialContent)
        assertEquals(existingPost.imageUrl, state.existingImageUrl)
        assertFalse(state.isLoadingInitialPost)
        assertFalse(state.hasLoadError)
        assertFalse(state.hasChanges)
        assertFalse(state.isSubmitEnabled)
    }

    @Test
    fun `edit mode sets hasLoadError on preload failure and recovers on RetryLoadPost`() = runTest {
        var attempts = 0
        val repository = FakePostRepository(
            onGetPostById = {
                attempts++
                flow {
                    emit(value = NetworkResult.Loading)
                    if (attempts == 1) {
                        emit(
                            value = NetworkResult.Error(
                                code = 404,
                                errorTitle = "Could not found the post!",
                                errorBody = "{\"message\":\"Could not found the post!\"}"
                            )
                        )
                    } else {
                        emit(value = NetworkResult.Success(data = existingPost))
                    }
                }
            }
        )

        val viewModel = buildViewModel(
            postId = existingPost.id,
            postRepository = repository
        )

        val failedState = viewModel.uiState.value
        assertTrue(failedState.isEditMode)
        assertTrue(failedState.hasLoadError)
        assertFalse(failedState.isLoadingInitialPost)
        assertFalse(failedState.isSubmitEnabled)
        assertNotNull(failedState.baseData.error)

        viewModel.onAction(event = CreatePostEvent.RetryLoadPost)

        val recoveredState = viewModel.uiState.value
        assertEquals(2, attempts)
        assertFalse(recoveredState.hasLoadError)
        assertFalse(recoveredState.isLoadingInitialPost)
        assertNull(recoveredState.baseData.error)
        assertEquals(existingPost.title, recoveredState.title)
        assertEquals(existingPost.imageUrl, recoveredState.existingImageUrl)
    }

    @Test
    fun `edit mode keeps submit disabled and ignores SubmitPost when there are no changes`() = runTest {
        var updateCalled = false
        val repository = FakePostRepository(
            onGetPostById = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = existingPost))
                }
            },
            onUpdatePost = { _, _, _, _, _ ->
                updateCalled = true
                flow { emit(value = NetworkResult.Loading) }
            }
        )

        val viewModel = buildViewModel(
            postId = existingPost.id,
            postRepository = repository
        )

        viewModel.onAction(
            event = CreatePostEvent.OnTitleChange(title = "  ${existingPost.title}  ")
        )
        assertFalse(viewModel.uiState.value.hasChanges)
        assertFalse(viewModel.uiState.value.isSubmitEnabled)

        viewModel.onAction(event = CreatePostEvent.SubmitPost)

        assertFalse(updateCalled)
        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertNull(viewModel.uiState.value.baseData.dialog)
    }

    @Test
    fun `edit mode SubmitPost changing only text sends raw existingImageUrl and null newImage`() = runTest {
        var capturedPostId: String? = null
        var capturedTitle: String? = null
        var capturedContent: String? = null
        var capturedExistingImageUrl: String? = null
        var capturedNewImage: PostImageUpload? = null

        val repository = FakePostRepository(
            onGetPostById = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = existingPost))
                }
            },
            onUpdatePost = { postId, title, content, existingImageUrl, newImage ->
                capturedPostId = postId
                capturedTitle = title
                capturedContent = content
                capturedExistingImageUrl = existingImageUrl
                capturedNewImage = newImage
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = existingPost.copy(
                                title = title,
                                content = content
                            )
                        )
                    )
                }
            }
        )

        val viewModel = buildViewModel(
            postId = existingPost.id,
            postRepository = repository
        )

        viewModel.onAction(event = CreatePostEvent.OnTitleChange(title = "  Updated Title  "))
        viewModel.onAction(event = CreatePostEvent.SubmitPost)

        assertEquals(existingPost.id, capturedPostId)
        assertEquals("Updated Title", capturedTitle)
        assertEquals(existingPost.content, capturedContent)
        assertEquals(existingPost.imageUrl, capturedExistingImageUrl)
        assertNull(capturedNewImage)
        assertEquals(BaseDialogType.SUCCESS, viewModel.uiState.value.baseData.dialog?.type)
        assertEquals(
            UiText.StringResource(resId = R.string.edit_post_success_title),
            viewModel.uiState.value.baseData.dialog?.title
        )

        viewModel.onAction(event = CreatePostEvent.ConfirmSuccessDialog)

        assertNull(viewModel.uiState.value.baseData.dialog)
        assertEquals(CreatePostEffect.NavigateBackWithSuccess, viewModel.uiEffects.first())
    }

    @Test
    fun `edit mode SubmitPost replacing image sends newImage and null existingImageUrl`() = runTest {
        var capturedExistingImageUrl: String? = "unexpected"
        var capturedNewImage: PostImageUpload? = null

        val repository = FakePostRepository(
            onGetPostById = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = existingPost))
                }
            },
            onUpdatePost = { _, title, content, existingImageUrl, newImage ->
                capturedExistingImageUrl = existingImageUrl
                capturedNewImage = newImage
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = existingPost.copy(
                                title = title,
                                content = content,
                                imageUrl = "images/2026-12-07T11:00:00.000Z-valid.png"
                            )
                        )
                    )
                }
            }
        )

        val viewModel = buildViewModel(
            postId = existingPost.id,
            postRepository = repository
        )

        viewModel.onAction(
            event = CreatePostEvent.OnImageSelected(uriString = "content://media/valid.png")
        )
        viewModel.onAction(event = CreatePostEvent.SubmitPost)

        assertNull(capturedExistingImageUrl)
        assertEquals("valid.png", capturedNewImage?.fileName)
        assertEquals(BaseDialogType.SUCCESS, viewModel.uiState.value.baseData.dialog?.type)
        assertEquals(
            UiText.StringResource(resId = R.string.edit_post_success_message),
            viewModel.uiState.value.baseData.dialog?.message
        )
    }

    @Test
    fun `edit mode preserves existingImageUrl when invalid new image is selected`() = runTest {
        val repository = FakePostRepository(
            onGetPostById = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = existingPost))
                }
            }
        )
        val reader = FakeImageContentReader(
            onReadMetadata = { uri ->
                SelectedImageMetadata(
                    uriString = uri,
                    fileName = "bad.webp",
                    mimeType = "image/webp"
                )
            }
        )
        val viewModel = buildViewModel(
            postId = existingPost.id,
            postRepository = repository,
            imageContentReader = reader
        )

        viewModel.onAction(
            event = CreatePostEvent.OnImageSelected(uriString = "content://media/bad.webp")
        )

        val state = viewModel.uiState.value
        assertNull(state.selectedImageUri)
        assertEquals(existingPost.imageUrl, state.existingImageUrl)
        assertEquals(R.string.create_post_image_unsupported_format, state.imageErrorRes)
        assertFalse(state.isSubmitEnabled)
    }

    @Test
    fun `edit mode preload 404 marks feed stale for refresh on exit`() = runTest {
        val repository = FakePostRepository(
            onGetPostById = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Error(
                            code = HTTP_STATUS_NOT_FOUND,
                            errorTitle = "Could not found the post!",
                            errorBody = "{\"message\":\"Could not found the post!\"}"
                        )
                    )
                }
            }
        )

        val viewModel = buildViewModel(
            postId = existingPost.id,
            postRepository = repository
        )

        val state = viewModel.uiState.value
        assertTrue(state.hasLoadError)
        assertTrue(state.shouldRefreshFeedOnExit)
        assertNotNull(state.baseData.error)
    }

    @Test
    fun `edit mode SubmitPost 404 marks feed stale while 500 does not`() = runTest {
        val repo404 = FakePostRepository(
            onGetPostById = {
                flow { emit(value = NetworkResult.Success(data = existingPost)) }
            },
            onUpdatePost = { _, _, _, _, _ ->
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Error(
                            code = HTTP_STATUS_NOT_FOUND,
                            errorTitle = "Could not found the post!",
                            errorBody = "{\"message\":\"Could not found the post!\"}"
                        )
                    )
                }
            }
        )
        val repo500 = FakePostRepository(
            onGetPostById = {
                flow { emit(value = NetworkResult.Success(data = existingPost)) }
            },
            onUpdatePost = { _, _, _, _, _ ->
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Error(
                            code = 500,
                            errorTitle = "Internal Server Error",
                            errorBody = "{\"message\":\"Database down\"}"
                        )
                    )
                }
            }
        )

        val vm404 = buildViewModel(postId = existingPost.id, postRepository = repo404)
        vm404.onAction(event = CreatePostEvent.OnTitleChange(title = "Edited Title 404"))
        vm404.onAction(event = CreatePostEvent.SubmitPost)

        val vm500 = buildViewModel(postId = existingPost.id, postRepository = repo500)
        vm500.onAction(event = CreatePostEvent.OnTitleChange(title = "Edited Title 500"))
        vm500.onAction(event = CreatePostEvent.SubmitPost)

        assertTrue(vm404.uiState.value.shouldRefreshFeedOnExit)
        assertNotNull(vm404.uiState.value.baseData.error)
        assertFalse(vm500.uiState.value.shouldRefreshFeedOnExit)
        assertNotNull(vm500.uiState.value.baseData.error)
    }

    @Test
    fun `DismissDialog on success dialog emits NavigateBackWithSuccess and marks feed stale`() = runTest {
        val repository = FakePostRepository(
            onCreatePost = { title, content, _ ->
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = Post(
                                id = "created-99",
                                title = title,
                                content = content,
                                imageUrl = "images/created.png",
                                creator = Creator(name = "Edgar"),
                                createdAt = "2026-12-11T12:00:00.000Z"
                            )
                        )
                    )
                }
            }
        )
        val viewModel = buildViewModel(postRepository = repository)
        fillValidForm(viewModel = viewModel)

        viewModel.onAction(event = CreatePostEvent.SubmitPost)
        assertTrue(viewModel.uiState.value.shouldRefreshFeedOnExit)
        assertEquals(BaseDialogType.SUCCESS, viewModel.uiState.value.baseData.dialog?.type)

        viewModel.onAction(event = CreatePostEvent.DismissDialog)

        assertNull(viewModel.uiState.value.baseData.dialog)
        assertEquals(CreatePostEffect.NavigateBackWithSuccess, viewModel.uiEffects.first())
    }

    private fun fillValidForm(viewModel: CreatePostViewModel) {
        viewModel.onAction(event = CreatePostEvent.OnTitleChange(title = "My valid title"))
        viewModel.onAction(event = CreatePostEvent.OnContentChange(content = "My valid post content"))
        viewModel.onAction(
            event = CreatePostEvent.OnImageSelected(uriString = "content://media/valid.png")
        )
        assertTrue(viewModel.uiState.value.isSubmitEnabled)
    }

    private fun buildViewModel(
        postId: String? = null,
        postRepository: PostRepository = FakePostRepository(),
        imageContentReader: ImageContentReader = FakeImageContentReader()
    ): CreatePostViewModel {
        val savedStateHandle = if (postId != null) {
            SavedStateHandle(initialState = mapOf(POST_ID_PATH_PARAM to postId))
        } else {
            SavedStateHandle()
        }

        return CreatePostViewModel(
            savedStateHandle = savedStateHandle,
            getPostByIdUseCase = GetPostByIdUseCase(repository = postRepository),
            createPostUseCase = CreatePostUseCase(repository = postRepository),
            updatePostUseCase = UpdatePostUseCase(repository = postRepository),
            imageContentReader = imageContentReader
        )
    }

    private class FakeImageContentReader(
        private val onReadMetadata: suspend (String) -> SelectedImageMetadata? = { uri ->
            SelectedImageMetadata(
                uriString = uri,
                fileName = "valid.png",
                mimeType = IMAGE_MIME_TYPE_PNG,
                sizeBytes = 1024L
            )
        },
        private val onReadImageUpload: suspend (String) -> PostImageUpload? = {
            PostImageUpload(
                bytes = byteArrayOf(10, 20, 30),
                fileName = "valid.png",
                mimeType = IMAGE_MIME_TYPE_PNG
            )
        }
    ) : ImageContentReader {
        override suspend fun readMetadata(uriString: String): SelectedImageMetadata? =
            onReadMetadata(uriString)

        override suspend fun readImageUpload(uriString: String): PostImageUpload? =
            onReadImageUpload(uriString)
    }

    private class FakePostRepository(
        private val onGetPostById: (String) -> Flow<NetworkResult<Post>> = {
            flow { emit(value = NetworkResult.Loading) }
        },
        private val onCreatePost: (String, String, PostImageUpload) -> Flow<NetworkResult<Post>> = { _, _, _ ->
            flow { emit(value = NetworkResult.Loading) }
        },
        private val onUpdatePost: (String, String, String, String?, PostImageUpload?) -> Flow<NetworkResult<Post>> = { _, _, _, _, _ ->
            flow { emit(value = NetworkResult.Loading) }
        }
    ) : PostRepository {
        override fun getPosts(page: Int): Flow<NetworkResult<PaginatedPosts>> =
            flow {
                emit(
                    value = NetworkResult.Success(
                        data = PaginatedPosts(
                            posts = emptyList(),
                            totalItems = 0
                        )
                    )
                )
            }

        override fun getPostById(postId: String): Flow<NetworkResult<Post>> =
            onGetPostById(postId)

        override fun createPost(
            title: String,
            content: String,
            image: PostImageUpload
        ): Flow<NetworkResult<Post>> = onCreatePost(title, content, image)

        override fun updatePost(
            postId: String,
            title: String,
            content: String,
            existingImageUrl: String?,
            newImage: PostImageUpload?
        ): Flow<NetworkResult<Post>> = onUpdatePost(postId, title, content, existingImageUrl, newImage)

        override fun deletePost(postId: String): Flow<NetworkResult<Unit>> =
            flow { emit(value = NetworkResult.Success(data = Unit)) }
    }
}
