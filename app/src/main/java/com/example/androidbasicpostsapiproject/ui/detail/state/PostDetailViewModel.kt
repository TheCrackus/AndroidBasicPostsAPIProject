package com.example.androidbasicpostsapiproject.ui.detail.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_NOT_FOUND
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_UNAUTHORIZED
import com.example.androidbasicpostsapiproject.core.constants.POST_ID_PATH_PARAM
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel
import com.example.androidbasicpostsapiproject.core.ui.state.toBaseError
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostByIdUseCase
import com.example.androidbasicpostsapiproject.ui.navigation.PostDetail
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ViewModel for the Post Detail screen following the [BaseViewModel] UDF/MVI contract.
 *
 * Extracts the target [PostDetail.postId] from [SavedStateHandle] via [POST_ID_PATH_PARAM]
 * (populated by Navigation Compose's type-safe [PostDetail] route and directly testable in pure
 * JVM unit tests without Android `Bundle` stubs). Automatically dispatches
 * [PostDetailEvent.LoadPost] on initialization, cancels any in-flight [fetchPostJob] before
 * starting a retry (*last-one-wins* for idempotent reads), marks [PostDetailState.shouldRefreshFeedOnExit]
 * when `404 Not Found` indicates the post was removed externally, and maps network failures via
 * [toBaseError] so raw JSON payloads never leak into error dialogs.
 *
 * @param savedStateHandle Navigation back stack [SavedStateHandle] holding the [PostDetail] route.
 * @param getPostByIdUseCase Domain use case retrieving the post detail stream.
 */
class PostDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val getPostByIdUseCase: GetPostByIdUseCase
) : BaseViewModel<PostDetailState, PostDetailEvent, PostDetailEffect>(
    initialState = PostDetailState()
) {
    private val postId: String = savedStateHandle
        .get<String>(key = POST_ID_PATH_PARAM)
        .orEmpty()
    private var fetchPostJob: Job? = null

    init {
        onAction(
            event = PostDetailEvent.LoadPost
        )
    }

    override fun onAction(event: PostDetailEvent) {
        when (event) {
            PostDetailEvent.LoadPost,
            PostDetailEvent.RetryClick ->
                fetchPost()

            PostDetailEvent.DismissError ->
                updateState {
                    copy(
                        baseData = baseData.copy(
                            error = null
                        )
                    )
                }

            PostDetailEvent.NavigateBackClick ->
                sendEffect(
                    effect = PostDetailEffect.NavigateBack
                )
        }
    }

    private fun fetchPost() {
        fetchPostJob?.cancel()
        fetchPostJob = viewModelScope.launch {
            getPostByIdUseCase(postId = postId).collect { result ->
                when (result) {
                    NetworkResult.Loading ->
                        updateState {
                            copy(
                                baseData = BaseData(
                                    isLoading = true
                                ),
                                hasLoadError = false
                            )
                        }

                    is NetworkResult.Success ->
                        updateState {
                            copy(
                                baseData = BaseData(),
                                post = result.data,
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
                                hasLoadError = result.code != HTTP_STATUS_UNAUTHORIZED,
                                shouldRefreshFeedOnExit = shouldRefreshFeedOnExit ||
                                    result.code == HTTP_STATUS_NOT_FOUND
                            )
                        }
                }
            }
        }
    }
}
