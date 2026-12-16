package com.example.androidbasicpostsapiproject.data.mapper

import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_CONTENT
import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_TITLE
import com.example.androidbasicpostsapiproject.data.remote.model.CreatorDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostsResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdatePostResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PostMapperTest {

    @Test
    fun `PostDetailResponseDto toDomainOrNull returns mapped post when post is present`() {
        val response = PostDetailResponseDto(
            message = "Post fetched!",
            post = PostDto(
                _id = "67490a1b2c3d4e5f6a7b8c9d",
                title = "Does that work?",
                content = "Post body",
                imageUrl = "images/astronaut_toy.png",
                creator = CreatorDto(name = "  Edgar CF  "),
                createdAt = "2026-11-28T20:15:00.000Z"
            )
        )

        val domainPost = response.toDomainOrNull()

        assertNotNull(domainPost)
        assertEquals("67490a1b2c3d4e5f6a7b8c9d", domainPost?.id)
        assertEquals("Does that work?", domainPost?.title)
        assertEquals("Post body", domainPost?.content)
        assertEquals("images/astronaut_toy.png", domainPost?.imageUrl)
        assertEquals("Edgar CF", domainPost?.creator?.name)
        assertEquals("2026-11-28T20:15:00.000Z", domainPost?.createdAt)
    }

    @Test
    fun `PostDetailResponseDto toDomainOrNull returns null when post is absent`() {
        val response = PostDetailResponseDto(
            message = "Post fetched!",
            post = null
        )

        assertNull(response.toDomainOrNull())
    }

    @Test
    fun `PostDto toDomain normalizes blank fields cleanly`() {
        val dto = PostDto(
            _id = null,
            title = "   ",
            content = "",
            imageUrl = "  ",
            creator = CreatorDto(name = "   "),
            createdAt = null
        )

        val domainPost = dto.toDomain()

        assertEquals("", domainPost.id)
        assertEquals(DEFAULT_POST_TITLE, domainPost.title)
        assertEquals(DEFAULT_POST_CONTENT, domainPost.content)
        assertNull(domainPost.imageUrl)
        assertNull(domainPost.creator)
        assertEquals("", domainPost.createdAt)
    }

    @Test
    fun `UpdatePostResponseDto toDomain returns mapped post when post is present`() {
        val response = UpdatePostResponseDto(
            message = "Post updated!",
            post = PostDto(
                _id = "67490a1b2c3d4e5f6a7b8c9d",
                title = "Updated Title",
                content = "Updated content body",
                imageUrl = "images/2026-12-06T02:05:57.263Z-22.jpg",
                creator = CreatorDto(name = "Edgar CF"),
                createdAt = "2026-12-06T02:05:57.263Z"
            )
        )

        val domainPost = response.toDomain()

        assertEquals("67490a1b2c3d4e5f6a7b8c9d", domainPost.id)
        assertEquals("Updated Title", domainPost.title)
        assertEquals("Updated content body", domainPost.content)
        assertEquals("images/2026-12-06T02:05:57.263Z-22.jpg", domainPost.imageUrl)
        assertEquals("Edgar CF", domainPost.creator?.name)
    }

    @Test
    fun `UpdatePostResponseDto toDomain returns default placeholder when post is absent`() {
        val response = UpdatePostResponseDto(
            message = "Post updated!",
            post = null
        )

        val domainPost = response.toDomain()

        assertEquals("", domainPost.id)
        assertEquals(DEFAULT_POST_TITLE, domainPost.title)
        assertEquals(DEFAULT_POST_CONTENT, domainPost.content)
        assertNull(domainPost.imageUrl)
        assertNull(domainPost.creator)
    }

    @Test
    fun `PostsResponseDto toDomain maps posts and server totalItems`() {
        val response = PostsResponseDto(
            posts = listOf(
                PostDto(
                    _id = "post-1",
                    title = "First",
                    content = "Body 1",
                    imageUrl = "images/1.png",
                    creator = CreatorDto(name = "Edgar"),
                    createdAt = "2026-12-11T10:00:00.000Z"
                ),
                PostDto(
                    _id = "post-2",
                    title = "Second",
                    content = "Body 2",
                    imageUrl = "images/2.png",
                    creator = CreatorDto(name = "Admin"),
                    createdAt = "2026-12-11T11:00:00.000Z"
                )
            ),
            totalItems = 5
        )

        val result = response.toDomain()

        assertEquals(2, result.posts.size)
        assertEquals("post-1", result.posts[0].id)
        assertEquals("post-2", result.posts[1].id)
        assertEquals(5, result.totalItems)
    }

    @Test
    fun `PostsResponseDto toDomain falls back to mapped posts size when totalItems is null and clamps negatives`() {
        val nullTotalResponse = PostsResponseDto(
            posts = listOf(
                PostDto(
                    _id = "post-1",
                    title = "Only Post",
                    content = "Body",
                    imageUrl = null,
                    creator = null,
                    createdAt = null
                )
            ),
            totalItems = null
        )
        val negativeTotalResponse = PostsResponseDto(
            posts = emptyList(),
            totalItems = -4
        )

        val nullTotalResult = nullTotalResponse.toDomain()
        val negativeTotalResult = negativeTotalResponse.toDomain()

        assertEquals(1, nullTotalResult.totalItems)
        assertEquals(0, negativeTotalResult.totalItems)
    }

    @Test
    fun `CreatorDto toDomain maps trimmed id and name`() {
        val dto = CreatorDto(
            id = "  u1  ",
            name = "  Edgar  "
        )

        val creator = dto.toDomain()

        assertNotNull(creator)
        assertEquals("u1", creator?.id)
        assertEquals("Edgar", creator?.name)
    }

    @Test
    fun `CreatorDto toDomain normalizes null id to empty string and returns null when name is blank`() {
        val missingIdCreator = CreatorDto(
            id = null,
            name = "Edgar"
        ).toDomain()
        val blankNameCreator = CreatorDto(
            id = "u1",
            name = "   "
        ).toDomain()
        val nullNameCreator = CreatorDto(
            id = "u1",
            name = null
        ).toDomain()

        assertNotNull(missingIdCreator)
        assertEquals("", missingIdCreator?.id)
        assertEquals("Edgar", missingIdCreator?.name)
        assertNull(blankNameCreator)
        assertNull(nullNameCreator)
    }
}
