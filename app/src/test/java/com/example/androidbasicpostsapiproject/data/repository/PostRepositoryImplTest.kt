package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.core.constants.EMPTY_RESPONSE_ERROR_TITLE
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_PNG
import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.remote.datasource.PostRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.CreatorDto
import com.example.androidbasicpostsapiproject.data.remote.model.DeletePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdatePostResponseDto
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun `getPosts emits loading then success with requested page and mapped PaginatedPosts`() = runTest {
        var capturedPage: Int? = null
        val fakeRemote = FakePostRemoteDataSource(
            onGetPosts = { page ->
                capturedPage = page
                NetworkResult.Success(
                    data = PostsResponseDto(
                        posts = listOf(
                            PostDto(
                                _id = "post-3",
                                title = "Third Post",
                                content = "Third content",
                                imageUrl = "images/3.png",
                                creator = CreatorDto(name = "Edgar"),
                                createdAt = "2026-12-11T10:00:00.000Z"
                            ),
                            PostDto(
                                _id = "post-4",
                                title = "Fourth Post",
                                content = "Fourth content",
                                imageUrl = "images/4.png",
                                creator = CreatorDto(name = "Admin"),
                                createdAt = "2026-12-11T11:00:00.000Z"
                            )
                        ),
                        totalItems = 5
                    )
                )
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.getPosts(page = 2).toList()

        assertEquals(2, capturedPage)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val success = emissions[1] as NetworkResult.Success
        assertEquals(2, success.data.posts.size)
        assertEquals("post-3", success.data.posts[0].id)
        assertEquals(5, success.data.totalItems)
    }

    @Test
    fun `getPosts normalizes page less than or equal to zero to initial page`() = runTest {
        val capturedPages = mutableListOf<Int>()
        val fakeRemote = FakePostRemoteDataSource(
            onGetPosts = { page ->
                capturedPages.add(page)
                NetworkResult.Success(
                    data = PostsResponseDto(
                        posts = emptyList(),
                        totalItems = 0
                    )
                )
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        repository.getPosts(page = 0).toList()
        repository.getPosts(page = -3).toList()

        assertEquals(listOf(INITIAL_POSTS_PAGE, INITIAL_POSTS_PAGE), capturedPages)
    }

    @Test
    fun `getPosts falls back to mapped posts size when remote omits totalItems`() = runTest {
        val fakeRemote = FakePostRemoteDataSource(
            onGetPosts = {
                NetworkResult.Success(
                    data = PostsResponseDto(
                        posts = listOf(
                            PostDto(
                                _id = "post-1",
                                title = "First Post",
                                content = "First content",
                                imageUrl = null,
                                creator = CreatorDto(name = "Edgar"),
                                createdAt = "2026-12-11T10:00:00.000Z"
                            )
                        ),
                        totalItems = null
                    )
                )
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.getPosts(page = 1).toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val success = emissions[1] as NetworkResult.Success
        assertEquals(1, success.data.posts.size)
        assertEquals(1, success.data.totalItems)
    }

    @Test
    fun `getPosts propagates remote network or server error`() = runTest {
        val expectedError = NetworkResult.Error(
            code = 500,
            errorTitle = "Internal Server Error",
            errorBody = "{\"message\":\"Database failure\"}"
        )
        val fakeRemote = FakePostRemoteDataSource(
            onGetPosts = { expectedError }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.getPosts(page = 2).toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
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

    @Test
    fun `updatePost emits error without hitting remote source when postId is blank`() = runTest {
        var remoteCalled = false
        val fakeRemote = FakePostRemoteDataSource(
            onUpdatePost = { _, _, _, _, _ ->
                remoteCalled = true
                NetworkResult.Success(data = UpdatePostResponseDto())
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.updatePost(
            postId = "   ",
            title = "Updated Title",
            content = "Updated content",
            existingImageUrl = "images/22.jpg",
            newImage = null
        ).toList()

        assertFalse(remoteCalled)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val error = emissions[1] as NetworkResult.Error
        assertEquals(EMPTY_RESPONSE_ERROR_TITLE, error.errorTitle)
    }

    @Test
    fun `updatePost emits loading then success preserving existingImageUrl when newImage is null`() = runTest {
        var capturedPostId: String? = null
        var capturedTitle: String? = null
        var capturedContent: String? = null
        var capturedExistingImageUrl: String? = null
        var capturedNewImage: PostImageUpload? = null

        val fakeRemote = FakePostRemoteDataSource(
            onUpdatePost = { postId, title, content, existingImageUrl, newImage ->
                capturedPostId = postId
                capturedTitle = title
                capturedContent = content
                capturedExistingImageUrl = existingImageUrl
                capturedNewImage = newImage
                NetworkResult.Success(
                    data = UpdatePostResponseDto(
                        message = "Post updated!",
                        post = PostDto(
                            _id = postId,
                            title = title,
                            content = content,
                            imageUrl = existingImageUrl,
                            creator = CreatorDto(name = "Edgar CF"),
                            createdAt = "2026-12-06T02:05:57.263Z"
                        )
                    )
                )
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.updatePost(
            postId = "post-123",
            title = "Updated Title",
            content = "Updated content body",
            existingImageUrl = "images/2026-12-06T02:05:57.263Z-22.jpg",
            newImage = null
        ).toList()

        assertEquals("post-123", capturedPostId)
        assertEquals("Updated Title", capturedTitle)
        assertEquals("Updated content body", capturedContent)
        assertEquals("images/2026-12-06T02:05:57.263Z-22.jpg", capturedExistingImageUrl)
        assertNull(capturedNewImage)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val success = emissions[1] as NetworkResult.Success
        assertEquals("post-123", success.data.id)
        assertEquals("Updated Title", success.data.title)
        assertEquals("images/2026-12-06T02:05:57.263Z-22.jpg", success.data.imageUrl)
    }

    @Test
    fun `updatePost emits loading then success sending newImage when replacing image`() = runTest {
        var capturedExistingImageUrl: String? = "unexpected"
        var capturedNewImage: PostImageUpload? = null

        val fakeRemote = FakePostRemoteDataSource(
            onUpdatePost = { postId, title, content, existingImageUrl, newImage ->
                capturedExistingImageUrl = existingImageUrl
                capturedNewImage = newImage
                NetworkResult.Success(
                    data = UpdatePostResponseDto(
                        message = "Post updated!",
                        post = PostDto(
                            _id = postId,
                            title = title,
                            content = content,
                            imageUrl = "images/2026-12-07T10:00:00.000Z-astronaut_toy.png",
                            creator = CreatorDto(name = "Edgar CF"),
                            createdAt = "2026-12-06T02:05:57.263Z"
                        )
                    )
                )
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.updatePost(
            postId = "post-123",
            title = "Updated Title",
            content = "Updated content body",
            existingImageUrl = null,
            newImage = sampleImageUpload
        ).toList()

        assertNull(capturedExistingImageUrl)
        assertEquals(sampleImageUpload, capturedNewImage)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val success = emissions[1] as NetworkResult.Success
        assertEquals("images/2026-12-07T10:00:00.000Z-astronaut_toy.png", success.data.imageUrl)
    }

    @Test
    fun `updatePost propagates HTTP 422 and 404 errors from remote source`() = runTest {
        val error422 = NetworkResult.Error(
            code = 422,
            errorTitle = "Validation failed!",
            errorBody = "{\"message\":\"Validation failed!\"}"
        )
        val error404 = NetworkResult.Error(
            code = 404,
            errorTitle = "Could not found the post!",
            errorBody = "{\"message\":\"Could not found the post!\"}"
        )

        val repo422 = PostRepositoryImpl(
            remoteDataSource = FakePostRemoteDataSource(
                onUpdatePost = { _, _, _, _, _ -> error422 }
            ),
            dispatchers = testDispatcherProvider()
        )
        val repo404 = PostRepositoryImpl(
            remoteDataSource = FakePostRemoteDataSource(
                onUpdatePost = { _, _, _, _, _ -> error404 }
            ),
            dispatchers = testDispatcherProvider()
        )

        val emissions422 = repo422.updatePost(
            postId = "post-123",
            title = "Updated Title",
            content = "Updated content body",
            existingImageUrl = "images/22.jpg",
            newImage = null
        ).toList()
        val emissions404 = repo404.updatePost(
            postId = "missing-id",
            title = "Updated Title",
            content = "Updated content body",
            existingImageUrl = "images/22.jpg",
            newImage = null
        ).toList()

        assertEquals(2, emissions422.size)
        assertTrue(emissions422[0] is NetworkResult.Loading)
        assertEquals(error422, emissions422[1])

        assertEquals(2, emissions404.size)
        assertTrue(emissions404[0] is NetworkResult.Loading)
        assertEquals(error404, emissions404[1])
    }

    @Test
    fun `deletePost emits error without hitting remote source when postId is blank`() = runTest {
        var remoteCalled = false
        val fakeRemote = FakePostRemoteDataSource(
            onDeletePost = {
                remoteCalled = true
                NetworkResult.Success(data = DeletePostResponseDto(message = "Post was deleted successfully"))
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.deletePost(postId = "   ").toList()

        assertFalse(remoteCalled)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val error = emissions[1] as NetworkResult.Error
        assertEquals(EMPTY_RESPONSE_ERROR_TITLE, error.errorTitle)
    }

    @Test
    fun `deletePost emits loading then success unit when remote returns 200 OK`() = runTest {
        var capturedPostId: String? = null
        val fakeRemote = FakePostRemoteDataSource(
            onDeletePost = { postId ->
                capturedPostId = postId
                NetworkResult.Success(
                    data = DeletePostResponseDto(
                        message = "Post was deleted successfully"
                    )
                )
            }
        )
        val repository = PostRepositoryImpl(
            remoteDataSource = fakeRemote,
            dispatchers = testDispatcherProvider()
        )

        val emissions = repository.deletePost(postId = "post-delete-1").toList()

        assertEquals("post-delete-1", capturedPostId)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        val success = emissions[1] as NetworkResult.Success
        assertEquals(Unit, success.data)
    }

    @Test
    fun `deletePost propagates 404, 500, and network errors from remote source`() = runTest {
        val error404 = NetworkResult.Error(
            code = 404,
            errorTitle = "Could not found the post!",
            errorBody = "{\"message\":\"Could not found the post!\"}"
        )
        val error500 = NetworkResult.Error(
            code = 500,
            errorTitle = "Internal Server Error",
            errorBody = "{\"message\":\"Cast to ObjectId failed\"}"
        )
        val networkError = NetworkResult.Error(
            errorTitle = "Sin conexión con el servidor: Verifica que Node.js esté corriendo"
        )

        val repo404 = PostRepositoryImpl(
            remoteDataSource = FakePostRemoteDataSource(onDeletePost = { error404 }),
            dispatchers = testDispatcherProvider()
        )
        val repo500 = PostRepositoryImpl(
            remoteDataSource = FakePostRemoteDataSource(onDeletePost = { error500 }),
            dispatchers = testDispatcherProvider()
        )
        val repoNetwork = PostRepositoryImpl(
            remoteDataSource = FakePostRemoteDataSource(onDeletePost = { networkError }),
            dispatchers = testDispatcherProvider()
        )

        val emissions404 = repo404.deletePost(postId = "missing-id").toList()
        val emissions500 = repo500.deletePost(postId = "invalid-id").toList()
        val emissionsNetwork = repoNetwork.deletePost(postId = "post-1").toList()

        assertEquals(2, emissions404.size)
        assertTrue(emissions404[0] is NetworkResult.Loading)
        assertEquals(error404, emissions404[1])

        assertEquals(2, emissions500.size)
        assertTrue(emissions500[0] is NetworkResult.Loading)
        assertEquals(error500, emissions500[1])

        assertEquals(2, emissionsNetwork.size)
        assertTrue(emissionsNetwork[0] is NetworkResult.Loading)
        assertEquals(networkError, emissionsNetwork[1])
    }

    private class FakePostRemoteDataSource(
        private val onGetPosts: suspend (Int) -> NetworkResult<PostsResponseDto> = {
            NetworkResult.Success(data = PostsResponseDto())
        },
        private val onGetPostById: suspend (String) -> NetworkResult<PostDetailResponseDto> = {
            NetworkResult.Success(data = PostDetailResponseDto())
        },
        private val onCreatePost: suspend (String, String, PostImageUpload) -> NetworkResult<CreatePostResponseDto> = { _, _, _ ->
            NetworkResult.Success(data = CreatePostResponseDto())
        },
        private val onUpdatePost: suspend (String, String, String, String?, PostImageUpload?) -> NetworkResult<UpdatePostResponseDto> = { _, _, _, _, _ ->
            NetworkResult.Success(data = UpdatePostResponseDto())
        },
        private val onDeletePost: suspend (String) -> NetworkResult<DeletePostResponseDto> = {
            NetworkResult.Success(data = DeletePostResponseDto())
        }
    ) : PostRemoteDataSource {
        override suspend fun getPosts(page: Int): NetworkResult<PostsResponseDto> =
            onGetPosts(page)

        override suspend fun getPostById(postId: String): NetworkResult<PostDetailResponseDto> =
            onGetPostById(postId)

        override suspend fun createPost(
            title: String,
            content: String,
            image: PostImageUpload
        ): NetworkResult<CreatePostResponseDto> =
            onCreatePost(title, content, image)

        override suspend fun updatePost(
            postId: String,
            title: String,
            content: String,
            existingImageUrl: String?,
            newImage: PostImageUpload?
        ): NetworkResult<UpdatePostResponseDto> =
            onUpdatePost(postId, title, content, existingImageUrl, newImage)

        override suspend fun deletePost(postId: String): NetworkResult<DeletePostResponseDto> =
            onDeletePost(postId)
    }
}
