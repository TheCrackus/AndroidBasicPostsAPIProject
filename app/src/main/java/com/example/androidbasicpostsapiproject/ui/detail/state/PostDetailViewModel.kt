package com.example.androidbasicpostsapiproject.ui.detail.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseError
import com.example.androidbasicpostsapiproject.core.ui.state.BaseViewModel
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostByIdUseCase
import com.example.androidbasicpostsapiproject.ui.navigation.PostDetail
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ViewModel for the Post Detail screen following the [BaseViewModel] UDF/MVI contract.
 *
 * Extracts the target `postId` directly from [SavedStateHandle] via Navigation Compose's
 * type-safe [toRoute] API so the argument survives configuration changes and process death.
 * Automatically dispatches [PostDetailEvent.LoadPost] on initialization and cancels any
 * in-flight request before starting a retry to avoid overlapping emissions.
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
    private val postId: String = savedStateHandle.toRoute<PostDetail>().postId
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
                            copy(
                                baseData = BaseData(
                                    error = BaseError(
                                        errorTitle = result.errorTitle.orEmpty(),
                                        errorBody = result.errorBody.orEmpty()
                                    )
                                ),
                                hasLoadError = true
                            )
                        }
                }
            }
        }
    }
}
