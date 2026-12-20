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

class UpdateUserStatusUseCaseTest {

    @Test
    fun `invoke delegates exact status to AuthRepository and emits loading then success`() =
        runTest {
            var capturedStatus: String? = null
            val expectedResult = UpdateUserStatusResult(
                message = "User updated.",
                status = "Working on Android"
            )
            val repository = FakeAuthRepository(
                onUpdateUserStatus = { status ->
                    capturedStatus = status
                    flow {
                        emit(value = NetworkResult.Loading)
                        emit(value = NetworkResult.Success(data = expectedResult))
                    }
                }
            )
            val useCase = UpdateUserStatusUseCase(authRepository = repository)

            val emissions = useCase(status = "Working on Android").toList()

            assertEquals("Working on Android", capturedStatus)
            assertEquals(2, emissions.size)
            assertTrue(emissions[0] is NetworkResult.Loading)
            assertEquals(NetworkResult.Success(data = expectedResult), emissions[1])
        }

    @Test
    fun `invoke transparently propagates repository error emissions`() = runTest {
        val expectedError = NetworkResult.Error(
            code = 422,
            errorTitle = "$ERROR_HTTP_PREFIX 422",
            errorBody = "Validation failed."
        )
        val repository = FakeAuthRepository(
            onUpdateUserStatus = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = expectedError)
                }
            }
        )
        val useCase = UpdateUserStatusUseCase(authRepository = repository)

        val emissions = useCase(status = "").toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
    }

    private class FakeAuthRepository(
        private val onUpdateUserStatus: (String) -> Flow<NetworkResult<UpdateUserStatusResult>>
    ) : AuthRepository {
        override fun login(
            email: String,
            password: String
        ): Flow<NetworkResult<UserSession>> = flow { emit(value = NetworkResult.Loading) }

        override fun signup(
            email: String,
            password: String,
            name: String
        ): Flow<NetworkResult<SignupResult>> = flow { emit(value = NetworkResult.Loading) }

        override fun getUserStatus(): Flow<NetworkResult<GetUserStatusResult>> =
            flow { emit(value = NetworkResult.Loading) }

        override fun updateUserStatus(status: String): Flow<NetworkResult<UpdateUserStatusResult>> =
            onUpdateUserStatus(status)
    }
}
