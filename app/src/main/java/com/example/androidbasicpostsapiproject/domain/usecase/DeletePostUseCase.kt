package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case that deletes a single post by its unique identifier via [PostRepository].
 *
 * @param repository Source repository responsible for executing the deletion request.
 */
class DeletePostUseCase(
    private val repository: PostRepository
) {
    /**
     * Executes the deletion for [postId] and returns a cold [Flow] of [NetworkResult] updates.
     *
     * @param postId Unique identifier of the post to delete.
     * @return Cold [Flow] emitting [NetworkResult.Loading] followed by [NetworkResult.Success]
     * with [Unit] or [NetworkResult.Error].
     */
    operator fun invoke(postId: String): Flow<NetworkResult<Unit>> =
        repository.deletePost(postId = postId)
}
