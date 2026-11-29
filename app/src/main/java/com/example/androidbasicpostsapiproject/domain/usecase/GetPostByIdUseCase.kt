package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case that retrieves a single [Post] by its unique identifier from [PostRepository].
 *
 * @param repository Source repository providing the post detail stream.
 */
class GetPostByIdUseCase(
    private val repository: PostRepository
) {
    /**
     * Executes the use case for [postId] and returns a cold [Flow] of [NetworkResult] updates.
     *
     * @param postId Unique identifier of the post to fetch.
     * @return Cold [Flow] emitting [NetworkResult.Loading] followed by [NetworkResult.Success]
     * or [NetworkResult.Error].
     */
    operator fun invoke(postId: String): Flow<NetworkResult<Post>> =
        repository.getPostById(postId = postId)
}
