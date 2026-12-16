package com.example.androidbasicpostsapiproject.data.remote.model

import com.example.androidbasicpostsapiproject.core.constants.POSTS_RESPONSE_LIST_DTO
import com.example.androidbasicpostsapiproject.core.constants.POSTS_TOTAL_ITEMS_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_CONTENT_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_CREATED_AT_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_CREATOR_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_CREATOR_ID_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_CREATOR_NAME_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_ID_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_IMAGE_URL_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_RESPONSE_DATA_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_RESPONSE_MESSAGE_DTO
import com.example.androidbasicpostsapiproject.core.constants.POST_TITLE_DTO
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreatePostResponseDto(
    @SerialName(value = POST_RESPONSE_MESSAGE_DTO) val message: String? = null,
    @SerialName(value = POST_RESPONSE_DATA_DTO) val post: PostDto? = null
)

@Serializable
data class UpdatePostResponseDto(
    @SerialName(value = POST_RESPONSE_MESSAGE_DTO) val message: String? = null,
    @SerialName(value = POST_RESPONSE_DATA_DTO) val post: PostDto? = null
)

@Serializable
data class DeletePostResponseDto(
    @SerialName(value = POST_RESPONSE_MESSAGE_DTO) val message: String? = null
)

@Serializable
data class PostDetailResponseDto(
    @SerialName(value = POST_RESPONSE_MESSAGE_DTO) val message: String? = null,
    @SerialName(value = POST_RESPONSE_DATA_DTO) val post: PostDto? = null
)

@Serializable
data class PostsResponseDto(
    @SerialName(value = POSTS_RESPONSE_LIST_DTO) val posts: List<PostDto>? = null,
    @SerialName(value = POSTS_TOTAL_ITEMS_DTO) val totalItems: Int? = null
)

@Serializable
data class CreatorDto(
    @SerialName(value = POST_CREATOR_ID_DTO) val id: String? = null,
    @SerialName(value = POST_CREATOR_NAME_DTO) val name: String? = null
)

@Serializable
data class PostDto(
    @SerialName(value = POST_ID_DTO) val _id: String? = null,
    @SerialName(value = POST_TITLE_DTO) val title: String? = null,
    @SerialName(value = POST_CONTENT_DTO) val content: String? = null,
    @SerialName(value = POST_IMAGE_URL_DTO) val imageUrl: String? = null,
    @SerialName(value = POST_CREATOR_DTO) val creator: CreatorDto? = null,
    @SerialName(value = POST_CREATED_AT_DTO) val createdAt: String? = null
)
