package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import kotlinx.coroutines.flow.Flow

/**
 * Domain use case that orchestrates updating an existing [Post] through [PostRepository],
 * supporting both text-only edits (preserving the relative server image path) and image
 * replacement via multipart binary upload.
 *
 * @param repository Source repository providing post update capabilities.
 */
class UpdatePostUseCase(
    private val repository: PostRepository
) {
    /**
     * Executes the post update for [postId] and returns a cold [Flow] emitting the progressive
     * [NetworkResult].
     *
     * @param postId Unique identifier of the post to update.
     * @param title Updated title of the post.
     * @param content Updated body content of the post.
     * @param existingImageUrl Raw relative server image path to keep when [newImage] is `null`.
     * @param newImage Optional validated binary image payload replacing the existing post image.
     * @return Cold [Flow] emitting [NetworkResult.Loading] followed by [NetworkResult.Success]
     * or [NetworkResult.Error].
     */
    operator fun invoke(
        postId: String,
        title: String,
        content: String,
        existingImageUrl: String?,
        newImage: PostImageUpload?
    ): Flow<NetworkResult<Post>> = repository.updatePost(
        postId = postId,
        title = title,
        content = content,
        existingImageUrl = existingImageUrl,
        newImage = newImage
    )
}
