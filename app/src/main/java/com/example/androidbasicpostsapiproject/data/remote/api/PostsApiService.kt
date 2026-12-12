package com.example.androidbasicpostsapiproject.data.remote.api

import com.example.androidbasicpostsapiproject.core.constants.CREATE_POST_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.DELETE_POST_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.constants.POSTS_PAGE_QUERY_PARAM
import com.example.androidbasicpostsapiproject.core.constants.POST_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.POST_CONTENT_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_DETAIL_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.POST_ID_PATH_PARAM
import com.example.androidbasicpostsapiproject.core.constants.POST_IMAGE_URL_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_TITLE_DTO
import com.example.androidbasicpostsapiproject.core.constants.UPDATE_POST_API_ENDPOINT
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.DeletePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdatePostResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit contract defining the REST endpoints exposed by the local Node.js Posts backend.
 */
interface PostsApiService {
    @GET(POST_API_ENDPOINT)
    suspend fun getPosts(
        @Query(value = POSTS_PAGE_QUERY_PARAM) page: Int = INITIAL_POSTS_PAGE
    ): Response<PostsResponseDto>

    @GET(POST_DETAIL_API_ENDPOINT)
    suspend fun getPostById(
        @Path(value = POST_ID_PATH_PARAM) postId: String
    ): Response<PostDetailResponseDto>

    /**
     * Creates a new post using `multipart/form-data` as required by Multer (`single('image')`).
     *
     * Text parts use [RequestBody] (`text/plain`) instead of raw [String] so Retrofit's
     * `kotlinx.serialization` converter does not wrap values in literal JSON quotes. No manual
     * `Content-Type` header is set so OkHttp can generate the multipart boundary automatically.
     */
    @Multipart
    @POST(CREATE_POST_API_ENDPOINT)
    suspend fun createPost(
        @Part(value = POST_TITLE_DTO) title: RequestBody,
        @Part(value = POST_CONTENT_DTO) content: RequestBody,
        @Part image: MultipartBody.Part
    ): Response<CreatePostResponseDto>

    /**
     * Updates an existing post using `multipart/form-data`.
     *
     * Either [image] (when uploading a new binary file) or [imageUrl] (the raw relative server
     * path returned by the backend when preserving the existing image) must be provided while the
     * other remains `null` so Retrofit omits it. Sending an absolute URL in [imageUrl] would
     * mismatch the stored relative path on the server and trigger `clearImage` deletion on disk.
     */
    @Multipart
    @PUT(UPDATE_POST_API_ENDPOINT)
    suspend fun updatePost(
        @Path(value = POST_ID_PATH_PARAM) postId: String,
        @Part(value = POST_TITLE_DTO) title: RequestBody,
        @Part(value = POST_CONTENT_DTO) content: RequestBody,
        @Part(value = POST_IMAGE_URL_DTO) imageUrl: RequestBody? = null,
        @Part image: MultipartBody.Part? = null
    ): Response<UpdatePostResponseDto>

    /**
     * Deletes an existing post and removes its associated image file on the server.
     *
     * @param postId Unique identifier of the post to delete.
     * @return Retrofit [Response] containing [DeletePostResponseDto] on `200 OK`.
     */
    @DELETE(DELETE_POST_API_ENDPOINT)
    suspend fun deletePost(
        @Path(value = POST_ID_PATH_PARAM) postId: String
    ): Response<DeletePostResponseDto>
}
