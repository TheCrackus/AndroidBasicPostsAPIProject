package com.example.androidbasicpostsapiproject.ui.create.state

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_PNG
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatePostStateTest {

    @Test
    fun `initial empty state disables submit and hides length errors`() {
        val state = CreatePostState()

        assertFalse(state.isTitleValid)
        assertFalse(state.isContentValid)
        assertFalse(state.isImageValid)
        assertFalse(state.showTitleLengthError)
        assertFalse(state.showContentLengthError)
        assertFalse(state.isSubmitEnabled)
    }

    @Test
    fun `title and content shorter than 5 trimmed chars show length error and disable submit`() {
        val state = CreatePostState(
            title = "  abc ",
            content = " 1234 ",
            selectedImageUri = "content://media/picker/1",
            selectedImageName = "photo.png",
            selectedImageMimeType = IMAGE_MIME_TYPE_PNG
        )

        assertFalse(state.isTitleValid)
        assertFalse(state.isContentValid)
        assertTrue(state.isImageValid)
        assertTrue(state.showTitleLengthError)
        assertTrue(state.showContentLengthError)
        assertFalse(state.isSubmitEnabled)
    }

    @Test
    fun `valid title content and image enable submit`() {
        val state = CreatePostState(
            title = "  Hello  ",
            content = "  World  ",
            selectedImageUri = "content://media/picker/1",
            selectedImageName = "photo.png",
            selectedImageMimeType = IMAGE_MIME_TYPE_PNG
        )

        assertTrue(state.isTitleValid)
        assertTrue(state.isContentValid)
        assertTrue(state.isImageValid)
        assertFalse(state.showTitleLengthError)
        assertFalse(state.showContentLengthError)
        assertTrue(state.isSubmitEnabled)
    }

    @Test
    fun `missing image or image error disables submit even with valid text`() {
        val withoutImage = CreatePostState(
            title = "Valid Title",
            content = "Valid Content"
        )
        val withImageError = CreatePostState(
            title = "Valid Title",
            content = "Valid Content",
            selectedImageUri = "content://media/picker/1",
            imageErrorRes = R.string.create_post_image_unsupported_format
        )

        assertFalse(withoutImage.isImageValid)
        assertFalse(withoutImage.isSubmitEnabled)
        assertFalse(withImageError.isImageValid)
        assertFalse(withImageError.isSubmitEnabled)
    }

    @Test
    fun `loading or reading image metadata disables submit even when form is valid`() {
        val loadingState = CreatePostState(
            baseData = BaseData(isLoading = true),
            title = "Valid Title",
            content = "Valid Content",
            selectedImageUri = "content://media/picker/1",
            selectedImageName = "photo.png",
            selectedImageMimeType = IMAGE_MIME_TYPE_PNG
        )
        val readingMetadataState = CreatePostState(
            title = "Valid Title",
            content = "Valid Content",
            selectedImageUri = "content://media/picker/1",
            selectedImageName = "photo.png",
            selectedImageMimeType = IMAGE_MIME_TYPE_PNG,
            isReadingImageMetadata = true
        )

        assertFalse(loadingState.isSubmitEnabled)
        assertFalse(readingMetadataState.isSubmitEnabled)
    }
}
