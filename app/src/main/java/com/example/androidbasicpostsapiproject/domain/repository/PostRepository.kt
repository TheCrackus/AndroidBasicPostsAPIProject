package com.example.androidbasicpostsapiproject.domain.repository

import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.PaginatedPosts
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import kotlinx.coroutines.flow.Flow

/**
 * Domain repository contract for reading and managing [Post] resources.
 */
interface PostRepository {
    /**
     * Streams a paginated slice of the posts feed as a cold [Flow] emitting [NetworkResult.Loading]
     * followed by either [NetworkResult.Success] with [PaginatedPosts] or [NetworkResult.Error].
     *
     * @param page 1-based page number to request from the backend (defaults to [INITIAL_POSTS_PAGE]).
     */
    fun getPosts(page: Int = INITIAL_POSTS_PAGE): Flow<NetworkResult<PaginatedPosts>>

    /**
     * Retrieves a single [Post] by its unique identifier as a cold [Flow] emitting
     * [NetworkResult.Loading] followed by either [NetworkResult.Success] or [NetworkResult.Error].
     *
     * @param postId Unique identifier of the post to fetch.
     */
    fun getPostById(postId: String): Flow<NetworkResult<Post>>

    /**
     * Submits a new multipart post creation request as a cold [Flow] emitting
     * [NetworkResult.Loading] followed by either [NetworkResult.Success] with the created [Post]
     * or [NetworkResult.Error].
     *
     * @param title Title of the post to create.
     * @param content Body content of the post to create.
     * @param image Validated binary image payload attached to the post.
     */
    fun createPost(
        title: String,
        content: String,
        image: PostImageUpload
    ): Flow<NetworkResult<Post>>

    /**
     * Submits a multipart post update request as a cold [Flow] emitting [NetworkResult.Loading]
     * followed by either [NetworkResult.Success] with the updated [Post] or [NetworkResult.Error].
     *
     * Supply either [newImage] (to replace the remote image binary) or [existingImageUrl] (the raw
     * relative server path returned by the backend) to preserve the current image without
     * triggering server-side file deletion.
     *
     * @param postId Unique identifier of the post to update.
     * @param title Updated title of the post.
     * @param content Updated body content of the post.
     * @param existingImageUrl Raw relative image path kept when no new image is uploaded.
     * @param newImage Optional validated binary image payload replacing the existing post image.
     */
    fun updatePost(
        postId: String,
        title: String,
        content: String,
        existingImageUrl: String?,
        newImage: PostImageUpload?
    ): Flow<NetworkResult<Post>>

    /**
     * Deletes an existing [Post] by its unique identifier as a cold [Flow] emitting
     * [NetworkResult.Loading] followed by either [NetworkResult.Success] with [Unit] or
     * [NetworkResult.Error].
     *
     * @param postId Unique identifier of the post to delete.
     */
    fun deletePost(postId: String): Flow<NetworkResult<Unit>>
}
