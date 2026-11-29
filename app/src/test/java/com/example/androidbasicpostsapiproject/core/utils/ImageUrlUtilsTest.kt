package com.example.androidbasicpostsapiproject.core.utils

import com.example.androidbasicpostsapiproject.core.constants.BASE_URL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageUrlUtilsTest {

    @Test
    fun `resolvePostImageUrl returns null when imageUrl is null or blank`() {
        assertNull(resolvePostImageUrl(imageUrl = null))
        assertNull(resolvePostImageUrl(imageUrl = ""))
        assertNull(resolvePostImageUrl(imageUrl = "   "))
    }

    @Test
    fun `resolvePostImageUrl resolves relative path against default baseUrl`() {
        val resolved = resolvePostImageUrl(imageUrl = "images/astronaut_toy.png")

        assertEquals("${BASE_URL}images/astronaut_toy.png", resolved)
    }

    @Test
    fun `resolvePostImageUrl normalizes duplicate slashes between baseUrl and path`() {
        val withLeadingSlash = resolvePostImageUrl(
            imageUrl = "/images/astronaut_toy.png",
            baseUrl = "http://10.0.2.2:8080/"
        )
        val withoutTrailingSlash = resolvePostImageUrl(
            imageUrl = "  images/astronaut_toy.png  ",
            baseUrl = "http://10.0.2.2:8080"
        )

        assertEquals("http://10.0.2.2:8080/images/astronaut_toy.png", withLeadingSlash)
        assertEquals("http://10.0.2.2:8080/images/astronaut_toy.png", withoutTrailingSlash)
    }

    @Test
    fun `resolvePostImageUrl preserves absolute http and https URLs`() {
        val httpUrl = resolvePostImageUrl(imageUrl = "http://cdn.example.com/pic.png")
        val httpsUrl = resolvePostImageUrl(imageUrl = "  HTTPS://cdn.example.com/pic.png  ")

        assertEquals("http://cdn.example.com/pic.png", httpUrl)
        assertEquals("HTTPS://cdn.example.com/pic.png", httpsUrl)
    }
}
