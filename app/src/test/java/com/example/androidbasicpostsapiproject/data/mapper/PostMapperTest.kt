package com.example.androidbasicpostsapiproject.data.mapper

import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_CONTENT
import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_TITLE
import com.example.androidbasicpostsapiproject.data.remote.model.CreatorDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDetailResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.PostDto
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
}
