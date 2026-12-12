package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.core.constants.EMPTY_RESPONSE_ERROR_TITLE
import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.mapper.toDomain
import com.example.androidbasicpostsapiproject.data.mapper.toDomainOrNull
import com.example.androidbasicpostsapiproject.data.remote.datasource.PostRemoteDataSource
import com.example.androidbasicpostsapiproject.domain.model.PaginatedPosts
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Default [PostRepository] implementation backed by [PostRemoteDataSource].
 *
 * Emits [NetworkResult.Loading] before querying the remote source, maps DTO envelopes to pure
 * domain models via [toDomain] / [toDomainOrNull], and executes upstream work on
 * [DispatcherProvider.io].
 *
 * @param remoteDataSource Remote data source executing API requests.
 * @param dispatchers Injectable [DispatcherProvider] controlling upstream execution context.
 */
class PostRepositoryImpl(
    private val remoteDataSource: PostRemoteDataSource,
    private val dispatchers: DispatcherProvider
) : PostRepository {

    override fun getPosts(page: Int): Flow<NetworkResult<PaginatedPosts>> = flow {
        emit(value = NetworkResult.Loading)

        val safePage = page.coerceAtLeast(minimumValue = INITIAL_POSTS_PAGE)

        when (val result = remoteDataSource.getPosts(page = safePage)) {
            is NetworkResult.Success -> emit(
                value = NetworkResult.Success(
                    data = result.data.toDomain()
                )
            )

            is NetworkResult.Error -> emit(
                value = result
            )

            is NetworkResult.Loading -> Unit
        }
    }.flowOn(context = dispatchers.io)

    override fun getPostById(postId: String): Flow<NetworkResult<Post>> = flow {
        emit(value = NetworkResult.Loading)

        if (postId.isBlank()) {
            emit(
                value = NetworkResult.Error(
                    errorTitle = EMPTY_RESPONSE_ERROR_TITLE
                )
            )

            return@flow
        }

        when (val result = remoteDataSource.getPostById(postId = postId)) {
            is NetworkResult.Success -> {
                val mappedPost = result.data.toDomainOrNull()
                if (mappedPost != null) {
                    emit(
                        value = NetworkResult.Success(
                            data = mappedPost
                        )
                    )
                } else {
                    emit(
                        value = NetworkResult.Error(
                            errorTitle = EMPTY_RESPONSE_ERROR_TITLE
                        )
                    )
                }
            }

            is NetworkResult.Error -> emit(
                value = result
            )

            is NetworkResult.Loading -> Unit
        }
    }.flowOn(context = dispatchers.io)

    override fun createPost(
        title: String,
        content: String,
        image: PostImageUpload
    ): Flow<NetworkResult<Post>> = flow {
        emit(value = NetworkResult.Loading)

        when (
            val result = remoteDataSource.createPost(
                title = title,
                content = content,
                image = image
            )
        ) {
            is NetworkResult.Success -> emit(
                value = NetworkResult.Success(
                    data = result.data.toDomain()
                )
            )

            is NetworkResult.Error -> emit(
                value = result
            )

            is NetworkResult.Loading -> Unit
        }
    }.flowOn(context = dispatchers.io)

    override fun updatePost(
        postId: String,
        title: String,
        content: String,
        existingImageUrl: String?,
        newImage: PostImageUpload?
    ): Flow<NetworkResult<Post>> = flow {
        emit(value = NetworkResult.Loading)

        if (postId.isBlank()) {
            emit(
                value = NetworkResult.Error(
                    errorTitle = EMPTY_RESPONSE_ERROR_TITLE
                )
            )

            return@flow
        }

        when (
            val result = remoteDataSource.updatePost(
                postId = postId,
                title = title,
                content = content,
                existingImageUrl = existingImageUrl,
                newImage = newImage
            )
        ) {
            is NetworkResult.Success -> emit(
                value = NetworkResult.Success(
                    data = result.data.toDomain()
                )
            )

            is NetworkResult.Error -> emit(
                value = result
            )

            is NetworkResult.Loading -> Unit
        }
    }.flowOn(context = dispatchers.io)

    override fun deletePost(postId: String): Flow<NetworkResult<Unit>> = flow {
        emit(value = NetworkResult.Loading)

        if (postId.isBlank()) {
            emit(
                value = NetworkResult.Error(
                    errorTitle = EMPTY_RESPONSE_ERROR_TITLE
                )
            )

            return@flow
        }

        when (val result = remoteDataSource.deletePost(postId = postId)) {
            is NetworkResult.Success -> emit(
                value = NetworkResult.Success(
                    data = Unit
                )
            )

            is NetworkResult.Error -> emit(
                value = result
            )

            is NetworkResult.Loading -> Unit
        }
    }.flowOn(context = dispatchers.io)
}
