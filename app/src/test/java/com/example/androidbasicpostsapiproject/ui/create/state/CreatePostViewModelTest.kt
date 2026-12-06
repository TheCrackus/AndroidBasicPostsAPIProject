package com.example.androidbasicpostsapiproject.ui.create.state

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_PNG
import com.example.androidbasicpostsapiproject.core.constants.MAX_POST_IMAGE_SIZE_BYTES
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.domain.model.Creator
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.model.SelectedImageMetadata
import com.example.androidbasicpostsapiproject.domain.repository.ImageContentReader
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import com.example.androidbasicpostsapiproject.domain.usecase.CreatePostUseCase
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
        assertEquals(R.string.create_post_image_read_error, state.baseData.error?.errorBodyRes)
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
        assertEquals("$ERROR_HTTP_PREFIX 422", state.baseData.error?.errorTitle)
        assertEquals("Validation failed!", state.baseData.error?.errorBody)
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
        assertEquals(R.string.create_post_success_title, state.baseData.dialog?.titleRes)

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

    private fun fillValidForm(viewModel: CreatePostViewModel) {
        viewModel.onAction(event = CreatePostEvent.OnTitleChange(title = "My valid title"))
        viewModel.onAction(event = CreatePostEvent.OnContentChange(content = "My valid post content"))
        viewModel.onAction(
            event = CreatePostEvent.OnImageSelected(uriString = "content://media/valid.png")
        )
        assertTrue(viewModel.uiState.value.isSubmitEnabled)
    }

    private fun buildViewModel(
        postRepository: PostRepository = FakePostRepository(),
        imageContentReader: ImageContentReader = FakeImageContentReader()
    ): CreatePostViewModel {
        return CreatePostViewModel(
            createPostUseCase = CreatePostUseCase(repository = postRepository),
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
        private val onCreatePost: (String, String, PostImageUpload) -> Flow<NetworkResult<Post>> = { _, _, _ ->
            flow { emit(value = NetworkResult.Loading) }
        }
    ) : PostRepository {
        override fun getPosts(): Flow<NetworkResult<List<Post>>> =
            flow { emit(value = NetworkResult.Success(data = emptyList())) }

        override fun getPostById(postId: String): Flow<NetworkResult<Post>> =
            flow { emit(value = NetworkResult.Loading) }

        override fun createPost(
            title: String,
            content: String,
            image: PostImageUpload
        ): Flow<NetworkResult<Post>> = onCreatePost(title, content, image)
    }
}
