package com.example.androidbasicpostsapiproject.data.local

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_IMAGE_FILENAME_JPG
import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POST_IMAGE_FILENAME_PNG
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_EXT_JPEG
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_EXT_JPG
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_EXT_PNG
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_JPEG
import com.example.androidbasicpostsapiproject.core.constants.IMAGE_MIME_TYPE_PNG
import com.example.androidbasicpostsapiproject.core.constants.MAX_POST_IMAGE_SIZE_BYTES
import com.example.androidbasicpostsapiproject.core.constants.SUPPORTED_IMAGE_MIME_TYPES
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.domain.model.PostImageUpload
import com.example.androidbasicpostsapiproject.domain.model.SelectedImageMetadata
import com.example.androidbasicpostsapiproject.domain.repository.ImageContentReader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale

private const val STREAM_BUFFER_SIZE = 8 * 1024
private const val DEFAULT_SANITIZED_BASE_NAME = "post_image"
private const val UNDERSCORE_CHAR = '_'
private const val DOT_CHAR = '.'
private val UNSAFE_FILENAME_CHAR_REGEX = Regex(pattern = "[^A-Za-z0-9._-]")
private val CONSECUTIVE_UNDERSCORE_REGEX = Regex(pattern = "_+")
private val ALLOWED_IMAGE_EXTENSIONS = setOf(
    IMAGE_EXT_PNG,
    IMAGE_EXT_JPG,
    IMAGE_EXT_JPEG
)

/**
 * Android [ImageContentReader] implementation backed by [ContentResolver].
 *
 * Separates media access into two phases to avoid holding multi-megabyte byte arrays in UI state
 * while the user edits or cancels a form:
 * 1. [readMetadata]: Lightweight `OpenableColumns` query on [DispatcherProvider.io] that resolves
 *    display name, optional size, and MIME type so the UI can validate format/size immediately and
 *    let Coil 3 render a downsampled preview directly from the `content://` URI.
 * 2. [readImageUpload]: Re-validates metadata for freshness right before upload and streams the
 *    binary payload in bounded chunks up to [MAX_POST_IMAGE_SIZE_BYTES] to prevent OOM errors when
 *    providers omit `OpenableColumns.SIZE`.
 *
 * File names are sanitized to URL/ASCII-safe characters (`[A-Za-z0-9._-]`) because the Node.js
 * Multer backend derives persisted paths directly from `file.originalname`. All [CancellationException]
 * instances are rethrown to preserve structured concurrency.
 *
 * @param context Application [Context] providing access to [ContentResolver].
 * @param dispatchers Injectable [DispatcherProvider] controlling I/O execution context.
 */
class AndroidImageContentReader(
    private val context: Context,
    private val dispatchers: DispatcherProvider
) : ImageContentReader {

    override suspend fun readMetadata(uriString: String): SelectedImageMetadata? {
        return withContext(context = dispatchers.io) {
            try {
                readMetadataInternal(uriString = uriString)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    override suspend fun readImageUpload(uriString: String): PostImageUpload? {
        return withContext(context = dispatchers.io) {
            try {
                val metadata = readMetadataInternal(uriString = uriString) ?: return@withContext null
                val mimeType = metadata.mimeType
                    ?.takeIf { it in SUPPORTED_IMAGE_MIME_TYPES }
                    ?: return@withContext null

                if (metadata.sizeBytes != null && metadata.sizeBytes > MAX_POST_IMAGE_SIZE_BYTES) {
                    return@withContext null
                }

                val uri = uriString.toUri()
                val bytes = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    readBoundedBytes(inputStream = inputStream)
                } ?: return@withContext null

                if (bytes.isEmpty()) return@withContext null

                PostImageUpload(
                    bytes = bytes,
                    fileName = metadata.fileName,
                    mimeType = mimeType
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun readMetadataInternal(uriString: String): SelectedImageMetadata? {
        val trimmedUri = uriString.trim().takeIf { it.isNotEmpty() } ?: return null
        val uri = trimmedUri.toUri()

        val (rawDisplayName, sizeBytes) = queryDisplayNameAndSize(uri = uri)
        val rawNameForFallback = rawDisplayName ?: uri.lastPathSegment
        val resolvedMimeType = resolveMimeType(
            uri = uri,
            rawFileName = rawNameForFallback
        )
        val sanitizedFileName = sanitizeImageFileName(
            rawFileName = rawNameForFallback,
            mimeType = resolvedMimeType
        )

        return SelectedImageMetadata(
            uriString = trimmedUri,
            fileName = sanitizedFileName,
            mimeType = resolvedMimeType,
            sizeBytes = sizeBytes
        )
    }

    /**
     * Queries only [OpenableColumns.DISPLAY_NAME] and [OpenableColumns.SIZE] from [ContentResolver],
     * safely closing the cursor via `use` and ignoring missing, `null`, or negative size values
     * returned by cloud/virtual providers.
     */
    private fun queryDisplayNameAndSize(uri: Uri): Pair<String?, Long?> {
        val projection = arrayOf(
            OpenableColumns.DISPLAY_NAME,
            OpenableColumns.SIZE
        )

        var displayName: String? = null
        var sizeBytes: Long? = null

        context.contentResolver.query(
            uri,
            projection,
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                    displayName = cursor.getString(nameIndex)
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                }

                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    val rawSize = cursor.getLong(sizeIndex)
                    if (rawSize >= 0L) {
                        sizeBytes = rawSize
                    }
                }
            }
        }

        return displayName to sizeBytes
    }

    private fun resolveMimeType(
        uri: Uri,
        rawFileName: String?
    ): String? {
        return context.contentResolver.getType(uri)
            ?.trim()
            ?.lowercase(Locale.US)
            ?.takeIf { it.isNotEmpty() }
            ?: inferMimeTypeFromFileName(rawFileName = rawFileName)
    }
}

/**
 * Infers a supported lowercase image MIME type from the extension of [rawFileName] when
 * [ContentResolver.getType] returns `null`. Returns `null` for unsupported or missing extensions.
 */
internal fun inferMimeTypeFromFileName(rawFileName: String?): String? {
    val extension = rawFileName
        ?.substringAfterLast(delimiter = DOT_CHAR, missingDelimiterValue = "")
        ?.trim()
        ?.lowercase(Locale.US)
        ?.takeIf { it.isNotEmpty() }
        ?: return null

    return when (extension) {
        IMAGE_EXT_PNG -> IMAGE_MIME_TYPE_PNG
        IMAGE_EXT_JPG,
        IMAGE_EXT_JPEG -> IMAGE_MIME_TYPE_JPEG
        else -> null
    }
}

/**
 * Sanitizes a raw provider display name into an ASCII/URL-safe file name (`[A-Za-z0-9._-]`) with a
 * valid image extension (`.png`, `.jpg`, or `.jpeg`).
 *
 * Ensures Multer's `file.originalname`-based disk path cannot contain `#`, `?`, `%`, spaces, or
 * non-ASCII characters that would break subsequent HTTP image requests, and falls back to a
 * default file name when the provider supplies a blank name or extensionless numeric ID.
 */
internal fun sanitizeImageFileName(
    rawFileName: String?,
    mimeType: String?
): String {
    val fallbackExtension = if (mimeType == IMAGE_MIME_TYPE_PNG) {
        IMAGE_EXT_PNG
    } else {
        IMAGE_EXT_JPG
    }
    val defaultFileName = if (mimeType == IMAGE_MIME_TYPE_PNG) {
        DEFAULT_POST_IMAGE_FILENAME_PNG
    } else {
        DEFAULT_POST_IMAGE_FILENAME_JPG
    }

    val leafName = rawFileName
        ?.substringAfterLast(delimiter = '/')
        ?.substringAfterLast(delimiter = '\\')
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: return defaultFileName

    val dotIndex = leafName.lastIndexOf(char = DOT_CHAR)
    val rawBaseName: String
    val rawExtension: String?

    if (dotIndex > 0 && dotIndex < leafName.lastIndex) {
        rawBaseName = leafName.substring(startIndex = 0, endIndex = dotIndex)
        rawExtension = leafName.substring(startIndex = dotIndex + 1).lowercase(Locale.US)
    } else {
        rawBaseName = leafName
        rawExtension = null
    }

    val sanitizedBase = rawBaseName
        .replace(regex = UNSAFE_FILENAME_CHAR_REGEX, replacement = UNDERSCORE_CHAR.toString())
        .replace(regex = CONSECUTIVE_UNDERSCORE_REGEX, replacement = UNDERSCORE_CHAR.toString())
        .trim(UNDERSCORE_CHAR, DOT_CHAR)
        .ifEmpty { DEFAULT_SANITIZED_BASE_NAME }

    val resolvedExtension = rawExtension
        ?.takeIf { it in ALLOWED_IMAGE_EXTENSIONS }
        ?: fallbackExtension

    return "$sanitizedBase$DOT_CHAR$resolvedExtension"
}

/**
 * Streams [inputStream] in fixed 8 KB chunks and aborts immediately if total bytes exceed
 * [MAX_POST_IMAGE_SIZE_BYTES], returning `null` to prevent excessive heap allocation.
 */
private fun readBoundedBytes(
    inputStream: InputStream
): ByteArray? {
    val outputStream = ByteArrayOutputStream()
    val buffer = ByteArray(size = STREAM_BUFFER_SIZE)
    var totalRead = 0

    while (true) {
        val bytesRead = inputStream.read(buffer)
        if (bytesRead == -1) break

        totalRead += bytesRead
        if (totalRead > MAX_POST_IMAGE_SIZE_BYTES) {
            return null
        }

        outputStream.write(buffer, 0, bytesRead)
    }

    return outputStream.toByteArray()
}
