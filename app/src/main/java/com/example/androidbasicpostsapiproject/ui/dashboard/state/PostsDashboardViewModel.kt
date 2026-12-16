package com.example.androidbasicpostsapiproject.ui.dashboard.state

import androidx.lifecycle.viewModelScope
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_NOT_FOUND
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_UNAUTHORIZED
import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialog
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.core.ui.state.toBaseError
import com.example.androidbasicpostsapiproject.domain.usecase.DeletePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostsUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.ObserveSessionUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ViewModel for the posts dashboard screen following the [BaseViewModel] UDF/MVI contract.
 *
 * Automatically triggers [PostsDashboardEvent.LoadPosts] on initialization, manages paginated feed
 * navigation (`currentPage` / `totalItems`) with *last-one-wins* concurrency via [fetchPostsJob]
 * (preserving the active page on errors and clamping out-of-range pages automatically), coordinates
 * two-step post deletion with a destructive [BaseDialog] confirmation guarded by *drop-while-active*
 * concurrency via [deletePostJob], resynchronizes server offsets after `200 OK` deletions (stepping
 * back when the last item of a page `> 1` is removed) or upon [PostsDashboardEvent.DismissError]
 * following a `404 Not Found` deletion, and maps network failures via [toBaseError].
 *
 * @param getPostsUseCase Domain use case used to stream paginated posts from the repository.
 * @param deletePostUseCase Domain use case used to delete a confirmed post.
 * @param observeSessionUseCase Domain use case observing the authenticated user session to keep
 * [PostsDashboardState.currentUserId] synchronized for ownership visibility checks.
 */
class PostsDashboardViewModel(
    private val getPostsUseCase: GetPostsUseCase,
    private val deletePostUseCase: DeletePostUseCase,
    private val observeSessionUseCase: ObserveSessionUseCase
) : BaseViewModel<PostsDashboardState, PostsDashboardEvent, PostsDashboardEffect>(
    initialState = PostsDashboardState()
) {
    private var fetchPostsJob: Job? = null
    private var deletePostJob: Job? = null
    private var pendingResyncAfterError: Boolean = false

    init {
        observeCurrentSession()
        onAction(
            event = PostsDashboardEvent.LoadPosts
        )
    }

    private fun observeCurrentSession() {
        viewModelScope.launch {
            observeSessionUseCase().collect { session ->
                updateState {
                    copy(currentUserId = session?.userId.orEmpty())
                }
            }
        }
    }

    override fun onAction(event: PostsDashboardEvent) {
        when (event) {
            PostsDashboardEvent.LoadPosts ->
                fetchPosts(page = uiState.value.currentPage)

            PostsDashboardEvent.PreviousPageClick -> {
                val currentState = uiState.value

                if (!currentState.baseData.isLoading && currentState.hasPreviousPage) {
                    fetchPosts(page = currentState.currentPage - 1)
                }
            }

            PostsDashboardEvent.NextPageClick -> {
                val currentState = uiState.value

                if (!currentState.baseData.isLoading && currentState.hasNextPage) {
                    fetchPosts(page = currentState.currentPage + 1)
                }
            }

            PostsDashboardEvent.DismissError -> {
                updateState {
                    copy(
                        baseData = baseData.copy(
                            error = null
                        )
                    )
                }

                if (pendingResyncAfterError) {
                    pendingResyncAfterError = false

                    val currentState = uiState.value

                    val targetPage = if (
                        currentState.posts.isEmpty() &&
                        currentState.currentPage > INITIAL_POSTS_PAGE
                    ) {
                        currentState.currentPage - 1
                    } else {
                        currentState.currentPage
                    }

                    fetchPosts(page = targetPage)
                }
            }

            is PostsDashboardEvent.OnStatusChange ->
                updateState {
                    copy(
                        statusText = event.status
                    )
                }

            PostsDashboardEvent.UpdateStatusClick -> {
                // TODO: Hook for status update API in future phases
            }

            PostsDashboardEvent.NewPostClick ->
                sendEffect(
                    effect = PostsDashboardEffect.NavigateToCreate
                )

            is PostsDashboardEvent.ViewPostClick ->
                sendEffect(
                    effect = PostsDashboardEffect.NavigateToDetail(postId = event.postId)
                )

            is PostsDashboardEvent.EditPostClick ->
                sendEffect(
                    effect = PostsDashboardEffect.NavigateToEdit(postId = event.postId)
                )

            is PostsDashboardEvent.DeletePostClick ->
                requestDeleteConfirmation(postId = event.postId)

            PostsDashboardEvent.DismissDeleteDialog ->
                updateState {
                    copy(
                        baseData = baseData.copy(
                            dialog = null
                        ),
                        pendingDeletePostId = null
                    )
                }

            PostsDashboardEvent.ConfirmDeletePost ->
                confirmDeletePost()
        }
    }

    private fun fetchPosts(page: Int) {
        fetchPostsJob?.cancel()

        pendingResyncAfterError = false

        val normalizedPage = page.coerceAtLeast(minimumValue = INITIAL_POSTS_PAGE)

        fetchPostsJob = viewModelScope.launch {
            getPostsUseCase(page = normalizedPage).collect { result ->
                when (result) {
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
                                pendingDeletePostId = null
                            )
                        }

                    NetworkResult.Loading ->
                        updateState {
                            copy(
                                baseData = BaseData(
                                    isLoading = true
                                ),
                                pendingDeletePostId = null
                            )
                        }

                    is NetworkResult.Success -> {
                        val paginatedPosts = result.data

                        if (
                            paginatedPosts.posts.isEmpty() &&
                            paginatedPosts.totalItems > 0 &&
                            normalizedPage > INITIAL_POSTS_PAGE
                        ) {
                            val perPage = uiState.value.perPage

                            val lastValidPage = ((paginatedPosts.totalItems + perPage - 1) / perPage)
                                .coerceAtLeast(minimumValue = INITIAL_POSTS_PAGE)

                            if (lastValidPage < normalizedPage) {
                                fetchPosts(page = lastValidPage)

                                return@collect
                            }
                        }

                        updateState {
                            copy(
                                baseData = BaseData(),
                                posts = paginatedPosts.posts,
                                totalItems = paginatedPosts.totalItems,
                                currentPage = normalizedPage,
                                pendingDeletePostId = null
                            )
                        }
                    }
                }
            }
        }
    }

    private fun requestDeleteConfirmation(postId: String) {
        if (deletePostJob?.isActive == true || uiState.value.baseData.isLoading) {
            return
        }

        updateState {
            copy(
                baseData = baseData.copy(
                    dialog = BaseDialog(
                        title = UiText.StringResource(resId = R.string.delete_post_dialog_title),
                        message = UiText.StringResource(resId = R.string.delete_post_dialog_message),
                        confirmButtonText = UiText.StringResource(resId = R.string.btn_delete_post_confirm),
                        dismissButtonText = UiText.StringResource(resId = R.string.btn_delete_post_cancel),
                        type = BaseDialogType.DESTRUCTIVE
                    )
                ),
                pendingDeletePostId = postId
            )
        }
    }

    private fun confirmDeletePost() {
        if (deletePostJob?.isActive == true || uiState.value.baseData.isLoading) {
            return
        }

        val targetPostId = uiState.value.pendingDeletePostId ?: return

        updateState {
            copy(
                baseData = baseData.copy(
                    dialog = null
                ),
                pendingDeletePostId = null
            )
        }

        deletePostJob = viewModelScope.launch {
            deletePostUseCase(postId = targetPostId).collect { result ->
                when (result) {
                    NetworkResult.Loading ->
                        updateState {
                            copy(
                                baseData = BaseData(
                                    isLoading = true
                                )
                            )
                        }

                    is NetworkResult.Success -> {
                        val currentState = uiState.value

                        val targetPage = if (
                            currentState.posts.size <= 1 &&
                            currentState.currentPage > INITIAL_POSTS_PAGE
                        ) {
                            currentState.currentPage - 1
                        } else {
                            currentState.currentPage
                        }

                        updateState {
                            val wasPresent = posts.any { it.id == targetPostId }
                            val updatedPosts = posts.filterNot { it.id == targetPostId }
                            val updatedTotalItems = if (wasPresent) {
                                (totalItems - 1).coerceAtLeast(minimumValue = 0)
                            } else {
                                totalItems
                            }

                            copy(
                                baseData = BaseData(
                                    isLoading = true
                                ),
                                posts = updatedPosts,
                                totalItems = updatedTotalItems
                            )
                        }

                        fetchPosts(page = targetPage)
                    }

                    is NetworkResult.Error -> {
                        if (result.code == HTTP_STATUS_UNAUTHORIZED) {
                            updateState {
                                copy(baseData = BaseData())
                            }
                            return@collect
                        }

                        val isNotFound = result.code == HTTP_STATUS_NOT_FOUND

                        if (isNotFound) {
                            pendingResyncAfterError = true
                        }

                        updateState {
                            val wasPresent = posts.any { it.id == targetPostId }

                            val updatedPosts = if (isNotFound) {
                                posts.filterNot { it.id == targetPostId }
                            } else {
                                posts
                            }

                            val updatedTotalItems = if (isNotFound && wasPresent) {
                                (totalItems - 1).coerceAtLeast(minimumValue = 0)
                            } else {
                                totalItems
                            }

                            copy(
                                baseData = BaseData(
                                    error = result.toBaseError()
                                ),
                                posts = updatedPosts,
                                totalItems = updatedTotalItems
                            )
                        }
                    }
                }
            }
        }
    }
}
