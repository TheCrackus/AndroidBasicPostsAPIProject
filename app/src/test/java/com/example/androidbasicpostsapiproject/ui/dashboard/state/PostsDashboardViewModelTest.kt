package com.example.androidbasicpostsapiproject.ui.dashboard.state

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_NOT_FOUND
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_UNAUTHORIZED
import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.domain.model.Creator
import com.example.androidbasicpostsapiproject.domain.model.GetUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.PaginatedPosts
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.model.UpdateUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import com.example.androidbasicpostsapiproject.domain.repository.SessionRepository
import com.example.androidbasicpostsapiproject.domain.usecase.DeletePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostsUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetUserStatusUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.ObserveSessionUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.UpdateUserStatusUseCase
import com.example.androidbasicpostsapiproject.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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

    private val postFour = Post(
        id = "post-4",
        title = "Fourth Post",
        content = "Fourth content body",
        imageUrl = "images/4.png",
        creator = Creator(name = "Admin"),
        createdAt = "2026-12-10T13:00:00.000Z"
    )

    private val postFive = Post(
        id = "post-5",
        title = "Fifth Post",
        content = "Fifth content body",
        imageUrl = "images/5.png",
        creator = Creator(name = "Edgar"),
        createdAt = "2026-12-10T14:00:00.000Z"
    )

    @Test
    fun `init loads page 1 and derives pagination flags accurately`() = runTest {
        val requestedPages = mutableListOf<Int>()
        val repository = FakePostRepository(
            onGetPosts = { page ->
                requestedPages.add(page)
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = PaginatedPosts(
                                posts = listOf(postOne, postTwo),
                                totalItems = 5
                            )
                        )
                    )
                }
            }
        )

        val viewModel = buildViewModel(repository = repository)

        val state = viewModel.uiState.value
        assertEquals(listOf(INITIAL_POSTS_PAGE), requestedPages)
        assertFalse(state.baseData.isLoading)
        assertNull(state.baseData.error)
        assertNull(state.baseData.dialog)
        assertEquals(listOf(postOne, postTwo), state.posts)
        assertEquals(1, state.currentPage)
        assertEquals(5, state.totalItems)
        assertEquals(3, state.totalPages)
        assertFalse(state.hasPreviousPage)
        assertTrue(state.hasNextPage)
        assertTrue(state.showPaginationControls)
    }

    @Test
    fun `NextPageClick advances to page 2 and PreviousPageClick returns to page 1`() = runTest {
        val requestedPages = mutableListOf<Int>()
        val repository = FakePostRepository(
            onGetPosts = { page ->
                requestedPages.add(page)
                val pageData = when (page) {
                    1 -> PaginatedPosts(posts = listOf(postOne, postTwo), totalItems = 5)
                    2 -> PaginatedPosts(posts = listOf(postThree, postFour), totalItems = 5)
                    else -> PaginatedPosts(posts = listOf(postFive), totalItems = 5)
                }
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = pageData))
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)

        val pageTwoState = viewModel.uiState.value
        assertEquals(2, pageTwoState.currentPage)
        assertEquals(listOf(postThree, postFour), pageTwoState.posts)
        assertTrue(pageTwoState.hasPreviousPage)
        assertTrue(pageTwoState.hasNextPage)
        assertTrue(pageTwoState.showPaginationControls)

        viewModel.onAction(event = PostsDashboardEvent.PreviousPageClick)

        val pageOneState = viewModel.uiState.value
        assertEquals(1, pageOneState.currentPage)
        assertEquals(listOf(postOne, postTwo), pageOneState.posts)
        assertFalse(pageOneState.hasPreviousPage)
        assertTrue(pageOneState.hasNextPage)
        assertEquals(listOf(1, 2, 1), requestedPages)
    }

    @Test
    fun `PreviousPageClick on page 1 and NextPageClick on last page do not invoke repository`() = runTest {
        val requestedPages = mutableListOf<Int>()
        val repository = FakePostRepository(
            onGetPosts = { page ->
                requestedPages.add(page)
                val pageData = if (page == 1) {
                    PaginatedPosts(posts = listOf(postOne, postTwo), totalItems = 3)
                } else {
                    PaginatedPosts(posts = listOf(postThree), totalItems = 3)
                }
                flow {
                    emit(value = NetworkResult.Success(data = pageData))
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.PreviousPageClick)
        assertEquals(listOf(1), requestedPages)

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)
        assertEquals(listOf(1, 2), requestedPages)
        assertEquals(2, viewModel.uiState.value.currentPage)
        assertTrue(viewModel.uiState.value.hasPreviousPage)
        assertFalse(viewModel.uiState.value.hasNextPage)

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)
        assertEquals(listOf(1, 2), requestedPages)
    }

    @Test
    fun `error on NextPageClick exposes BaseError and preserves current page and posts after DismissError`() = runTest {
        val repository = FakePostRepository(
            onGetPosts = { page ->
                if (page == 1) {
                    flow {
                        emit(
                            value = NetworkResult.Success(
                                data = PaginatedPosts(
                                    posts = listOf(postOne, postTwo),
                                    totalItems = 4
                                )
                            )
                        )
                    }
                } else {
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Error(
                                code = 500,
                                errorTitle = "Database failure",
                                errorBody = "{\"message\":\"Database failure\"}"
                            )
                        )
                    }
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)

        val errorState = viewModel.uiState.value
        assertFalse(errorState.baseData.isLoading)
        assertEquals(1, errorState.currentPage)
        assertEquals(4, errorState.totalItems)
        assertEquals(listOf(postOne, postTwo), errorState.posts)
        assertNotNull(errorState.baseData.error)
        assertEquals(
            UiText.DynamicString(value = "$ERROR_HTTP_PREFIX 500"),
            errorState.baseData.error?.errorTitle
        )
        assertEquals(
            UiText.DynamicString(value = "Database failure"),
            errorState.baseData.error?.errorBody
        )

        viewModel.onAction(event = PostsDashboardEvent.DismissError)

        val dismissedState = viewModel.uiState.value
        assertNull(dismissedState.baseData.error)
        assertEquals(1, dismissedState.currentPage)
        assertEquals(4, dismissedState.totalItems)
        assertEquals(listOf(postOne, postTwo), dismissedState.posts)
    }

    @Test
    fun `pagination clicks are ignored while loading is in flight`() = runTest {
        val pageTwoGate = CompletableDeferred<Unit>()
        val requestedPages = mutableListOf<Int>()
        val repository = FakePostRepository(
            onGetPosts = { page ->
                requestedPages.add(page)
                when (page) {
                    1 -> flow {
                        emit(
                            value = NetworkResult.Success(
                                data = PaginatedPosts(
                                    posts = listOf(postOne, postTwo),
                                    totalItems = 5
                                )
                            )
                        )
                    }

                    else -> flow {
                        emit(value = NetworkResult.Loading)
                        pageTwoGate.await()
                        emit(
                            value = NetworkResult.Success(
                                data = PaginatedPosts(
                                    posts = listOf(postThree, postFour),
                                    totalItems = 5
                                )
                            )
                        )
                    }
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)
        assertTrue(viewModel.uiState.value.baseData.isLoading)

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)
        viewModel.onAction(event = PostsDashboardEvent.PreviousPageClick)
        assertEquals(listOf(1, 2), requestedPages)

        pageTwoGate.complete(value = Unit)

        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertEquals(2, viewModel.uiState.value.currentPage)
    }

    @Test
    fun `empty response on out-of-range page 3 with totalItems 4 redirects to last valid page 2`() = runTest {
        val requestedPages = mutableListOf<Int>()
        var pageThreeCalls = 0
        val repository = FakePostRepository(
            onGetPosts = { page ->
                requestedPages.add(page)
                when (page) {
                    1 -> flow {
                        emit(
                            value = NetworkResult.Success(
                                data = PaginatedPosts(
                                    posts = listOf(postOne, postTwo),
                                    totalItems = 5
                                )
                            )
                        )
                    }

                    2 -> flow {
                        emit(
                            value = NetworkResult.Success(
                                data = PaginatedPosts(
                                    posts = listOf(postThree, postFour),
                                    totalItems = if (pageThreeCalls > 0) 4 else 5
                                )
                            )
                        )
                    }

                    else -> {
                        pageThreeCalls += 1
                        flow {
                            emit(
                                value = NetworkResult.Success(
                                    data = PaginatedPosts(
                                        posts = emptyList(),
                                        totalItems = 4
                                    )
                                )
                            )
                        }
                    }
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)
        assertEquals(2, viewModel.uiState.value.currentPage)

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)

        val state = viewModel.uiState.value
        assertEquals(listOf(1, 2, 3, 2), requestedPages)
        assertEquals(2, state.currentPage)
        assertEquals(4, state.totalItems)
        assertEquals(listOf(postThree, postFour), state.posts)
        assertTrue(state.hasPreviousPage)
        assertFalse(state.hasNextPage)
    }

    @Test
    fun `totalItems zero or single page hides pagination controls`() = runTest {
        val emptyRepository = FakePostRepository(
            onGetPosts = {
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
            }
        )
        val singlePageRepository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(
                        value = NetworkResult.Success(
                            data = PaginatedPosts(
                                posts = listOf(postOne, postTwo),
                                totalItems = 2
                            )
                        )
                    )
                }
            }
        )

        val emptyViewModel = buildViewModel(repository = emptyRepository)
        val singlePageViewModel = buildViewModel(repository = singlePageRepository)

        assertFalse(emptyViewModel.uiState.value.showPaginationControls)
        assertEquals(1, emptyViewModel.uiState.value.totalPages)
        assertFalse(singlePageViewModel.uiState.value.showPaginationControls)
        assertEquals(1, singlePageViewModel.uiState.value.totalPages)
    }

    @Test
    fun `DeletePostClick opens destructive confirmation dialog without invoking delete repository`() = runTest {
        var deleteCallCount = 0
        val repository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(
                        value = NetworkResult.Success(
                            data = PaginatedPosts(
                                posts = listOf(postOne, postTwo),
                                totalItems = 2
                            )
                        )
                    )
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
                    emit(
                        value = NetworkResult.Success(
                            data = PaginatedPosts(
                                posts = listOf(postOne),
                                totalItems = 1
                            )
                        )
                    )
                }
            },
            onDeletePost = {
                deleteCallCount += 1
                flow { emit(value = NetworkResult.Success(data = Unit)) }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postOne.id))
        viewModel.onAction(event = PostsDashboardEvent.DismissDialog)

        val state = viewModel.uiState.value
        assertEquals(0, deleteCallCount)
        assertNull(state.pendingDeletePostId)
        assertNull(state.baseData.dialog)
        assertEquals(listOf(postOne), state.posts)
    }

    @Test
    fun `ConfirmDeletePost on 200 OK deleting only item on page 2 reloads page 1`() = runTest {
        val backendPosts = mutableListOf(postOne, postTwo, postThree)
        val requestedPages = mutableListOf<Int>()
        val repository = FakePostRepository(
            onGetPosts = { page ->
                requestedPages.add(page)
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = sliceBackendPosts(
                                allPosts = backendPosts,
                                page = page
                            )
                        )
                    )
                }
            },
            onDeletePost = { postId ->
                backendPosts.removeAll { it.id == postId }
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = Unit))
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)
        assertEquals(2, viewModel.uiState.value.currentPage)
        assertEquals(listOf(postThree), viewModel.uiState.value.posts)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postThree.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDialog)

        val state = viewModel.uiState.value
        assertEquals(listOf(1, 2, 1), requestedPages)
        assertFalse(state.baseData.isLoading)
        assertEquals(1, state.currentPage)
        assertEquals(2, state.totalItems)
        assertEquals(listOf(postOne, postTwo), state.posts)
        assertFalse(state.showPaginationControls)
    }

    @Test
    fun `ConfirmDeletePost on 200 OK deleting item on page 1 with 3 total items reloads page 1`() = runTest {
        val backendPosts = mutableListOf(postOne, postTwo, postThree)
        val requestedPages = mutableListOf<Int>()
        val deletedIds = mutableListOf<String>()
        val repository = FakePostRepository(
            onGetPosts = { page ->
                requestedPages.add(page)
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = sliceBackendPosts(
                                allPosts = backendPosts,
                                page = page
                            )
                        )
                    )
                }
            },
            onDeletePost = { postId ->
                deletedIds.add(postId)
                backendPosts.removeAll { it.id == postId }
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = Unit))
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postOne.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDialog)

        val state = viewModel.uiState.value
        assertEquals(listOf(postOne.id), deletedIds)
        assertEquals(listOf(1, 1), requestedPages)
        assertFalse(state.baseData.isLoading)
        assertNull(state.baseData.dialog)
        assertNull(state.pendingDeletePostId)
        assertEquals(1, state.currentPage)
        assertEquals(2, state.totalItems)
        assertEquals(listOf(postTwo, postThree), state.posts)
        assertFalse(state.showPaginationControls)
    }

    @Test
    fun `ConfirmDeletePost drops concurrent delete actions while deletion is in flight`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val backendPosts = mutableListOf(postOne, postTwo)
        var deleteCallCount = 0
        val repository = FakePostRepository(
            onGetPosts = { page ->
                flow {
                    emit(
                        value = NetworkResult.Success(
                            data = sliceBackendPosts(
                                allPosts = backendPosts,
                                page = page
                            )
                        )
                    )
                }
            },
            onDeletePost = { postId ->
                deleteCallCount += 1
                flow {
                    emit(value = NetworkResult.Loading)
                    gate.await()
                    backendPosts.removeAll { it.id == postId }
                    emit(value = NetworkResult.Success(data = Unit))
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postOne.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDialog)

        assertTrue(viewModel.uiState.value.baseData.isLoading)
        assertEquals(1, deleteCallCount)

        viewModel.onAction(event = PostsDashboardEvent.ConfirmDialog)
        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postTwo.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDialog)

        assertEquals(1, deleteCallCount)
        assertNull(viewModel.uiState.value.baseData.dialog)
        assertNull(viewModel.uiState.value.pendingDeletePostId)

        gate.complete(value = Unit)

        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertEquals(listOf(postTwo), viewModel.uiState.value.posts)
        assertEquals(1, viewModel.uiState.value.totalItems)
    }

    @Test
    fun `ConfirmDeletePost on 404 keeps error visible removes item locally and resyncs valid page on DismissError`() = runTest {
        val backendPosts = mutableListOf(postOne, postTwo, postThree)
        val requestedPages = mutableListOf<Int>()
        val repository = FakePostRepository(
            onGetPosts = { page ->
                requestedPages.add(page)
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Success(
                            data = sliceBackendPosts(
                                allPosts = backendPosts,
                                page = page
                            )
                        )
                    )
                }
            },
            onDeletePost = { postId ->
                backendPosts.removeAll { it.id == postId }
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

        viewModel.onAction(event = PostsDashboardEvent.NextPageClick)
        assertEquals(2, viewModel.uiState.value.currentPage)
        assertEquals(listOf(postThree), viewModel.uiState.value.posts)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postThree.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDialog)

        val errorState = viewModel.uiState.value
        assertEquals(listOf(1, 2), requestedPages)
        assertFalse(errorState.baseData.isLoading)
        assertTrue(errorState.posts.isEmpty())
        assertEquals(2, errorState.totalItems)
        val error = errorState.baseData.error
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

        viewModel.onAction(event = PostsDashboardEvent.DismissError)

        val resyncedState = viewModel.uiState.value
        assertEquals(listOf(1, 2, 1), requestedPages)
        assertNull(resyncedState.baseData.error)
        assertFalse(resyncedState.baseData.isLoading)
        assertEquals(1, resyncedState.currentPage)
        assertEquals(2, resyncedState.totalItems)
        assertEquals(listOf(postOne, postTwo), resyncedState.posts)
    }

    @Test
    fun `ConfirmDeletePost on 500 or network error preserves posts and DismissError does not resync`() = runTest {
        val requestedPages = mutableListOf<Int>()
        val repository = FakePostRepository(
            onGetPosts = { page ->
                requestedPages.add(page)
                flow {
                    emit(
                        value = NetworkResult.Success(
                            data = PaginatedPosts(
                                posts = listOf(postOne, postTwo),
                                totalItems = 2
                            )
                        )
                    )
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
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDialog)

        val errorState = viewModel.uiState.value
        assertFalse(errorState.baseData.isLoading)
        assertEquals(listOf(postOne, postTwo), errorState.posts)
        assertEquals(2, errorState.totalItems)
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
        assertEquals(listOf(1), requestedPages)
    }

    @Test
    fun `ConfirmDeletePost 200 OK followed by reload network error removes deleted post optimistically`() = runTest {
        var getPostsCalls = 0
        val repository = FakePostRepository(
            onGetPosts = {
                getPostsCalls += 1
                if (getPostsCalls == 1) {
                    flow {
                        emit(
                            value = NetworkResult.Success(
                                data = PaginatedPosts(
                                    posts = listOf(postOne, postTwo),
                                    totalItems = 3
                                )
                            )
                        )
                    }
                } else {
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Error(
                                code = 500,
                                errorTitle = "Temporary reload failure",
                                errorBody = "{\"message\":\"Temporary reload failure\"}"
                            )
                        )
                    }
                }
            },
            onDeletePost = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = Unit))
                }
            }
        )
        val viewModel = buildViewModel(repository = repository)

        viewModel.onAction(event = PostsDashboardEvent.DeletePostClick(postId = postOne.id))
        viewModel.onAction(event = PostsDashboardEvent.ConfirmDialog)

        val state = viewModel.uiState.value
        assertEquals(2, getPostsCalls)
        assertFalse(state.baseData.isLoading)
        assertNotNull(state.baseData.error)
        assertEquals(listOf(postTwo), state.posts)
        assertEquals(2, state.totalItems)
    }

    @Test
    fun `currentUserId updates reactively when sessionFlow emits session and clears on logout`() =
        runTest {
            val sessionState = MutableStateFlow<UserSession?>(
                value = UserSession(
                    token = "jwt-1",
                    userId = "user-abc",
                    expiresAtMillis = 9_999_999L
                )
            )
            val viewModel = buildViewModel(
                repository = FakePostRepository(),
                sessionRepository = FakeSessionRepository(sessionState = sessionState)
            )

            assertEquals("user-abc", viewModel.uiState.value.currentUserId)

            sessionState.value = null
            assertEquals("", viewModel.uiState.value.currentUserId)
        }

    @Test
    fun `fetchPosts 401 unauthorized suppresses redundant error dialog`() = runTest {
        val repository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Error(
                            code = HTTP_STATUS_UNAUTHORIZED,
                            errorTitle = "$ERROR_HTTP_PREFIX $HTTP_STATUS_UNAUTHORIZED",
                            errorBody = "Not authenticated."
                        )
                    )
                }
            }
        )

        val viewModel = buildViewModel(repository = repository)

        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertNull(viewModel.uiState.value.baseData.error)
    }

    @Test
    fun `OnStatusChange updates statusText and derives isUpdateStatusEnabled`() = runTest {
        val viewModel = buildViewModel(repository = FakePostRepository())

        assertFalse(viewModel.uiState.value.isUpdateStatusEnabled)

        viewModel.onAction(event = PostsDashboardEvent.OnStatusChange(status = "   "))
        assertFalse(viewModel.uiState.value.isUpdateStatusEnabled)

        viewModel.onAction(event = PostsDashboardEvent.OnStatusChange(status = "Working remotely"))
        assertEquals("Working remotely", viewModel.uiState.value.statusText)
        assertTrue(viewModel.uiState.value.isUpdateStatusEnabled)
    }

    @Test
    fun `init loads user status once and pagination does not reload or overwrite draft statusText`() =
        runTest {
            var getStatusCalls = 0
            val postRepository = FakePostRepository(
                onGetPosts = { page ->
                    val pageData = if (page == 1) {
                        PaginatedPosts(posts = listOf(postOne, postTwo), totalItems = 4)
                    } else {
                        PaginatedPosts(posts = listOf(postThree, postFour), totalItems = 4)
                    }
                    flow { emit(value = NetworkResult.Success(data = pageData)) }
                }
            )
            val authRepository = FakeAuthRepository(
                onGetUserStatus = {
                    getStatusCalls += 1
                    flow {
                        emit(
                            value = NetworkResult.Success(
                                data = GetUserStatusResult(status = "I am new!")
                            )
                        )
                    }
                }
            )

            val viewModel = buildViewModel(
                repository = postRepository,
                authRepository = authRepository
            )

            assertEquals(1, getStatusCalls)
            assertEquals("I am new!", viewModel.uiState.value.statusText)

            viewModel.onAction(event = PostsDashboardEvent.OnStatusChange(status = "Draft status"))
            viewModel.onAction(event = PostsDashboardEvent.NextPageClick)

            assertEquals(1, getStatusCalls)
            assertEquals(2, viewModel.uiState.value.currentPage)
            assertEquals("Draft status", viewModel.uiState.value.statusText)
            assertFalse(viewModel.uiState.value.baseData.isLoading)
            assertFalse(viewModel.uiState.value.isStatusLoading)
        }

    @Test
    fun `loadUserStatus clears loading state when repository emits loading then success`() =
        runTest {
            val authRepository = FakeAuthRepository(
                onGetUserStatus = {
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Success(
                                data = GetUserStatusResult(status = "Ready to code")
                            )
                        )
                    }
                }
            )

            val viewModel = buildViewModel(
                repository = FakePostRepository(),
                authRepository = authRepository
            )

            val state = viewModel.uiState.value
            assertEquals("Ready to code", state.statusText)
            assertFalse(state.baseData.isLoading)
            assertFalse(state.isStatusLoading)
            assertNull(state.baseData.error)
        }

    @Test
    fun `loadUserStatus exposes BaseError on server error and clears isStatusLoading`() = runTest {
        val authRepository = FakeAuthRepository(
            onGetUserStatus = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Error(
                            code = 500,
                            errorTitle = "Database failure",
                            errorBody = "{\"message\":\"Database failure\"}"
                        )
                    )
                }
            }
        )

        val viewModel = buildViewModel(
            repository = FakePostRepository(),
            authRepository = authRepository
        )

        val state = viewModel.uiState.value
        assertFalse(state.baseData.isLoading)
        assertFalse(state.isStatusLoading)
        assertNotNull(state.baseData.error)
        assertEquals(
            UiText.DynamicString(value = "$ERROR_HTTP_PREFIX 500"),
            state.baseData.error?.errorTitle
        )
        assertEquals(
            UiText.DynamicString(value = "Database failure"),
            state.baseData.error?.errorBody
        )
    }

    @Test
    fun `loadUserStatus suppresses redundant error dialog on 401 unauthorized`() = runTest {
        val authRepository = FakeAuthRepository(
            onGetUserStatus = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Error(
                            code = HTTP_STATUS_UNAUTHORIZED,
                            errorTitle = "$ERROR_HTTP_PREFIX $HTTP_STATUS_UNAUTHORIZED",
                            errorBody = "Not authenticated."
                        )
                    )
                }
            }
        )

        val viewModel = buildViewModel(
            repository = FakePostRepository(),
            authRepository = authRepository
        )

        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertFalse(viewModel.uiState.value.isStatusLoading)
        assertNull(viewModel.uiState.value.baseData.error)
    }

    @Test
    fun `UpdateStatusClick emits loading then updates statusText shows SUCCESS dialog and ConfirmDialog dismisses it`() =
        runTest {
            var capturedStatus: String? = null
            val authRepository = FakeAuthRepository(
                onGetUserStatus = {
                    flow {
                        emit(
                            value = NetworkResult.Success(
                                data = GetUserStatusResult(status = "Initial status")
                            )
                        )
                    }
                },
                onUpdateUserStatus = { status ->
                    capturedStatus = status
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Success(
                                data = UpdateUserStatusResult(
                                    message = "User updated.",
                                    status = "Updated status"
                                )
                            )
                        )
                    }
                }
            )
            val viewModel = buildViewModel(
                repository = FakePostRepository(),
                authRepository = authRepository
            )

            viewModel.onAction(
                event = PostsDashboardEvent.OnStatusChange(status = "  Updated status  ")
            )
            viewModel.onAction(event = PostsDashboardEvent.UpdateStatusClick)

            val state = viewModel.uiState.value
            assertEquals("Updated status", capturedStatus)
            assertFalse(state.baseData.isLoading)
            assertFalse(state.isStatusLoading)
            assertNull(state.baseData.error)
            assertEquals("Updated status", state.statusText)
            val dialog = state.baseData.dialog
            assertNotNull(dialog)
            assertEquals(BaseDialogType.SUCCESS, dialog?.type)
            assertEquals(
                UiText.StringResource(resId = R.string.update_user_status_success_title),
                dialog?.title
            )
            assertEquals(
                UiText.StringResource(resId = R.string.update_user_status_success_message),
                dialog?.message
            )
            assertEquals(
                UiText.StringResource(resId = R.string.btn_accept),
                dialog?.confirmButtonText
            )

            viewModel.onAction(event = PostsDashboardEvent.ConfirmDialog)

            assertNull(viewModel.uiState.value.baseData.dialog)
        }

    @Test
    fun `UpdateStatusClick ignores blank status without invoking repository`() = runTest {
        var updateCallCount = 0
        val authRepository = FakeAuthRepository(
            onUpdateUserStatus = { status ->
                updateCallCount += 1
                flow {
                    emit(
                        value = NetworkResult.Success(
                            data = UpdateUserStatusResult(
                                message = "User updated.",
                                status = status
                            )
                        )
                    )
                }
            }
        )
        val viewModel = buildViewModel(
            repository = FakePostRepository(),
            authRepository = authRepository
        )

        viewModel.onAction(event = PostsDashboardEvent.OnStatusChange(status = "   "))
        viewModel.onAction(event = PostsDashboardEvent.UpdateStatusClick)

        assertEquals(0, updateCallCount)
        assertNull(viewModel.uiState.value.baseData.dialog)
        assertNull(viewModel.uiState.value.baseData.error)
    }

    @Test
    fun `UpdateStatusClick falls back to trimmed status when server omits status in response`() =
        runTest {
            val authRepository = FakeAuthRepository(
                onUpdateUserStatus = {
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Success(
                                data = UpdateUserStatusResult(
                                    message = "User updated.",
                                    status = ""
                                )
                            )
                        )
                    }
                }
            )
            val viewModel = buildViewModel(
                repository = FakePostRepository(),
                authRepository = authRepository
            )

            viewModel.onAction(
                event = PostsDashboardEvent.OnStatusChange(status = "  Fallback status  ")
            )
            viewModel.onAction(event = PostsDashboardEvent.UpdateStatusClick)

            assertEquals("Fallback status", viewModel.uiState.value.statusText)
            assertNotNull(viewModel.uiState.value.baseData.dialog)
        }

    @Test
    fun `UpdateStatusClick drops concurrent requests while update is in flight`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var updateCallCount = 0
        val authRepository = FakeAuthRepository(
            onUpdateUserStatus = { status ->
                updateCallCount += 1
                flow {
                    emit(value = NetworkResult.Loading)
                    gate.await()
                    emit(
                        value = NetworkResult.Success(
                            data = UpdateUserStatusResult(
                                message = "User updated.",
                                status = status
                            )
                        )
                    )
                }
            }
        )
        val viewModel = buildViewModel(
            repository = FakePostRepository(),
            authRepository = authRepository
        )

        viewModel.onAction(event = PostsDashboardEvent.OnStatusChange(status = "First status"))
        viewModel.onAction(event = PostsDashboardEvent.UpdateStatusClick)
        assertTrue(viewModel.uiState.value.baseData.isLoading)
        assertTrue(viewModel.uiState.value.isStatusLoading)
        assertEquals(1, updateCallCount)

        viewModel.onAction(event = PostsDashboardEvent.OnStatusChange(status = "Second status"))
        viewModel.onAction(event = PostsDashboardEvent.UpdateStatusClick)
        assertEquals(1, updateCallCount)

        gate.complete(value = Unit)

        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertFalse(viewModel.uiState.value.isStatusLoading)
        assertEquals("First status", viewModel.uiState.value.statusText)
    }

    @Test
    fun `UpdateStatusClick exposes BaseError on 422 validation error and preserves statusText`() =
        runTest {
            val authRepository = FakeAuthRepository(
                onUpdateUserStatus = {
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(
                            value = NetworkResult.Error(
                                code = 422,
                                errorTitle = "$ERROR_HTTP_PREFIX 422",
                                errorBody = "Validation failed!"
                            )
                        )
                    }
                }
            )
            val viewModel = buildViewModel(
                repository = FakePostRepository(),
                authRepository = authRepository
            )

            viewModel.onAction(event = PostsDashboardEvent.OnStatusChange(status = "Draft"))
            viewModel.onAction(event = PostsDashboardEvent.UpdateStatusClick)

            val state = viewModel.uiState.value
            assertFalse(state.baseData.isLoading)
            assertFalse(state.isStatusLoading)
            assertEquals("Draft", state.statusText)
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
    fun `UpdateStatusClick suppresses redundant error dialog on 401 unauthorized`() = runTest {
        val authRepository = FakeAuthRepository(
            onUpdateUserStatus = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(
                        value = NetworkResult.Error(
                            code = HTTP_STATUS_UNAUTHORIZED,
                            errorTitle = "$ERROR_HTTP_PREFIX $HTTP_STATUS_UNAUTHORIZED",
                            errorBody = "Not authenticated."
                        )
                    )
                }
            }
        )
        val viewModel = buildViewModel(
            repository = FakePostRepository(),
            authRepository = authRepository
        )

        viewModel.onAction(event = PostsDashboardEvent.OnStatusChange(status = "New status"))
        viewModel.onAction(event = PostsDashboardEvent.UpdateStatusClick)

        assertFalse(viewModel.uiState.value.baseData.isLoading)
        assertFalse(viewModel.uiState.value.isStatusLoading)
        assertNull(viewModel.uiState.value.baseData.error)
    }

    private fun sliceBackendPosts(
        allPosts: List<Post>,
        page: Int,
        perPage: Int = 2
    ): PaginatedPosts {
        val startIndex = ((page - 1) * perPage).coerceAtLeast(minimumValue = 0)
        val pagePosts = if (startIndex >= allPosts.size) {
            emptyList()
        } else {
            allPosts.subList(
                fromIndex = startIndex,
                toIndex = (startIndex + perPage).coerceAtMost(maximumValue = allPosts.size)
            ).toList()
        }
        return PaginatedPosts(
            posts = pagePosts,
            totalItems = allPosts.size
        )
    }

    private fun buildViewModel(
        repository: PostRepository,
        sessionRepository: SessionRepository = FakeSessionRepository(),
        authRepository: AuthRepository = FakeAuthRepository()
    ): PostsDashboardViewModel {
        return PostsDashboardViewModel(
            getPostsUseCase = GetPostsUseCase(repository = repository),
            deletePostUseCase = DeletePostUseCase(repository = repository),
            observeSessionUseCase = ObserveSessionUseCase(sessionRepository = sessionRepository),
            getUserStatusUseCase = GetUserStatusUseCase(authRepository = authRepository),
            updateUserStatusUseCase = UpdateUserStatusUseCase(authRepository = authRepository)
        )
    }

    private class FakeSessionRepository(
        private val sessionState: MutableStateFlow<UserSession?> = MutableStateFlow(value = null)
    ) : SessionRepository {
        override val sessionFlow: Flow<UserSession?> = sessionState
        override val sessionExpiredEvents: Flow<Unit> = MutableSharedFlow()
        override suspend fun saveSession(session: UserSession) {
            sessionState.value = session
        }

        override suspend fun clearSession() {
            sessionState.value = null
        }

        override fun notifySessionExpired() = Unit
    }

    private class FakePostRepository(
        private val onGetPosts: (Int) -> Flow<NetworkResult<PaginatedPosts>> = {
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
        },
        private val onDeletePost: (String) -> Flow<NetworkResult<Unit>> = {
            flow { emit(value = NetworkResult.Success(data = Unit)) }
        }
    ) : PostRepository {
        override fun getPosts(page: Int): Flow<NetworkResult<PaginatedPosts>> =
            onGetPosts(page)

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

    private class FakeAuthRepository(
        private val onGetUserStatus: () -> Flow<NetworkResult<GetUserStatusResult>> = {
            flow {
                emit(
                    value = NetworkResult.Success(
                        data = GetUserStatusResult(status = "")
                    )
                )
            }
        },
        private val onUpdateUserStatus: (String) -> Flow<NetworkResult<UpdateUserStatusResult>> = { status ->
            flow {
                emit(
                    value = NetworkResult.Success(
                        data = UpdateUserStatusResult(
                            message = "User updated.",
                            status = status
                        )
                    )
                )
            }
        }
    ) : AuthRepository {
        override fun login(
            email: String,
            password: String
        ): Flow<NetworkResult<UserSession>> = flow { emit(value = NetworkResult.Loading) }

        override fun signup(
            email: String,
            password: String,
            name: String
        ): Flow<NetworkResult<SignupResult>> = flow { emit(value = NetworkResult.Loading) }

        override fun getUserStatus(): Flow<NetworkResult<GetUserStatusResult>> =
            onGetUserStatus()

        override fun updateUserStatus(status: String): Flow<NetworkResult<UpdateUserStatusResult>> =
            onUpdateUserStatus(status)
    }
}
