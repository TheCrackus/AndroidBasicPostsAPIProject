package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.Creator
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

class GetPostsUseCaseTest {

    private val samplePost = Post(
        id = "post-1",
        title = "Sample Title",
        content = "Sample Content",
        imageUrl = "images/1.png",
        creator = Creator(name = "Edgar"),
        createdAt = "2026-12-11T10:00:00.000Z"
    )

    @Test
    fun `invoke delegates default page 1 and emits loading then success PaginatedPosts`() = runTest {
        var capturedPage: Int? = null
        val expected = PaginatedPosts(
            posts = listOf(samplePost),
            totalItems = 5
        )
        val repository = FakePostRepository(
            onGetPosts = { page ->
                capturedPage = page
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = expected))
                }
            }
        )
        val useCase = GetPostsUseCase(repository = repository)

        val emissions = useCase().toList()

        assertEquals(INITIAL_POSTS_PAGE, capturedPage)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(NetworkResult.Success(data = expected), emissions[1])
    }

    @Test
    fun `invoke delegates explicit page 3 to repository`() = runTest {
        var capturedPage: Int? = null
        val expected = PaginatedPosts(
            posts = listOf(samplePost),
            totalItems = 5
        )
        val repository = FakePostRepository(
            onGetPosts = { page ->
                capturedPage = page
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = expected))
                }
            }
        )
        val useCase = GetPostsUseCase(repository = repository)

        val emissions = useCase(page = 3).toList()

        assertEquals(3, capturedPage)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(NetworkResult.Success(data = expected), emissions[1])
    }

    @Test
    fun `invoke transparently propagates repository error emissions`() = runTest {
        val expectedError = NetworkResult.Error(
            code = 500,
            errorTitle = "Internal Server Error",
            errorBody = "{\"message\":\"Database error\"}"
        )
        val repository = FakePostRepository(
            onGetPosts = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = expectedError)
                }
            }
        )
        val useCase = GetPostsUseCase(repository = repository)

        val emissions = useCase(page = 2).toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
    }

    private class FakePostRepository(
        private val onGetPosts: (Int) -> Flow<NetworkResult<PaginatedPosts>>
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
            flow { emit(value = NetworkResult.Success(data = Unit)) }
    }
}
