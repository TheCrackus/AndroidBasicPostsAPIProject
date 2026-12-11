package com.example.androidbasicpostsapiproject.ui.dashboard.state

import androidx.lifecycle.viewModelScope
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_NOT_FOUND
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialog
import com.example.androidbasicpostsapiproject.core.ui.state.BaseDialogType
import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel
import com.example.androidbasicpostsapiproject.core.ui.state.UiText
import com.example.androidbasicpostsapiproject.core.ui.state.toBaseError
import com.example.androidbasicpostsapiproject.domain.usecase.DeletePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostsUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ViewModel for the posts dashboard screen following the [BaseViewModel] UDF/MVI contract.
 *
 * Automatically triggers [PostsDashboardEvent.LoadPosts] on initialization, cancels any in-flight
 * [fetchPostsJob] before starting a new reload (*last-one-wins* for idempotent reads), coordinates
 * two-step post deletion with a destructive [BaseDialog] confirmation, guards delete execution
 * with *drop-while-active* concurrency via [deletePostJob] (never cancelling an in-flight DELETE),
 * removes deleted or `404 Not Found` posts locally without redundant feed refetches, and maps
 * network failures via [toBaseError] so raw JSON payloads never leak into error dialogs.
 *
 * @param getPostsUseCase Domain use case used to stream posts from the repository.
 * @param deletePostUseCase Domain use case used to delete a confirmed post.
 */
class PostsDashboardViewModel(
    private val getPostsUseCase: GetPostsUseCase,
    private val deletePostUseCase: DeletePostUseCase
) : BaseViewModel<PostsDashboardState, PostsDashboardEvent, PostsDashboardEffect>(
    initialState = PostsDashboardState()
) {
    private var fetchPostsJob: Job? = null
    private var deletePostJob: Job? = null

    init {
        onAction(
            event = PostsDashboardEvent.LoadPosts
        )
    }

    override fun onAction(event: PostsDashboardEvent) {
        when (event) {
            PostsDashboardEvent.LoadPosts ->
                fetchPosts()

            PostsDashboardEvent.DismissError ->
                updateState {
                    copy(
                        baseData = baseData.copy(
                            error = null
                        )
                    )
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

    private fun fetchPosts() {
        fetchPostsJob?.cancel()

        fetchPostsJob = viewModelScope.launch {
            getPostsUseCase().collect { result ->
                when (result) {
                    is NetworkResult.Error ->
                        updateState {
                            copy(
                                baseData = BaseData(
                                    error = result.toBaseError()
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

                    is NetworkResult.Success ->
                        updateState {
                            copy(
                                baseData = BaseData(),
                                posts = result.data,
                                pendingDeletePostId = null
                            )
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

                    is NetworkResult.Success ->
                        updateState {
                            copy(
                                baseData = BaseData(),
                                posts = posts.filterNot { it.id == targetPostId }
                            )
                        }

                    is NetworkResult.Error ->
                        updateState {
                            val updatedPosts = if (result.code == HTTP_STATUS_NOT_FOUND) {
                                posts.filterNot { it.id == targetPostId }
                            } else {
                                posts
                            }

                            copy(
                                baseData = BaseData(
                                    error = result.toBaseError()
                                ),
                                posts = updatedPosts
                            )
                        }
                }
            }
        }
    }
}
