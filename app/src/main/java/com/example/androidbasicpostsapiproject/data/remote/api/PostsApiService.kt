package com.example.androidbasicpostsapiproject.data.remote.api

import com.example.androidbasicpostsapiproject.core.constants.CREATE_POST_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.POST_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.POST_CONTENT_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_DETAIL_API_ENDPOINT
import com.example.androidbasicpostsapiproject.core.constants.POST_ID_PATH_PARAM
import com.example.androidbasicpostsapiproject.core.constants.POST_TITLE_DTO
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

/**
 * Retrofit contract defining the REST endpoints exposed by the local Node.js Posts backend.
 */
interface PostsApiService {
    @GET(POST_API_ENDPOINT)
    suspend fun getPosts(): Response<PostsResponseDto>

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
}
