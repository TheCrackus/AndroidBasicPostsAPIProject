package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.PaginatedPosts
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case that retrieves a paginated slice of posts from [PostRepository].
 *
 * @param repository Source repository providing the paginated posts feed stream.
 */
class GetPostsUseCase(
    private val repository: PostRepository
) {
    /**
     * Executes the use case for the requested [page] and returns a cold [Flow] of [NetworkResult]
     * updates containing [PaginatedPosts].
     *
     * @param page 1-based page number to fetch (defaults to [INITIAL_POSTS_PAGE]).
     */
    operator fun invoke(
        page: Int = INITIAL_POSTS_PAGE
    ): Flow<NetworkResult<PaginatedPosts>> = repository.getPosts(page = page)
}
