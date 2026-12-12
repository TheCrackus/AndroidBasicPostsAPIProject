package com.example.androidbasicpostsapiproject.ui.detail.state

import androidx.lifecycle.SavedStateHandle
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_NOT_FOUND
import com.example.androidbasicpostsapiproject.core.constants.POST_ID_PATH_PARAM
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.domain.model.Creator
import com.example.androidbasicpostsapiproject.domain.model.PaginatedPosts
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostByIdUseCase
import com.example.androidbasicpostsapiproject.testing.MainDispatcherRule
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

class PostDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val samplePost = Post(
        id = "post-42",
        title = "Detailed Post",
        content = "Complete body content",
        imageUrl = "images/detail.png",
        creator = Creator(name = "Edgar"),
        createdAt = "2026-12-11T10:00:00.000Z"
    )

    @Test
    fun `init loads post detail successfully without marking feed stale`() = runTest {
        var capturedPostId: String? = null
        val repository = FakePostRepository(
            onGetPostById = { postId ->
                capturedPostId = postId
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = samplePost))
                }
            }
        )

        val viewModel = buildViewModel(
            postId = samplePost.id,
            repository = repository
        )

        val state = viewModel.uiState.value
        assertEquals(samplePost.id, capturedPostId)
        assertFalse(state.baseData.isLoading)
        assertFalse(state.hasLoadError)
        assertFalse(state.shouldRefreshFeedOnExit)
        assertNull(state.baseData.error)
        assertEquals(samplePost, state.post)
    }

    @Test
    fun `404 Not Found exposes error sets hasLoadError and marks feed stale`() = runTest {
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
            postId = "deleted-post-id",
            repository = repository
        )

        val state = viewModel.uiState.value
        assertFalse(state.baseData.isLoading)
        assertNull(state.post)
        assertTrue(state.hasLoadError)
        assertTrue(state.shouldRefreshFeedOnExit)
        assertEquals(
            UiText.DynamicString(value = "$ERROR_HTTP_PREFIX $HTTP_STATUS_NOT_FOUND"),
            state.baseData.error?.errorTitle
        )
        assertEquals(
            UiText.DynamicString(value = "Could not found the post!"),
            state.baseData.error?.errorBody
        )

        viewModel.onAction(event = PostDetailEvent.DismissError)
        assertNull(viewModel.uiState.value.baseData.error)
        assertTrue(viewModel.uiState.value.hasLoadError)
        assertTrue(viewModel.uiState.value.shouldRefreshFeedOnExit)
    }

    @Test
    fun `500 server error keeps shouldRefreshFeedOnExit false and RetryClick reloads`() = runTest {
        var attempts = 0
        val repository = FakePostRepository(
            onGetPostById = {
                attempts += 1
                if (attempts == 1) {
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Error(
                                code = 500,
                                errorTitle = "Internal Server Error",
                                errorBody = "{\"message\":\"Database error\"}"
                            )
                        )
                    }
                } else {
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(value = NetworkResult.Success(data = samplePost))
                    }
                }
            }
        )

        val viewModel = buildViewModel(
            postId = samplePost.id,
            repository = repository
        )

        assertTrue(viewModel.uiState.value.hasLoadError)
        assertFalse(viewModel.uiState.value.shouldRefreshFeedOnExit)
        assertNotNull(viewModel.uiState.value.baseData.error)

        viewModel.onAction(event = PostDetailEvent.RetryClick)

        val recoveredState = viewModel.uiState.value
        assertEquals(2, attempts)
        assertFalse(recoveredState.hasLoadError)
        assertFalse(recoveredState.shouldRefreshFeedOnExit)
        assertNull(recoveredState.baseData.error)
        assertEquals(samplePost, recoveredState.post)
    }

    @Test
    fun `NavigateBackClick emits NavigateBack effect`() = runTest {
        val repository = FakePostRepository(
            onGetPostById = {
                flow { emit(value = NetworkResult.Success(data = samplePost)) }
            }
        )
        val viewModel = buildViewModel(
            postId = samplePost.id,
            repository = repository
        )

        viewModel.onAction(event = PostDetailEvent.NavigateBackClick)

        assertEquals(PostDetailEffect.NavigateBack, viewModel.uiEffects.first())
    }

    private fun buildViewModel(
        postId: String,
        repository: PostRepository
    ): PostDetailViewModel {
        return PostDetailViewModel(
            savedStateHandle = SavedStateHandle(initialState = mapOf(POST_ID_PATH_PARAM to postId)),
            getPostByIdUseCase = GetPostByIdUseCase(repository = repository)
        )
    }

    private class FakePostRepository(
        private val onGetPostById: (String) -> Flow<NetworkResult<Post>>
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
        ): Flow<NetworkResult<Post>> = flow { emit(value = NetworkResult.Loading) }

        override fun updatePost(
            postId: String,
            title: String,
            content: String,
            existingImageUrl: String?,
            newImage: PostImageUpload?
        ): Flow<NetworkResult<Post>> = flow { emit(value = NetworkResult.Loading) }

        override fun deletePost(postId: String): Flow<NetworkResult<Unit>> =
            flow { emit(value = NetworkResult.Success(data = Unit)) }
    }
}
