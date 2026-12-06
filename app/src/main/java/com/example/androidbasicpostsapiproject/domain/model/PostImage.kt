package com.example.androidbasicpostsapiproject.domain.model

/**
 * Lightweight metadata describing an image chosen by the user prior to loading its full binary
 * payload for upload.
 *
 * @property uriString String representation of the selected image URI.
 * @property fileName Sanitized file name ready for display and multipart form-data transmission.
 * @property mimeType Normalized lowercase MIME type (e.g. `"image/png"`, `"image/jpeg"`), or
 * `null` when it could not be determined.
 * @property sizeBytes File size in bytes when known from the underlying provider, or `null` when
 * unavailable.
 */
data class SelectedImageMetadata(
    val uriString: String,
    val fileName: String,
    val mimeType: String?,
    val sizeBytes: Long? = null
)

/**
 * Binary image payload ready to be uploaded alongside a post creation request.
 *
 * Overrides [equals] and [hashCode] using structural byte-array comparison because Kotlin data
 * classes default to reference equality on [ByteArray] properties.
 *
 * @property bytes Raw binary content of the image.
 * @property fileName Sanitized file name sent in the multipart `filename` header.
 * @property mimeType Validated MIME type (e.g. `"image/png"`, `"image/jpg"`, `"image/jpeg"`).
 */
data class PostImageUpload(
    val bytes: ByteArray,
    val fileName: String,
    val mimeType: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as PostImageUpload

        if (!bytes.contentEquals(other.bytes)) return false
        if (fileName != other.fileName) return false
        if (mimeType != other.mimeType) return false

        return true
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        return result
    }
}
