package com.example.androidbasicpostsapiproject.domain.repository

import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.model.SelectedImageMetadata

/**
 * Pure domain contract for resolving image metadata and reading image bytes from a platform URI
 * string without coupling the domain or presentation layers to Android SDK classes.
 */
interface ImageContentReader {

    /**
     * Resolves lightweight metadata (sanitized display file name, normalized MIME type, and
     * optional size in bytes) for the media item referenced by [uriString].
     *
     * @param uriString String representation of the selected media URI.
     * @return [SelectedImageMetadata] when the URI can be inspected, or `null` if it cannot be
     * accessed.
     */
    suspend fun readMetadata(uriString: String): SelectedImageMetadata?

    /**
     * Reads the binary content and validated metadata needed to upload the image referenced by
     * [uriString].
     *
     * @param uriString String representation of the selected media URI.
     * @return [PostImageUpload] ready for multipart transmission, or `null` if the stream fails,
     * is empty, has an unsupported MIME type, or exceeds the allowed file size limit.
     */
    suspend fun readImageUpload(uriString: String): PostImageUpload?
}
