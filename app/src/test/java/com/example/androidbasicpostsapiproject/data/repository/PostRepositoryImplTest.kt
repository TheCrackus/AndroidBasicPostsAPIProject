package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.core.constants.EMPTY_RESPONSE_ERROR_TITLE
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.remote.datasource.PostRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.CreatorDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostRepositoryImplTest {

    private val testDispatchers = object : DispatcherProvider {
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
    }

    @Test
    fun `getPostById emits error without hitting remote source when postId is blank`() = runBlocking {
        var remoteCalled = false
        val fakeRemote = FakePostRemoteDataSource(
            onGetPostById = {
                remoteCalled = true
                NetworkResult.Success(data = PostDetailResponseDto())
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatchers
        )

        val emissions = repository.getPostById(postId = "   ").toList()

        assertFalse(remoteCalled)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val error = emissions[1] as NetworkResult.Error
        assertEquals(EMPTY_RESPONSE_ERROR_TITLE, error.errorTitle)
    }

    @Test
    fun `getPostById emits loading then success when remote returns valid post`() = runBlocking {
        val fakeRemote = FakePostRemoteDataSource(
            onGetPostById = { postId ->
                NetworkResult.Success(
                    data = PostDetailResponseDto(
                        message = "Post fetched!",
                        post = PostDto(
                            _id = postId,
                            title = "Does that work?",
                            content = "Full content",
                            imageUrl = "images/astronaut_toy.png",
                            creator = CreatorDto(name = "Edgar CF"),
                            createdAt = "2026-11-28T20:15:00.000Z"
                        )
                    )
                )
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatchers
        )

        val emissions = repository.getPostById(postId = "post-123").toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val success = emissions[1] as NetworkResult.Success
        assertEquals("post-123", success.data.id)
        assertEquals("Does that work?", success.data.title)
        assertEquals("Edgar CF", success.data.creator?.name)
    }

    @Test
    fun `getPostById emits error when remote returns 200 OK with null post`() = runBlocking {
        val fakeRemote = FakePostRemoteDataSource(
            onGetPostById = {
                NetworkResult.Success(
                    data = PostDetailResponseDto(
                        message = "Post fetched!",
                        post = null
                    )
                )
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatchers
        )

        val emissions = repository.getPostById(postId = "post-123").toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val error = emissions[1] as NetworkResult.Error
        assertEquals(EMPTY_RESPONSE_ERROR_TITLE, error.errorTitle)
    }

    @Test
    fun `getPostById propagates remote 404 or 500 error`() = runBlocking {
        val expectedError = NetworkResult.Error(
            code = 404,
            errorTitle = "Error HTTP 404",
            errorBody = "Could not found the post!"
        )
        val fakeRemote = FakePostRemoteDataSource(
            onGetPostById = { expectedError }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatchers
        )

        val emissions = repository.getPostById(postId = "missing-id").toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
    }

    private class FakePostRemoteDataSource(
        private val onGetPostById: suspend (String) -> NetworkResult<PostDetailResponseDto>
    ) : PostRemoteDataSource {
        override suspend fun getPosts(): NetworkResult<PostsResponseDto> =
            NetworkResult.Success(data = PostsResponseDto())

        override suspend fun getPostById(postId: String): NetworkResult<PostDetailResponseDto> =
            onGetPostById(postId)

        override suspend fun createPost(
            request: CreatePostRequestDto
        ): NetworkResult<CreatePostResponseDto> =
            NetworkResult.Success(data = CreatePostResponseDto())
    }
}
