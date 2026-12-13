package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.NO_SERVER_CONNECTION_PREFIX
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.remote.datasource.AuthRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.model.SignupRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryImplTest {

    @Test
    fun `signup emits loading then success with mapped SignupResult and trimmed request DTO`() =
        runTest {
            val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
            var capturedRequest: SignupRequestDto? = null
            val remoteDataSource = FakeAuthRemoteDataSource { request ->
                capturedRequest = request
                NetworkResult.Success(
                    data = SignupResponseDto(
                        message = "  User was created!  ",
                        userId = "  675c1234abcd  "
                    )
                )
            }
            val repository = AuthRepositoryImpl(
                remoteDataSource = remoteDataSource,
                dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
            )

            val emissions = repository.signup(
                email = "  test@test.com  ",
                password = "  secret123  ",
                name = "  Maximilian  "
            ).toList()

            assertEquals(
                SignupRequestDto(
                    email = "test@test.com",
                    password = "secret123",
                    name = "Maximilian"
                ),
                capturedRequest
            )
            assertEquals(2, emissions.size)
            assertTrue(emissions[0] is NetworkResult.Loading)
            assertEquals(
                NetworkResult.Success(
                    data = SignupResult(
                        message = "User was created!",
                        userId = "675c1234abcd"
                    )
                ),
                emissions[1]
            )
        }

    @Test
    fun `signup normalizes missing response fields to empty strings`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        val remoteDataSource = FakeAuthRemoteDataSource {
            NetworkResult.Success(
                data = SignupResponseDto(
                    message = null,
                    userId = null
                )
            )
        }
        val repository = AuthRepositoryImpl(
            remoteDataSource = remoteDataSource,
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val emissions = repository.signup(
            email = "test@test.com",
            password = "secret",
            name = "Max"
        ).toList()

        assertEquals(
            NetworkResult.Success(
                data = SignupResult(
                    message = "",
                    userId = ""
                )
            ),
            emissions[1]
        )
    }

    @Test
    fun `signup transparently propagates 422 validation error with data details`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        val expectedError = NetworkResult.Error(
            code = 422,
            errorTitle = "$ERROR_HTTP_PREFIX 422",
            errorBody = "Validation failed!\n• Email address already exists!"
        )
        val remoteDataSource = FakeAuthRemoteDataSource { expectedError }
        val repository = AuthRepositoryImpl(
            remoteDataSource = remoteDataSource,
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val emissions = repository.signup(
            email = "test@test.com",
            password = "secret",
            name = "Max"
        ).toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
    }

    @Test
    fun `signup transparently propagates server 500 and network errors`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        val serverError = NetworkResult.Error(
            code = 500,
            errorTitle = "$ERROR_HTTP_PREFIX 500",
            errorBody = "Database error"
        )
        val networkError = NetworkResult.Error(
            code = null,
            errorTitle = "$NO_SERVER_CONNECTION_PREFIX Failed to connect",
            errorBody = null
        )

        val serverRepo = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource { serverError },
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )
        val networkRepo = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource { networkError },
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val serverEmissions = serverRepo.signup("a@b.com", "secret", "Max").toList()
        val networkEmissions = networkRepo.signup("a@b.com", "secret", "Max").toList()

        assertTrue(serverEmissions[0] is NetworkResult.Loading)
        assertEquals(serverError, serverEmissions[1])
        assertTrue(networkEmissions[0] is NetworkResult.Loading)
        assertEquals(networkError, networkEmissions[1])
    }

    private class FakeAuthRemoteDataSource(
        private val onSignup: suspend (SignupRequestDto) -> NetworkResult<SignupResponseDto>
    ) : AuthRemoteDataSource {
        override suspend fun signup(request: SignupRequestDto): NetworkResult<SignupResponseDto> {
            return onSignup(request)
        }
    }

    private class TestDispatcherProvider(
        dispatcher: CoroutineDispatcher
    ) : DispatcherProvider {
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
        override val main: CoroutineDispatcher = dispatcher
    }
}
