package com.example.androidbasicpostsapiproject.data.remote.datasource

import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.DeletePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdatePostResponseDto
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload

interface PostRemoteDataSource {
    suspend fun getPosts(
        page: Int = INITIAL_POSTS_PAGE
    ): NetworkResult<PostsResponseDto>

    suspend fun getPostById(
        postId: String
    ): NetworkResult<PostDetailResponseDto>

    suspend fun createPost(
        title: String,
        content: String,
        image: PostImageUpload
    ): NetworkResult<CreatePostResponseDto>

    suspend fun updatePost(
        postId: String,
        title: String,
        content: String,
        existingImageUrl: String?,
        newImage: PostImageUpload?
    ): NetworkResult<UpdatePostResponseDto>

    suspend fun deletePost(
        postId: String
    ): NetworkResult<DeletePostResponseDto>
}
