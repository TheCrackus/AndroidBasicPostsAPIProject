package com.example.androidbasicpostsapiproject.data.remote.datasource

import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload

interface PostRemoteDataSource {
    suspend fun getPosts(): NetworkResult<PostsResponseDto>

    suspend fun getPostById(
        postId: String
    ): NetworkResult<PostDetailResponseDto>

    suspend fun createPost(
        title: String,
        content: String,
        image: PostImageUpload
    ): NetworkResult<CreatePostResponseDto>
}
