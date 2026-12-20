package com.example.androidbasicpostsapiproject.domain.usecase

import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_UNAUTHORIZED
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

class GetUserStatusUseCaseTest {

    @Test
    fun `invoke delegates to AuthRepository and emits loading then success`() = runTest {
        var callCount = 0
        val expectedResult = GetUserStatusResult(status = "I am new!")
        val repository = FakeAuthRepository(
            onGetUserStatus = {
                callCount += 1
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = NetworkResult.Success(data = expectedResult))
                }
            }
        )
        val useCase = GetUserStatusUseCase(authRepository = repository)

        val emissions = useCase().toList()

        assertEquals(1, callCount)
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(NetworkResult.Success(data = expectedResult), emissions[1])
    }

    @Test
    fun `invoke transparently propagates repository error emissions`() = runTest {
        val expectedError = NetworkResult.Error(
            code = HTTP_STATUS_UNAUTHORIZED,
            errorTitle = "$ERROR_HTTP_PREFIX $HTTP_STATUS_UNAUTHORIZED",
            errorBody = "Not authenticated."
        )
        val repository = FakeAuthRepository(
            onGetUserStatus = {
                flow {
                    emit(value = NetworkResult.Loading)
                    emit(value = expectedError)
                }
            }
        )
        val useCase = GetUserStatusUseCase(authRepository = repository)

        val emissions = useCase().toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
    }

    private class FakeAuthRepository(
        private val onGetUserStatus: () -> Flow<NetworkResult<GetUserStatusResult>>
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
            onGetUserStatus()

        override fun updateUserStatus(status: String): Flow<NetworkResult<UpdateUserStatusResult>> =
            flow { emit(value = NetworkResult.Loading) }
    }
}
