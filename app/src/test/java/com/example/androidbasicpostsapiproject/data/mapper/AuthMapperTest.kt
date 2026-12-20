package com.example.androidbasicpostsapiproject.data.mapper

import com.example.androidbasicpostsapiproject.data.remote.model.GetUserStatusResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdateUserStatusResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthMapperTest {

    @Test
    fun `GetUserStatusResponseDto toDomain trims status`() {
        val dto = GetUserStatusResponseDto(
            status = "  I am new!  "
        )

        val result = dto.toDomain()

        assertEquals("I am new!", result.status)
    }

    @Test
    fun `GetUserStatusResponseDto toDomain normalizes null and blank status to empty string`() {
        val nullResult = GetUserStatusResponseDto(status = null).toDomain()
        val blankResult = GetUserStatusResponseDto(status = "   ").toDomain()

        assertEquals("", nullResult.status)
        assertEquals("", blankResult.status)
    }

    @Test
    fun `UpdateUserStatusResponseDto toDomain trims message and status`() {
        val dto = UpdateUserStatusResponseDto(
            message = "  User updated.  ",
            status = "  Coding Android!  "
        )

        val result = dto.toDomain()

        assertEquals("User updated.", result.message)
        assertEquals("Coding Android!", result.status)
    }

    @Test
    fun `UpdateUserStatusResponseDto toDomain normalizes null and blank fields to empty strings`() {
        val nullResult = UpdateUserStatusResponseDto(
            message = null,
            status = null
        ).toDomain()
        val blankResult = UpdateUserStatusResponseDto(
            message = "   ",
            status = "   "
        ).toDomain()

        assertEquals("", nullResult.message)
        assertEquals("", nullResult.status)
        assertEquals("", blankResult.message)
        assertEquals("", blankResult.status)
    }

    @Test
    fun `LoginResponseDto toDomainOrNull maps trimmed token and userId`() {
        val dto = LoginResponseDto(
            token = "  jwt-token  ",
            userId = "  user-123  "
        )

        val session = dto.toDomainOrNull(expiresAtMillis = 9_999L)

        assertNotNull(session)
        assertEquals("jwt-token", session?.token)
        assertEquals("user-123", session?.userId)
        assertEquals(9_999L, session?.expiresAtMillis)
    }

    @Test
    fun `LoginResponseDto toDomainOrNull returns null when token or userId is blank or null`() {
        assertNull(LoginResponseDto(token = null, userId = "user-1").toDomainOrNull(expiresAtMillis = 1L))
        assertNull(LoginResponseDto(token = "   ", userId = "user-1").toDomainOrNull(expiresAtMillis = 1L))
        assertNull(LoginResponseDto(token = "jwt", userId = null).toDomainOrNull(expiresAtMillis = 1L))
        assertNull(LoginResponseDto(token = "jwt", userId = "   ").toDomainOrNull(expiresAtMillis = 1L))
    }

    @Test
    fun `SignupResponseDto toDomain trims fields and normalizes nulls to empty strings`() {
        val validResult = SignupResponseDto(
            message = "  User created!  ",
            userId = "  user-99  "
        ).toDomain()
        val emptyResult = SignupResponseDto(
            message = null,
            userId = null
        ).toDomain()

        assertEquals("User created!", validResult.message)
        assertEquals("user-99", validResult.userId)
        assertEquals("", emptyResult.message)
        assertEquals("", emptyResult.userId)
    }
}
