package com.example.androidbasicpostsapiproject.ui.dashboard.state

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_NOT_FOUND
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.domain.model.Creator
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import com.example.androidbasicpostsapiproject.domain.usecase.DeletePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostsUseCase
import com.example.androidbasicpostsapiproject.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PostsDashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val postOne = Post(
        id = "post-1",
        title = "First Post",
        content = "First content body",
        imageUrl = "images/1.png",
        creator = Creator(name = "Edgar"),
        createdAt = "2026-12-10T10:00:00.000Z"
    )

    private val postTwo = Post(
        id = "post-2",
        title = "Second Post",
        content = "Second content body",
        imageUrl = "images/2.png",
        creator = Creator(name = "Admin"),
        createdAt = "2026-12-10T11:00:00.000Z"
    )

    private val postThree = Post(
        id = "post-3",
        title = "Third Post",
        content = "Third content body",
        imageUrl = "images/3.png",
        creator = Creator(name = "Edgar"),
        createdAt = "2026-12-10T12:00:00.000Z"
    )

    @Test
    fun `init loads initial posts into state`() = runTest {
        val repository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = listOf(postOne, postTwo)))
                }
            }
        )

        val viewModel = buildViewModel(repository = repository)

        val state = viewModel.uiState.value
        assertFalse(state.baseData.isLoading)
        assertNull(state.baseData.error)
        assertNull(state.baseData.dialog)
        assertEquals(listOf(postOne, postTwo), state.posts)
    }

    @Test
    fun `DeletePostClick opens destructive confirmation dialog without invoking delete repository`() = runTest {
        var deleteCallCount = 0
        val repository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(value = NetworkResult.Success(data = listOf(postOne, postTwo)))
                }
            },
            onDeletePost = {
                deleteCallCount += 1
                flow { emit(value = NetworkResult.Success(data = Unit)) }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postTwo.id))

        val state = viewModel.uiState.value
        assertEquals(0, deleteCallCount)
        assertEquals(postTwo.id, state.pendingDeletePostId)
        val dialog = state.baseData.dialog
        assertNotNull(dialog)
        assertEquals(BaseDialogType.DESTRUCTIVE, dialog?.type)
        assertEquals(
            UiText.StringResource(resId = R.string.delete_post_dialog_title),
            dialog?.title
        )
        assertEquals(
            UiText.StringResource(resId = R.string.delete_post_dialog_message),
            dialog?.message
        )
        assertEquals(
            UiText.StringResource(resId = R.string.btn_delete_post_confirm),
            dialog?.confirmButtonText
        )
        assertEquals(
            UiText.StringResource(resId = R.string.btn_delete_post_cancel),
            dialog?.dismissButtonText
        )
    }

    @Test
    fun `DismissDeleteDialog clears pending post id and dialog without calling repository`() = runTest {
        var deleteCallCount = 0
        val repository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(value = NetworkResult.Success(data = listOf(postOne)))
                }
            },
            onDeletePost = {
                deleteCallCount += 1
                flow { emit(value = NetworkResult.Success(data = Unit)) }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postOne.id))
        viewModel.onAction(event = PostsDashboardEvent.DismissDeleteDialog)

        val state = viewModel.uiState.value
        assertEquals(0, deleteCallCount)
        assertNull(state.pendingDeletePostId)
        assertNull(state.baseData.dialog)
        assertEquals(listOf(postOne), state.posts)
    }

    @Test
    fun `ConfirmDeletePost removes post preserving order and transitions to empty when last item deleted`() = runTest {
        var getPostsCallCount = 0
        val deletedIds = mutableListOf<String>()
        val repository = FakePostRepository(
            onGetPosts = {
                getPostsCallCount += 1
                flow {
                    emit(value = NetworkResult.Success(data = listOf(postOne, postTwo, postThree)))
                }
            },
            onDeletePost = { postId ->
                deletedIds.add(postId)
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = Unit))
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postTwo.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDeletePost)

        assertEquals(listOf(postTwo.id), deletedIds)
        assertEquals(1, getPostsCallCount)
        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertNull(viewModel.uiState.value.baseData.dialog)
        assertNull(viewModel.uiState.value.pendingDeletePostId)
        assertEquals(listOf(postOne, postThree), viewModel.uiState.value.posts)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postOne.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDeletePost)
        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postThree.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDeletePost)

        assertTrue(viewModel.uiState.value.posts.isEmpty())
        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertEquals(1, getPostsCallCount)
    }

    @Test
    fun `ConfirmDeletePost drops concurrent delete actions while deletion is in flight`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var deleteCallCount = 0
        val repository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(value = NetworkResult.Success(data = listOf(postOne, postTwo)))
                }
            },
            onDeletePost = {
                deleteCallCount += 1
                flow {
                    emit(value = NetworkResult.Loading)
                    gate.await()
                    emit(value = NetworkResult.Success(data = Unit))
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postOne.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDeletePost)

        assertTrue(viewModel.uiState.value.baseData.isLoading)
        assertEquals(1, deleteCallCount)

        viewModel.onAction(event = PostsDashboardEvent.ConfirmDeletePost)
        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postTwo.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDeletePost)

        assertEquals(1, deleteCallCount)
        assertNull(viewModel.uiState.value.baseData.dialog)
        assertNull(viewModel.uiState.value.pendingDeletePostId)

        gate.complete(value = Unit)

        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertEquals(listOf(postTwo), viewModel.uiState.value.posts)
    }

    @Test
    fun `ConfirmDeletePost on 404 exposes clean error and removes stale post locally`() = runTest {
        val repository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(value = NetworkResult.Success(data = listOf(postOne, postTwo)))
                }
            },
            onDeletePost = {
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
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postOne.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDeletePost)

        val state = viewModel.uiState.value
        assertFalse(state.baseData.isLoading)
        assertEquals(listOf(postTwo), state.posts)
        val error = state.baseData.error
        assertNotNull(error)
        assertEquals(
            UiText.DynamicString(value = "$ERROR_HTTP_PREFIX $HTTP_STATUS_NOT_FOUND"),
            error?.errorTitle
        )
        assertEquals(
            UiText.DynamicString(value = "Could not found the post!"),
            error?.errorBody
        )
        val bodyText = (error?.errorBody as? UiText.DynamicString)?.value
        assertFalse(bodyText?.contains(other = "{") == true)
    }

    @Test
    fun `ConfirmDeletePost on 500 or network error preserves posts and DismissError clears error`() = runTest {
        val repository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(value = NetworkResult.Success(data = listOf(postOne, postTwo)))
                }
            },
            onDeletePost = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Error(
                            code = 500,
                            errorTitle = "Internal server failure",
                            errorBody = "{\"message\":\"Internal server failure\"}"
                        )
                    )
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postOne.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDeletePost)

        val errorState = viewModel.uiState.value
        assertFalse(errorState.baseData.isLoading)
        assertEquals(listOf(postOne, postTwo), errorState.posts)
        assertNotNull(errorState.baseData.error)
        assertEquals(
            UiText.DynamicString(value = "$ERROR_HTTP_PREFIX 500"),
            errorState.baseData.error?.errorTitle
        )
        assertEquals(
            UiText.DynamicString(value = "Internal server failure"),
            errorState.baseData.error?.errorBody
        )
        val errorBodyText = (errorState.baseData.error?.errorBody as? UiText.DynamicString)?.value
        assertFalse(errorBodyText?.contains(other = "{") == true)

        viewModel.onAction(event = PostsDashboardEvent.DismissError)

        assertNull(viewModel.uiState.value.baseData.error)
        assertEquals(listOf(postOne, postTwo), viewModel.uiState.value.posts)
    }

    private fun buildViewModel(
        repository: PostRepository
    ): PostsDashboardViewModel {
        return PostsDashboardViewModel(
            getPostsUseCase = GetPostsUseCase(repository = repository),
            deletePostUseCase = DeletePostUseCase(repository = repository)
        )
    }

    private class FakePostRepository(
        private val onGetPosts: () -> Flow<NetworkResult<List<Post>>> = {
            flow { emit(value = NetworkResult.Success(data = emptyList())) }
        },
        private val onDeletePost: (String) -> Flow<NetworkResult<Unit>> = {
            flow { emit(value = NetworkResult.Success(data = Unit)) }
        }
    ) : PostRepository {
        override fun getPosts(): Flow<NetworkResult<List<Post>>> = onGetPosts()

        override fun getPostById(postId: String): Flow<NetworkResult<Post>> =
            flow { emit(value = NetworkResult.Loading) }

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
            onDeletePost(postId)
    }
}
