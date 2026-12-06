package com.example.androidbasicpostsapiproject.core.utils

import com.example.androidbasicpostsapiproject.core.constants.BASE_URL

private const val HTTP_SCHEME_PREFIX = "http://"
private const val HTTPS_SCHEME_PREFIX = "https://"
private const val URL_PATH_SEPARATOR = '/'
private const val WINDOWS_PATH_SEPARATOR = '\\'
private const val PERCENT_ESCAPE_PREFIX = '%'
private const val HEX_DIGITS = "0123456789ABCDEF"
private const val ALLOWED_PATH_SEGMENT_SYMBOLS = "-._~!$&'()*+,;=:@"

/**
 * Resolves a post's raw [imageUrl] into an absolute HTTP(S) URL ready for image loading.
 *
 * Resolution rules:
 * - Returns `null` when [imageUrl] is `null`, blank, or contains no non-empty path segments.
 * - Returns the trimmed [imageUrl] as-is when it already starts with `http://` or `https://`
 *   (case-insensitive).
 * - Normalizes Windows-style backslashes (`\`) to POSIX forward slashes (`/`), collapses duplicate
 *   separators, and joins relative paths (such as `"images/2026-12-03T19:20:00.000Z-photo.png"` or
 *   `"images\\my photo #1?.png"`) against [baseUrl].
 * - Applies RFC 3986 percent-encoding to unsafe characters inside each relative path segment
 *   (spaces, `#`, `?`, non-ASCII UTF-8 bytes, and standalone `%`) while preserving ISO timestamp
 *   colons (`:`) and already percent-encoded `%XX` sequences without double-encoding.
 *
 * @param imageUrl Raw image URL or relative server path returned by the backend.
 * @param baseUrl Base URL of the backend server (defaults to [BASE_URL]).
 * @return Fully qualified URL string, or `null` when [imageUrl] is absent or blank.
 */
fun resolvePostImageUrl(
    imageUrl: String?,
    baseUrl: String = BASE_URL
): String? {
    val trimmedUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null

    if (
        trimmedUrl.startsWith(prefix = HTTP_SCHEME_PREFIX, ignoreCase = true) ||
        trimmedUrl.startsWith(prefix = HTTPS_SCHEME_PREFIX, ignoreCase = true)
    ) {
        return trimmedUrl
    }

    val normalizedBase = baseUrl.trim().trimEnd(URL_PATH_SEPARATOR)
    val normalizedSegments = trimmedUrl
        .replace(oldChar = WINDOWS_PATH_SEPARATOR, newChar = URL_PATH_SEPARATOR)
        .split(URL_PATH_SEPARATOR)
        .filter { it.isNotEmpty() }

    if (normalizedSegments.isEmpty()) return null

    val encodedPath = normalizedSegments.joinToString(
        separator = URL_PATH_SEPARATOR.toString(),
        transform = ::encodePathSegment
    )

    return "$normalizedBase$URL_PATH_SEPARATOR$encodedPath"
}

private fun encodePathSegment(segment: String): String {
    val builder = StringBuilder(segment.length)
    var index = 0

    while (index < segment.length) {
        val currentChar = segment[index]

        if (
            currentChar == PERCENT_ESCAPE_PREFIX &&
            index + 2 < segment.length &&
            segment[index + 1].isHexDigit() &&
            segment[index + 2].isHexDigit()
        ) {
            builder.append(currentChar)
            builder.append(segment[index + 1])
            builder.append(segment[index + 2])
            index += 3
        } else if (currentChar.isUnencodedPathSegmentChar()) {
            builder.append(currentChar)
            index += 1
        } else {
            val codePoint = Character.codePointAt(segment, index)
            val charCount = Character.charCount(codePoint)
            val utf8Bytes = segment.substring(index, index + charCount).encodeToByteArray()

            for (byte in utf8Bytes) {
                val unsigned = byte.toInt() and 0xFF
                builder.append(PERCENT_ESCAPE_PREFIX)
                builder.append(HEX_DIGITS[unsigned ushr 4])
                builder.append(HEX_DIGITS[unsigned and 0x0F])
            }
            index += charCount
        }
    }

    return builder.toString()
}

private fun Char.isUnencodedPathSegmentChar(): Boolean {
    return this in 'A'..'Z' ||
        this in 'a'..'z' ||
        this in '0'..'9' ||
        this in ALLOWED_PATH_SEGMENT_SYMBOLS
}

private fun Char.isHexDigit(): Boolean {
    return this in '0'..'9' || this in 'A'..'F' || this in 'a'..'f'
}
