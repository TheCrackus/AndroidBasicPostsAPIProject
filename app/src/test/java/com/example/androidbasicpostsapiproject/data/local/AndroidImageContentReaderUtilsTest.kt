package com.example.androidbasicpostsapiproject.data.local

import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_IMAGE_FILENAME_JPG
import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_IMAGE_FILENAME_PNG
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_JPEG
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_PNG
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AndroidImageContentReaderUtilsTest {

    @Test
    fun `sanitizeImageFileName strips unsafe URL and non-ASCII characters while preserving valid extension`() {
        val sanitized = sanitizeImageFileName(
            rawFileName = "my photo #1? niño%.PNG",
            mimeType = IMAGE_MIME_TYPE_PNG
        )

        assertEquals("my_photo_1_ni_o.png", sanitized)
    }

    @Test
    fun `sanitizeImageFileName falls back to default filename when raw name is null or blank`() {
        assertEquals(
            DEFAULT_POST_IMAGE_FILENAME_PNG,
            sanitizeImageFileName(rawFileName = null, mimeType = IMAGE_MIME_TYPE_PNG)
        )
        assertEquals(
            DEFAULT_POST_IMAGE_FILENAME_JPG,
            sanitizeImageFileName(rawFileName = "   ", mimeType = IMAGE_MIME_TYPE_JPEG)
        )
    }

    @Test
    fun `inferMimeTypeFromFileName resolves supported extensions and returns null for unsupported ones`() {
        assertEquals(IMAGE_MIME_TYPE_PNG, inferMimeTypeFromFileName(rawFileName = "cover.PNG"))
        assertEquals(IMAGE_MIME_TYPE_JPEG, inferMimeTypeFromFileName(rawFileName = "photo.jpg"))
        assertEquals(IMAGE_MIME_TYPE_JPEG, inferMimeTypeFromFileName(rawFileName = "photo.jpeg"))
        assertNull(inferMimeTypeFromFileName(rawFileName = "animation.webp"))
        assertNull(inferMimeTypeFromFileName(rawFileName = "no_extension"))
    }

    @Test
    fun `PostImageUpload compares byte arrays structurally`() {
        val first = PostImageUpload(
            bytes = byteArrayOf(1, 2, 3),
            fileName = "photo.png",
            mimeType = IMAGE_MIME_TYPE_PNG
        )
        val equalCopy = PostImageUpload(
            bytes = byteArrayOf(1, 2, 3),
            fileName = "photo.png",
            mimeType = IMAGE_MIME_TYPE_PNG
        )
        val differentBytes = PostImageUpload(
            bytes = byteArrayOf(1, 2, 4),
            fileName = "photo.png",
            mimeType = IMAGE_MIME_TYPE_PNG
        )

        assertEquals(first, equalCopy)
        assertEquals(first.hashCode(), equalCopy.hashCode())
        assertNotEquals(first, differentBytes)
    }
}
