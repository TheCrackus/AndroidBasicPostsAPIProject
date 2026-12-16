package com.example.androidbasicpostsapiproject.data.mapper

import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_CONTENT
import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_TITLE
import com.example.androidbasicpostsapiproject.data.remote.model.CreatePostResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.CreatorDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdatePostResponseDto
import com.example.androidbasicpostsapiproject.domain.model.Creator
import com.example.androidbasicpostsapiproject.domain.model.PaginatedPosts
import com.example.androidbasicpostsapiproject.domain.model.Post

/**
 * Maps a network [CreatorDto] into a pure domain [Creator].
 *
 * Returns `null` when [CreatorDto.name] is missing or blank so the UI layer can provide a
 * localized fallback (e.g. `R.string.default_post_creator`). Trims [CreatorDto.id] and normalizes
 * missing identifiers to an empty string.
 */
fun CreatorDto.toDomain(): Creator? {
    val normalizedName = this.name?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val normalizedId = this.id?.trim().orEmpty()
    return Creator(
        id = normalizedId,
        name = normalizedName
    )
}

/**
 * Maps a network [PostDto] into a pure domain [Post].
 *
 * Normalization rules:
 * - Blank or missing `title` / `content` fall back to [DEFAULT_POST_TITLE] / [DEFAULT_POST_CONTENT].
 * - Missing or blank [CreatorDto] and `imageUrl` are normalized to `null` so the UI layer can
 *   provide localized fallbacks (e.g. `R.string.default_post_creator`) or hide optional media
 *   cleanly.
 */
fun PostDto.toDomain(): Post {
    return Post(
        id = this._id.orEmpty(),
        title = this.title?.takeIf { it.isNotBlank() } ?: DEFAULT_POST_TITLE,
        content = this.content?.takeIf { it.isNotBlank() } ?: DEFAULT_POST_CONTENT,
        imageUrl = this.imageUrl?.takeIf { it.isNotBlank() },
        creator = this.creator?.toDomain(),
        createdAt = this.createdAt.orEmpty()
    )
}

/** Maps a list of [PostDto] items to domain [Post] models. */
fun List<PostDto>.toDomain(): List<Post> = map { it.toDomain() }

/**
 * Maps a wrapped [PostsResponseDto] envelope to a domain [PaginatedPosts] model.
 *
 * When [PostsResponseDto.totalItems] is omitted by the backend, falls back to the size of the
 * mapped [posts] list, and clamps negative values to `0`.
 */
fun PostsResponseDto.toDomain(): PaginatedPosts {
    val mappedPosts = this.posts.orEmpty().toDomain()
    val normalizedTotalItems = (this.totalItems ?: mappedPosts.size).coerceAtLeast(minimumValue = 0)
    return PaginatedPosts(
        posts = mappedPosts,
        totalItems = normalizedTotalItems
    )
}

/**
 * Maps a wrapped [PostDetailResponseDto] envelope to a domain [Post], or returns `null` when
 * [PostDetailResponseDto.post] is absent so the repository can emit a structured error instead
 * of silently rendering an empty placeholder.
 */
fun PostDetailResponseDto.toDomainOrNull(): Post? = this.post?.toDomain()

/**
 * Maps a [CreatePostResponseDto]
 * envelope to a domain [Post] model.
 *
 * If the nested [CreatePostResponseDto.post]
 * is null, a placeholder [Post] with [DEFAULT_POST_TITLE] and [DEFAULT_POST_CONTENT] is returned.
 */
fun CreatePostResponseDto.toDomain(): Post {
    return this.post?.toDomain() ?: Post(
        id = BASE_EMPTY_STRING,
        title = DEFAULT_POST_TITLE,
        content = DEFAULT_POST_CONTENT,
        imageUrl = null,
        creator = null,
        createdAt = BASE_EMPTY_STRING
    )
}

/**
 * Maps an [UpdatePostResponseDto] envelope to a domain [Post] model.
 *
 * If the nested [UpdatePostResponseDto.post] is null, a placeholder [Post] with
 * [DEFAULT_POST_TITLE] and [DEFAULT_POST_CONTENT] is returned.
 */
fun UpdatePostResponseDto.toDomain(): Post {
    return this.post?.toDomain() ?: Post(
        id = BASE_EMPTY_STRING,
        title = DEFAULT_POST_TITLE,
        content = DEFAULT_POST_CONTENT,
        imageUrl = null,
        creator = null,
        createdAt = BASE_EMPTY_STRING
    )
}
