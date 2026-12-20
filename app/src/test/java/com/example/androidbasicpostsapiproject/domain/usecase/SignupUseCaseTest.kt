package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.domain.model.GetUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.model.UpdateUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignupUseCaseTest {

    @Test
    fun `invoke delegates exact credentials to AuthRepository and emits loading then success`() =
        runTest {
            var capturedEmail: String? = null
            var capturedPassword: String? = null
            var capturedName: String? = null
            val expectedResult = SignupResult(
                message = "User was created!",
                userId = "user-123"
            )
            val repository = FakeAuthRepository { email, password, name ->
                capturedEmail = email
                capturedPassword = password
                capturedName = name
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = expectedResult))
                }
            }
            val useCase = SignupUseCase(repository = repository)

            val emissions = useCase(
                email = "test@test.com",
                password = "secret",
                name = "Maximilian"
            ).toList()

            assertEquals("test@test.com", capturedEmail)
            assertEquals("secret", capturedPassword)
            assertEquals("Maximilian", capturedName)
            assertEquals(2, emissions.size)
            assertTrue(emissions[0] is NetworkResult.Loading)
            assertEquals(NetworkResult.Success(data = expectedResult), emissions[1])
        }

    @Test
    fun `invoke transparently propagates repository error emissions`() = runTest {
        val expectedError = NetworkResult.Error(
            code = 422,
            errorTitle = "$ERROR_HTTP_PREFIX 422",
            errorBody = "Validation failed!\n• Email address already exists!"
        )
        val repository = FakeAuthRepository { _, _, _ ->
            flow {
                emit(value = NetworkResult.Loading)
                emit(value = expectedError)
            }
        }
        val useCase = SignupUseCase(repository = repository)

        val emissions = useCase(
            email = "test@test.com",
            password = "secret",
            name = "Maximilian"
        ).toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
    }

    private class FakeAuthRepository(
        private val onSignup: (String, String, String) -> Flow<NetworkResult<SignupResult>>
    ) : AuthRepository {
        override fun login(
            email: String,
            password: String
        ): Flow<NetworkResult<UserSession>> = flow { emit(value = NetworkResult.Loading) }

        override fun signup(
            email: String,
            password: String,
            name: String
        ): Flow<NetworkResult<SignupResult>> = onSignup(email, password, name)

        override fun getUserStatus(): Flow<NetworkResult<GetUserStatusResult>> =
            flow { emit(value = NetworkResult.Loading) }

        override fun updateUserStatus(status: String): Flow<NetworkResult<UpdateUserStatusResult>> =
            flow { emit(value = NetworkResult.Loading) }
    }
}
