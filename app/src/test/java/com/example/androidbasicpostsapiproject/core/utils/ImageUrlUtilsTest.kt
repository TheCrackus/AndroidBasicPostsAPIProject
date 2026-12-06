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
        assertNull(resolvePostImageUrl(imageUrl = "///"))
        assertNull(resolvePostImageUrl(imageUrl = "\\\\\\"))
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
        val withDuplicateInnerSlashes = resolvePostImageUrl(
            imageUrl = "images//sub///astronaut_toy.png",
            baseUrl = "http://10.0.2.2:8080/"
        )

        assertEquals("http://10.0.2.2:8080/images/astronaut_toy.png", withLeadingSlash)
        assertEquals("http://10.0.2.2:8080/images/astronaut_toy.png", withoutTrailingSlash)
        assertEquals("http://10.0.2.2:8080/images/sub/astronaut_toy.png", withDuplicateInnerSlashes)
    }

    @Test
    fun `resolvePostImageUrl normalizes Windows backslashes and preserves ISO timestamp colons`() {
        val resolved = resolvePostImageUrl(
            imageUrl = "images\\2026-12-03T19:20:00.000Z-astronaut_toy.png",
            baseUrl = "http://10.0.2.2:8080/"
        )

        assertEquals(
            "http://10.0.2.2:8080/images/2026-12-03T19:20:00.000Z-astronaut_toy.png",
            resolved
        )
    }

    @Test
    fun `resolvePostImageUrl encodes spaces hash question mark and non-ASCII characters safely`() {
        val resolved = resolvePostImageUrl(
            imageUrl = "images/2026-12-03T19:20:00.000Z-my photo #1?.png",
            baseUrl = "http://10.0.2.2:8080/"
        )
        val resolvedNonAscii = resolvePostImageUrl(
            imageUrl = "images/foto_niño.png",
            baseUrl = "http://10.0.2.2:8080/"
        )

        assertEquals(
            "http://10.0.2.2:8080/images/2026-12-03T19:20:00.000Z-my%20photo%20%231%3F.png",
            resolved
        )
        assertEquals(
            "http://10.0.2.2:8080/images/foto_ni%C3%B1o.png",
            resolvedNonAscii
        )
    }

    @Test
    fun `resolvePostImageUrl does not double encode already percent-escaped segments`() {
        val alreadyEncoded = resolvePostImageUrl(
            imageUrl = "images/my%20photo%231.png",
            baseUrl = "http://10.0.2.2:8080/"
        )
        val literalPercent = resolvePostImageUrl(
            imageUrl = "images/100%_photo.png",
            baseUrl = "http://10.0.2.2:8080/"
        )

        assertEquals("http://10.0.2.2:8080/images/my%20photo%231.png", alreadyEncoded)
        assertEquals("http://10.0.2.2:8080/images/100%25_photo.png", literalPercent)
    }

    @Test
    fun `resolvePostImageUrl preserves absolute http and https URLs`() {
        val httpUrl = resolvePostImageUrl(imageUrl = "http://cdn.example.com/pic.png")
        val httpsUrl = resolvePostImageUrl(imageUrl = "  HTTPS://cdn.example.com/pic.png  ")

        assertEquals("http://cdn.example.com/pic.png", httpUrl)
        assertEquals("HTTPS://cdn.example.com/pic.png", httpsUrl)
    }
}
