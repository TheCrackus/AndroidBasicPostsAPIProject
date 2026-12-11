package com.example.androidbasicpostsapiproject.core.ui.state

import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.JSON_MEDIA_TYPE
import com.example.androidbasicpostsapiproject.core.constants.TIME_ERROR_MESSAGE
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.core.network.safeApiCall
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class BaseErrorMapperTest {

    @Test
    fun `toBaseError preserves structured title and clean non-JSON body`() {
        val networkError = NetworkResult.Error(
            code = 422,
            errorTitle = "$ERROR_HTTP_PREFIX 422",
            errorBody = "Validation failed!"
        )

        val baseError = networkError.toBaseError()

        assertEquals(UiText.DynamicString(value = "$ERROR_HTTP_PREFIX 422"), baseError.errorTitle)
        assertEquals(UiText.DynamicString(value = "Validation failed!"), baseError.errorBody)
    }

    @Test
    fun `toBaseError falls back to default localized title when clean body has blank title`() {
        val networkError = NetworkResult.Error(
            code = null,
            errorTitle = "   ",
            errorBody = "Unexpected server failure"
        )

        val baseError = networkError.toBaseError()

        assertEquals(
            UiText.StringResource(resId = R.string.default_error_title),
            baseError.errorTitle
        )
        assertEquals(UiText.DynamicString(value = "Unexpected server failure"), baseError.errorBody)
    }

    @Test
    fun `toBaseError hides raw JSON body and promotes parsed title to body`() {
        val networkError = NetworkResult.Error(
            code = 422,
            errorTitle = "No image provided!",
            errorBody = "{\"message\":\"No image provided!\"}"
        )

        val baseError = networkError.toBaseError()

        assertEquals(UiText.DynamicString(value = "$ERROR_HTTP_PREFIX 422"), baseError.errorTitle)
        assertEquals(UiText.DynamicString(value = "No image provided!"), baseError.errorBody)
    }

    @Test
    fun `toBaseError promotes network exception message to body with default localized title`() {
        val networkError = NetworkResult.Error(
            code = null,
            errorTitle = TIME_ERROR_MESSAGE,
            errorBody = null
        )

        val baseError = networkError.toBaseError()

        assertEquals(
            UiText.StringResource(resId = R.string.default_error_title),
            baseError.errorTitle
        )
        assertEquals(UiText.DynamicString(value = TIME_ERROR_MESSAGE), baseError.errorBody)
    }

    @Test
    fun `toBaseError avoids duplicating identical HTTP title in title and body`() {
        val networkError = NetworkResult.Error(
            code = 500,
            errorTitle = "$ERROR_HTTP_PREFIX 500",
            errorBody = null
        )

        val baseError = networkError.toBaseError()

        assertEquals(
            UiText.StringResource(resId = R.string.default_error_title),
            baseError.errorTitle
        )
        assertEquals(UiText.DynamicString(value = "$ERROR_HTTP_PREFIX 500"), baseError.errorBody)
    }

    @Test
    fun `BaseDialog defaults use localized UiText string resources and omit dismiss button`() {
        val dialog = BaseDialog(
            message = UiText.StringResource(resId = R.string.create_post_success_message)
        )

        assertEquals(
            UiText.StringResource(resId = R.string.default_notification_title),
            dialog.title
        )
        assertEquals(
            UiText.StringResource(resId = R.string.create_post_success_message),
            dialog.message
        )
        assertEquals(
            UiText.StringResource(resId = R.string.btn_accept),
            dialog.confirmButtonText
        )
        assertNull(dialog.dismissButtonText)
        assertEquals(BaseDialogType.INFO, dialog.type)
    }

    @Test
    fun `UiText StringResource compares resource id and format args structurally`() {
        val first = UiText.StringResource(
            resId = R.string.post_header_format,
            args = listOf("Edgar", "10/12/2026")
        )
        val second = UiText.StringResource(
            resId = R.string.post_header_format,
            args = listOf("Edgar", "10/12/2026")
        )

        assertEquals(first, second)
    }

    @Test
    fun `safeApiCall parses JSON error message without exposing raw JSON in errorBody`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)

        val result = safeApiCall<String>(dispatcher = dispatcher) {
            Response.error(
                422,
                "{\"message\":\"Validation failed!\"}".toResponseBody(
                    contentType = JSON_MEDIA_TYPE.toMediaType()
                )
            )
        }

        assertTrue(result is NetworkResult.Error)
        val error = result as NetworkResult.Error
        assertEquals(422, error.code)
        assertEquals("$ERROR_HTTP_PREFIX 422", error.errorTitle)
        assertEquals("Validation failed!", error.errorBody)
    }
}
