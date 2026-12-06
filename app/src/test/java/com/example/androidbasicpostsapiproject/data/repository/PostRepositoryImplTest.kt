package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.core.constants.EMPTY_RESPONSE_ERROR_TITLE
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_PNG
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.remote.datasource.PostRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.CreatorDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PostRepositoryImplTest {

    private val sampleImageUpload = PostImageUpload(
        bytes = byteArrayOf(1, 2, 3, 4),
        fileName = "astronaut_toy.png",
        mimeType = IMAGE_MIME_TYPE_PNG
    )

    private fun TestScope.testDispatcherProvider(): DispatcherProvider {
        val dispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        return object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
    }

    @Test
    fun `getPostById emits error without hitting remote source when postId is blank`() = runTest {
        var remoteCalled = false
        val fakeRemote = FakePostRemoteDataSource(
            onGetPostById = {
                remoteCalled = true
                NetworkResult.Success(data = PostDetailResponseDto())
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.getPostById(postId = "   ").toList()

        assertFalse(remoteCalled)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val error = emissions[1] as NetworkResult.Error
        assertEquals(EMPTY_RESPONSE_ERROR_TITLE, error.errorTitle)
    }

    @Test
    fun `getPostById emits loading then success when remote returns valid post`() = runTest {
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
            dispatchers = testDispatcherProvider()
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
    fun `getPostById emits error when remote returns 200 OK with null post`() = runTest {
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
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.getPostById(postId = "post-123").toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val error = emissions[1] as NetworkResult.Error
        assertEquals(EMPTY_RESPONSE_ERROR_TITLE, error.errorTitle)
    }

    @Test
    fun `getPostById propagates remote 404 or 500 error`() = runTest {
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
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.getPostById(postId = "missing-id").toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
    }

    @Test
    fun `createPost emits loading then success with mapped domain post for multipart upload`() = runTest {
        var capturedTitle: String? = null
        var capturedContent: String? = null
        var capturedImage: PostImageUpload? = null

        val fakeRemote = FakePostRemoteDataSource(
            onCreatePost = { title, content, image ->
                capturedTitle = title
                capturedContent = content
                capturedImage = image
                NetworkResult.Success(
                    data = CreatePostResponseDto(
                        message = "Post was created successfully!",
                        post = PostDto(
                            _id = "created-id-201",
                            title = title,
                            content = content,
                            imageUrl = "images/2026-12-03T19:20:00.000Z-astronaut_toy.png",
                            creator = CreatorDto(name = "Edgar CF"),
                            createdAt = "2026-12-03T19:20:00.000Z"
                        )
                    )
                )
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.createPost(
            title = "Multipart Post",
            content = "Multipart body content",
            image = sampleImageUpload
        ).toList()

        assertEquals("Multipart Post", capturedTitle)
        assertEquals("Multipart body content", capturedContent)
        assertEquals(sampleImageUpload, capturedImage)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val success = emissions[1] as NetworkResult.Success
        assertEquals("created-id-201", success.data.id)
        assertEquals("Multipart Post", success.data.title)
        assertEquals("images/2026-12-03T19:20:00.000Z-astronaut_toy.png", success.data.imageUrl)
    }

    @Test
    fun `createPost propagates HTTP 422 validation error for multipart payload`() = runTest {
        val expectedError = NetworkResult.Error(
            code = 422,
            errorTitle = "No image provided!",
            errorBody = "{\"message\":\"No image provided!\"}"
        )
        val fakeRemote = FakePostRemoteDataSource(
            onCreatePost = { _, _, _ -> expectedError }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.createPost(
            title = "Multipart Post",
            content = "Multipart body content",
            image = sampleImageUpload
        ).toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
    }

    private class FakePostRemoteDataSource(
        private val onGetPostById: suspend (String) -> NetworkResult<PostDetailResponseDto> = {
            NetworkResult.Success(data = PostDetailResponseDto())
        },
        private val onCreatePost: suspend (String, String, PostImageUpload) -> NetworkResult<CreatePostResponseDto> = { _, _, _ ->
            NetworkResult.Success(data = CreatePostResponseDto())
        }
    ) : PostRemoteDataSource {
        override suspend fun getPosts(): NetworkResult<PostsResponseDto> =
            NetworkResult.Success(data = PostsResponseDto())

        override suspend fun getPostById(postId: String): NetworkResult<PostDetailResponseDto> =
            onGetPostById(postId)

        override suspend fun createPost(
            title: String,
            content: String,
            image: PostImageUpload
        ): NetworkResult<CreatePostResponseDto> =
            onCreatePost(title, content, image)
    }
}
