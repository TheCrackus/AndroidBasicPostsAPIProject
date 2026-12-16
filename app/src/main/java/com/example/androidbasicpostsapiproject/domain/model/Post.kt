package com.example.androidbasicpostsapiproject.domain.model

import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING

/**
 * Pure domain representation of a post's author.
 *
 * @property id Unique server-assigned identifier of the author (`_id`), used to determine edit
 * and delete ownership in the UI. Defaults to [BASE_EMPTY_STRING] when omitted.
 * @property name Display name of the author.
 */
data class Creator(
    val id: String = BASE_EMPTY_STRING,
    val name: String
)

data class Post(
    val id: String,
    val title: String,
    val content: String,
    val imageUrl: String?,
    val creator: Creator?,
    val createdAt: String
)
