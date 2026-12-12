package com.example.androidbasicpostsapiproject.data.remote.datasource

import com.example.androidbasicpostsapiproject.core.constants.POST_IMAGE_PART_NAME
import com.example.androidbasicpostsapiproject.core.constants.TEXT_PLAIN_MEDIA_TYPE
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.network.safeApiCall
import com.example.androidbasicpostsapiproject.data.remote.api.PostsApiService
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.DeletePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdatePostResponseDto
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Default [PostRemoteDataSource] implementation delegating HTTP execution to [PostsApiService]
 * through [safeApiCall] on [DispatcherProvider.io].
 *
 * For post creation, builds `text/plain` parts for `title`/`content` (populated into `req.body` by
 * Multer) and a binary [MultipartBody.Part] with field name [POST_IMAGE_PART_NAME] (`"image"`),
 * sanitized `filename` (`file.originalname`), and validated MIME type (`file.mimetype`).
 */
class PostRemoteDataSourceImpl(
    private val apiService: PostsApiService,
    private val dispatchers: DispatcherProvider,
    private val json: Json
) : PostRemoteDataSource {

    override suspend fun getPosts(page: Int): NetworkResult<PostsResponseDto> {
        return safeApiCall(
            dispatcher = dispatchers.io,
            json = json
        ) {
            apiService.getPosts(page = page)
        }
    }

    override suspend fun getPostById(
        postId: String
    ): NetworkResult<PostDetailResponseDto> {
        return safeApiCall(
            dispatcher = dispatchers.io,
            json = json
        ) {
            apiService.getPostById(postId = postId)
        }
    }

    override suspend fun createPost(
        title: String,
        content: String,
        image: PostImageUpload
    ): NetworkResult<CreatePostResponseDto> {
        val textMediaType = TEXT_PLAIN_MEDIA_TYPE.toMediaType()
        val titleRequestBody = title.toRequestBody(contentType = textMediaType)
        val contentRequestBody = content.toRequestBody(contentType = textMediaType)
        val imageRequestBody = image.bytes.toRequestBody(
            contentType = image.mimeType.toMediaType()
        )
        val imagePart = MultipartBody.Part.createFormData(
            name = POST_IMAGE_PART_NAME,
            filename = image.fileName,
            body = imageRequestBody
        )

        return safeApiCall(
            dispatcher = dispatchers.io,
            json = json
        ) {
            apiService.createPost(
                title = titleRequestBody,
                content = contentRequestBody,
                image = imagePart
            )
        }
    }

    override suspend fun updatePost(
        postId: String,
        title: String,
        content: String,
        existingImageUrl: String?,
        newImage: PostImageUpload?
    ): NetworkResult<UpdatePostResponseDto> {
        val textMediaType = TEXT_PLAIN_MEDIA_TYPE.toMediaType()
        val titleRequestBody = title.toRequestBody(contentType = textMediaType)
        val contentRequestBody = content.toRequestBody(contentType = textMediaType)

        val imagePart = newImage?.let { upload ->
            val imageRequestBody = upload.bytes.toRequestBody(
                contentType = upload.mimeType.toMediaType()
            )

            MultipartBody.Part.createFormData(
                name = POST_IMAGE_PART_NAME,
                filename = upload.fileName,
                body = imageRequestBody
            )
        }

        val imageUrlRequestBody = if (newImage == null) {
            existingImageUrl
                ?.takeIf { it.isNotBlank() }
                ?.toRequestBody(contentType = textMediaType)
        } else {
            null
        }

        return safeApiCall(
            dispatcher = dispatchers.io,
            json = json
        ) {
            apiService.updatePost(
                postId = postId,
                title = titleRequestBody,
                content = contentRequestBody,
                imageUrl = imageUrlRequestBody,
                image = imagePart
            )
        }
    }

    override suspend fun deletePost(
        postId: String
    ): NetworkResult<DeletePostResponseDto> {
        return safeApiCall(
            dispatcher = dispatchers.io,
            json = json
        ) {
            apiService.deletePost(postId = postId)
        }
    }
}
