package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.PaginatedPosts
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeletePostUseCaseTest {

    @Test
    fun `invoke delegates exact postId and emits loading then success unit`() = runTest {
        var capturedPostId: String? = null
        val repository = FakePostRepository(
            onDeletePost = { postId ->
                capturedPostId = postId
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = Unit))
                }
            }
        )
        val useCase = DeletePostUseCase(repository = repository)

        val emissions = useCase(postId = "post-42").toList()

        assertEquals("post-42", capturedPostId)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(NetworkResult.Success(data = Unit), emissions[1])
    }

    @Test
    fun `invoke transparently propagates repository error emissions`() = runTest {
        val expectedError = NetworkResult.Error(
            code = 404,
            errorTitle = "Could not found the post!",
            errorBody = "{\"message\":\"Could not found the post!\"}"
        )
        val repository = FakePostRepository(
            onDeletePost = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = expectedError)
                }
            }
        )
        val useCase = DeletePostUseCase(repository = repository)

        val emissions = useCase(postId = "missing-post").toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
    }

    private class FakePostRepository(
        private val onDeletePost: (String) -> Flow<NetworkResult<Unit>>
    ) : PostRepository {
        override fun getPosts(page: Int): Flow<NetworkResult<PaginatedPosts>> =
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
