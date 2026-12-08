package com.example.androidbasicpostsapiproject.ui.create.state

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.BASE_URL
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_PNG
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatePostStateTest {

    @Test
    fun `initial empty state disables submit and hides length errors`() {
        val state = CreatePostState()

        assertFalse(state.isEditMode)
        assertTrue(state.hasChanges)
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

    @Test
    fun `edit mode detects isEditMode treats existingImageUrl as valid and disables submit without changes`() {
        val state = CreatePostState(
            editingPostId = "post-123",
            title = "Original Title",
            content = "Original Content",
            initialTitle = "Original Title",
            initialContent = "Original Content",
            existingImageUrl = "images/2026-12-06T02:05:57.263Z-22.jpg"
        )

        assertTrue(state.isEditMode)
        assertTrue(state.isImageValid)
        assertFalse(state.hasChanges)
        assertFalse(state.isSubmitEnabled)
        assertEquals(
            "${BASE_URL.trimEnd('/')}/images/2026-12-06T02:05:57.263Z-22.jpg",
            state.displayedImageModel
        )
        assertEquals("2026-12-06T02:05:57.263Z-22.jpg", state.displayedImageName)
    }

    @Test
    fun `edit mode hasChanges ignores leading and trailing whitespace differences and keeps submit disabled`() {
        val unchangedState = CreatePostState(
            editingPostId = "post-123",
            title = "  Original Title  ",
            content = "  Original Content  ",
            initialTitle = "Original Title",
            initialContent = "Original Content",
            existingImageUrl = "images/22.jpg"
        )

        assertFalse(unchangedState.hasChanges)
        assertFalse(unchangedState.isSubmitEnabled)
    }

    @Test
    fun `edit mode enables submit when title content or image changes`() {
        val baseEditState = CreatePostState(
            editingPostId = "post-123",
            title = "Original Title",
            content = "Original Content",
            initialTitle = "Original Title",
            initialContent = "Original Content",
            existingImageUrl = "images/22.jpg"
        )

        val titleChanged = baseEditState.copy(title = "Updated Title")
        val contentChanged = baseEditState.copy(content = "Updated Content")
        val imageChanged = baseEditState.copy(
            selectedImageUri = "content://media/picker/99",
            selectedImageName = "new_photo.png"
        )

        assertTrue(titleChanged.hasChanges)
        assertTrue(titleChanged.isSubmitEnabled)
        assertTrue(contentChanged.hasChanges)
        assertTrue(contentChanged.isSubmitEnabled)
        assertTrue(imageChanged.hasChanges)
        assertTrue(imageChanged.isSubmitEnabled)
    }

    @Test
    fun `displayedImageModel and displayedImageName prefer newly selected image over existingImageUrl`() {
        val state = CreatePostState(
            editingPostId = "post-123",
            existingImageUrl = "images\\windows_old_photo.jpg",
            selectedImageUri = "content://media/picker/99",
            selectedImageName = "new_photo.png"
        )

        assertEquals("content://media/picker/99", state.displayedImageModel)
        assertEquals("new_photo.png", state.displayedImageName)

        val fallbackState = state.copy(
            selectedImageUri = null,
            selectedImageName = null
        )
        assertEquals(
            "${BASE_URL.trimEnd('/')}/images/windows_old_photo.jpg",
            fallbackState.displayedImageModel
        )
        assertEquals("windows_old_photo.jpg", fallbackState.displayedImageName)
    }

    @Test
    fun `edit mode disables submit on image error initial loading or load error`() {
        val validEditState = CreatePostState(
            editingPostId = "post-123",
            title = "Updated Title",
            content = "Original Content",
            initialTitle = "Original Title",
            initialContent = "Original Content",
            existingImageUrl = "images/22.jpg"
        )

        val withImageError = validEditState.copy(
            imageErrorRes = R.string.create_post_image_unsupported_format
        )
        val loadingInitial = validEditState.copy(isLoadingInitialPost = true)
        val withLoadError = validEditState.copy(hasLoadError = true)

        assertTrue(validEditState.isSubmitEnabled)
        assertFalse(withImageError.isImageValid)
        assertFalse(withImageError.isSubmitEnabled)
        assertFalse(loadingInitial.isSubmitEnabled)
        assertFalse(withLoadError.isSubmitEnabled)
        assertNull(CreatePostState(editingPostId = "   ").displayedImageName)
    }
}
