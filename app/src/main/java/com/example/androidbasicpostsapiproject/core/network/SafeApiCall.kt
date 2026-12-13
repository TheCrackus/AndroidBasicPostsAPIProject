package com.example.androidbasicpostsapiproject.core.network

import com.example.androidbasicpostsapiproject.core.constants.API_ERROR_DATA_ERROR_KEY
import com.example.androidbasicpostsapiproject.core.constants.API_ERROR_DATA_MESSAGE_KEY
import com.example.androidbasicpostsapiproject.core.constants.API_ERROR_DATA_MSG_KEY
import com.example.androidbasicpostsapiproject.core.constants.API_ERROR_DATA_PARAM_KEY
import com.example.androidbasicpostsapiproject.core.constants.API_ERROR_DATA_PATH_KEY
import com.example.androidbasicpostsapiproject.core.constants.API_ERROR_DETAIL_BULLET_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.API_ERROR_GENERIC_INVALID_VALUE
import com.example.androidbasicpostsapiproject.core.constants.EMPTY_RESPONSE_ERROR_TITLE
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.NO_IDENTIFIED_ERROR_MESSAGE
import com.example.androidbasicpostsapiproject.core.constants.NO_SERVER_CONNECTION_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.TIME_ERROR_MESSAGE
import com.example.androidbasicpostsapiproject.core.constants.UNEXPECTED_ERROR_MESSAGE_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.VERIFY_NODE_JS_IS_RUNNING_ERROR_MESSAGE
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

private val defaultNetworkJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

/**
 * Executes a Retrofit suspend [apiCall] safely on [dispatcher] and maps the HTTP response or any
 * thrown exception into a [NetworkResult].
 *
 * Handles:
 * - Successful 2xx responses with a non-null body -> [NetworkResult.Success].
 * - Successful 2xx responses with a null body -> [NetworkResult.Error].
 * - Non-2xx HTTP responses -> parses [GenericApiErrorResponse] via [json], extracting both the
 *   top-level `message`/`error` and any structured validation details in `data` (e.g.
 *   `express-validator` arrays), placing the HTTP status prefix in `errorTitle` and the
 *   human-readable server message in `errorBody` without leaking raw JSON (`{...}` / `[...]`) to
 *   presentation layers.
 * - [SocketTimeoutException] and [IOException] -> descriptive [NetworkResult.Error].
 * - Structured concurrency -> rethrows [CancellationException] so parent scopes cancel cleanly.
 *
 * @param T Expected deserialized response body type.
 * @param dispatcher [CoroutineDispatcher] on which [apiCall] is executed (defaults to [Dispatchers.IO]).
 * @param json Configured [Json] instance used to parse backend error payloads.
 * @param apiCall Suspending lambda performing the Retrofit request.
 * @return [NetworkResult.Success] with the body or [NetworkResult.Error] describing the failure.
 */
suspend fun <T> safeApiCall(
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    json: Json = defaultNetworkJson,
    apiCall: suspend () -> Response<T>
): NetworkResult<T> {
    return withContext(dispatcher) {
        try {
            val response = apiCall()

            if (response.isSuccessful) {
                val body = response.body()

                if (body != null) {
                    NetworkResult.Success(data = body)
                } else {
                    NetworkResult.Error(
                        code = response.code(),
                        errorTitle = EMPTY_RESPONSE_ERROR_TITLE
                    )
                }
            } else {
                val rawError = response.errorBody()?.string()?.trim()?.takeIf { it.isNotEmpty() }

                val parsedMessage = try {
                    rawError?.let { payload ->
                        val parsed = json.decodeFromString<GenericApiErrorResponse>(payload)
                        composeErrorMessage(parsed = parsed)
                    }
                } catch (_: Exception) {
                    null
                }

                val httpErrorTitle = "$ERROR_HTTP_PREFIX ${response.code()}"

                if (parsedMessage != null) {
                    NetworkResult.Error(
                        code = response.code(),
                        errorTitle = httpErrorTitle,
                        errorBody = parsedMessage
                    )
                } else {
                    val sanitizedRawError = rawError?.takeUnless {
                        it.startsWith(prefix = "{") || it.startsWith(prefix = "[")
                    }

                    NetworkResult.Error(
                        code = response.code(),
                        errorTitle = response.message().ifBlank { httpErrorTitle },
                        errorBody = sanitizedRawError
                    )
                }
            }
        } catch (_: SocketTimeoutException) {
            NetworkResult.Error(
                errorTitle = TIME_ERROR_MESSAGE
            )
        } catch (e: IOException) {
            NetworkResult.Error(
                errorTitle = NO_SERVER_CONNECTION_PREFIX + " ${e.localizedMessage ?: VERIFY_NODE_JS_IS_RUNNING_ERROR_MESSAGE}"
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e

            NetworkResult.Error(
                errorTitle = UNEXPECTED_ERROR_MESSAGE_PREFIX + " ${e.localizedMessage ?: NO_IDENTIFIED_ERROR_MESSAGE}"
            )
        }
    }
}

/**
 * Composes a user-facing plain-text error message from a parsed [GenericApiErrorResponse],
 * combining the primary message with any extracted [GenericApiErrorResponse.data] details while
 * preserving strict backward compatibility when `data` is omitted or empty.
 */
private fun composeErrorMessage(parsed: GenericApiErrorResponse): String? {
    val baseMessage = (parsed.message ?: parsed.error)?.trim()?.takeIf { it.isNotEmpty() }
    val details = extractErrorDetails(data = parsed.data)
        .distinct()
        .filterNot { detail ->
            baseMessage != null && detail.equals(other = baseMessage, ignoreCase = true)
        }

    return when {
        details.isEmpty() -> baseMessage
        baseMessage != null -> {
            val formattedDetails = details.joinToString(separator = "\n") { detail ->
                "$API_ERROR_DETAIL_BULLET_PREFIX$detail"
            }
            "$baseMessage\n$formattedDetails"
        }

        details.size == 1 -> details.first()
        else -> details.joinToString(separator = "\n") { detail ->
            "$API_ERROR_DETAIL_BULLET_PREFIX$detail"
        }
    }
}

/**
 * Deterministically extracts readable error detail strings from a polymorphic JSON [data] payload
 * (arrays, objects, or primitive strings) without throwing or exposing raw JSON markup.
 */
private fun extractErrorDetails(data: JsonElement?): List<String> {
    return when (data) {
        null, is JsonNull -> emptyList()
        is JsonPrimitive -> {
            val text = data.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() }
            if (text != null) listOf(text) else emptyList()
        }

        is JsonObject -> {
            val detail = extractDetailFromJsonObject(jsonObject = data)
            if (detail != null) listOf(detail) else emptyList()
        }

        is JsonArray -> data.mapNotNull { element ->
            when (element) {
                is JsonObject -> extractDetailFromJsonObject(jsonObject = element)
                is JsonPrimitive -> element
                    .takeIf { it.isString }
                    ?.content
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }

                else -> null
            }
        }
    }
}

/**
 * Extracts a single readable detail message from a [JsonObject] by checking `msg`, `message`, and
 * `error` keys in priority order, prefixing with `path` (or `param`) when the message is the
 * generic `express-validator` `"Invalid value"` placeholder.
 */
private fun extractDetailFromJsonObject(jsonObject: JsonObject): String? {
    val message = jsonObject.extractNonEmptyString(key = API_ERROR_DATA_MSG_KEY)
        ?: jsonObject.extractNonEmptyString(key = API_ERROR_DATA_MESSAGE_KEY)
        ?: jsonObject.extractNonEmptyString(key = API_ERROR_DATA_ERROR_KEY)
        ?: return null

    val fieldPath = jsonObject.extractNonEmptyString(key = API_ERROR_DATA_PATH_KEY)
        ?: jsonObject.extractNonEmptyString(key = API_ERROR_DATA_PARAM_KEY)

    return if (
        fieldPath != null &&
        message.equals(other = API_ERROR_GENERIC_INVALID_VALUE, ignoreCase = true)
    ) {
        "$fieldPath: $message"
    } else {
        message
    }
}

private fun JsonObject.extractNonEmptyString(key: String): String? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    return primitive.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() }
}
