package com.example.androidbasicpostsapiproject.core.utils

import com.example.androidbasicpostsapiproject.core.constants.BASE_URL

private const val HTTP_SCHEME_PREFIX = "http://"
private const val HTTPS_SCHEME_PREFIX = "https://"
private const val URL_PATH_SEPARATOR = '/'

/**
 * Resolves a post's raw [imageUrl] into an absolute HTTP(S) URL ready for image loading.
 *
 * Resolution rules:
 * - Returns `null` when [imageUrl] is `null` or blank.
 * - Returns the trimmed [imageUrl] as-is when it already starts with `http://` or `https://`
 *   (case-insensitive).
 * - Joins relative paths (such as `"images/astronaut_toy.png"` or `"/images/astronaut_toy.png"`)
 *   against [baseUrl], normalizing leading and trailing slashes so duplicate separators never
 *   occur.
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
    val normalizedPath = trimmedUrl.trimStart(URL_PATH_SEPARATOR)

    return "$normalizedBase$URL_PATH_SEPARATOR$normalizedPath"
}
