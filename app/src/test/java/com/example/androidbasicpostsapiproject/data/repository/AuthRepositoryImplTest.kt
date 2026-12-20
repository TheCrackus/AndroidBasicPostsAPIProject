package com.example.androidbasicpostsapiproject.data.repository

import com.example.androidbasicpostsapiproject.core.constants.EMPTY_RESPONSE_ERROR_TITLE
import com.example.androidbasicpostsapiproject.core.constants.ERROR_HTTP_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.HTTP_STATUS_UNAUTHORIZED
import com.example.androidbasicpostsapiproject.core.constants.NO_SERVER_CONNECTION_PREFIX
import com.example.androidbasicpostsapiproject.core.constants.SESSION_DURATION_MILLIS
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.core.network.NetworkResult
import com.example.androidbasicpostsapiproject.data.remote.datasource.AuthRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.model.GetUserStatusResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.LoginResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.SignupResponseDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdateUserStatusRequestDto
import com.example.androidbasicpostsapiproject.data.remote.model.UpdateUserStatusResponseDto
import com.example.androidbasicpostsapiproject.domain.model.GetUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.SignupResult
import com.example.androidbasicpostsapiproject.domain.model.UpdateUserStatusResult
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import com.example.androidbasicpostsapiproject.domain.repository.SessionRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryImplTest {

    @Test
    fun `login emits loading then success, trims credentials, and persists 1h UserSession`() =
        runTest {
            val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
            val fixedNow = 1_700_000_000_000L
            var capturedRequest: LoginRequestDto? = null
            val sessionRepository = FakeSessionRepository()
            val remoteDataSource = FakeAuthRemoteDataSource(
                onLogin = { request ->
                    capturedRequest = request
                    NetworkResult.Success(
                        data = LoginResponseDto(
                            token = "  jwt-token-123  ",
                            userId = "  user-42  "
                        )
                    )
                }
            )
            val repository = AuthRepositoryImpl(
                remoteDataSource = remoteDataSource,
                sessionRepository = sessionRepository,
                dispatchers = TestDispatcherProvider(dispatcher = testDispatcher),
                timeProvider = { fixedNow }
            )

            val emissions = repository.login(
                email = "  edgar@test.com  ",
                password = "  secret123  "
            ).toList()

            val expectedSession = UserSession(
                token = "jwt-token-123",
                userId = "user-42",
                expiresAtMillis = fixedNow + SESSION_DURATION_MILLIS
            )

            assertEquals(
                LoginRequestDto(
                    email = "edgar@test.com",
                    password = "secret123"
                ),
                capturedRequest
            )
            assertEquals(2, emissions.size)
            assertTrue(emissions[0] is NetworkResult.Loading)
            assertEquals(NetworkResult.Success(data = expectedSession), emissions[1])
            assertEquals(expectedSession, sessionRepository.savedSession)
        }

    @Test
    fun `login propagates 401 credential error without persisting any session`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        val expectedError = NetworkResult.Error(
            code = HTTP_STATUS_UNAUTHORIZED,
            errorTitle = "$ERROR_HTTP_PREFIX $HTTP_STATUS_UNAUTHORIZED",
            errorBody = "Password does not match!"
        )
        val sessionRepository = FakeSessionRepository()
        val repository = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource(onLogin = { expectedError }),
            sessionRepository = sessionRepository,
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val emissions = repository.login(
            email = "edgar@test.com",
            password = "wrong"
        ).toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(expectedError, emissions[1])
        assertNull(sessionRepository.savedSession)
    }

    @Test
    fun `login emits empty response error without saving when token or userId is missing or blank`() =
        runTest {
            val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
            val missingTokenSessionRepo = FakeSessionRepository()
            val missingTokenRepo = AuthRepositoryImpl(
                remoteDataSource = FakeAuthRemoteDataSource(
                    onLogin = {
                        NetworkResult.Success(
                            data = LoginResponseDto(
                                token = "   ",
                                userId = "user-1"
                            )
                        )
                    }
                ),
                sessionRepository = missingTokenSessionRepo,
                dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
            )

            val missingUserIdSessionRepo = FakeSessionRepository()
            val missingUserIdRepo = AuthRepositoryImpl(
                remoteDataSource = FakeAuthRemoteDataSource(
                    onLogin = {
                        NetworkResult.Success(
                            data = LoginResponseDto(
                                token = "jwt-123",
                                userId = null
                            )
                        )
                    }
                ),
                sessionRepository = missingUserIdSessionRepo,
                dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
            )

            val missingTokenEmissions = missingTokenRepo.login("a@b.com", "secret").toList()
            val missingUserIdEmissions = missingUserIdRepo.login("a@b.com", "secret").toList()

            assertTrue(missingTokenEmissions[0] is NetworkResult.Loading)
            assertEquals(
                NetworkResult.Error(errorTitle = EMPTY_RESPONSE_ERROR_TITLE),
                missingTokenEmissions[1]
            )
            assertNull(missingTokenSessionRepo.savedSession)

            assertTrue(missingUserIdEmissions[0] is NetworkResult.Loading)
            assertEquals(
                NetworkResult.Error(errorTitle = EMPTY_RESPONSE_ERROR_TITLE),
                missingUserIdEmissions[1]
            )
            assertNull(missingUserIdSessionRepo.savedSession)
        }

    @Test
    fun `signup emits loading then success with mapped SignupResult and trimmed request DTO`() =
        runTest {
            val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
            var capturedRequest: SignupRequestDto? = null
            val remoteDataSource = FakeAuthRemoteDataSource(
                onSignup = { request ->
                    capturedRequest = request
                    NetworkResult.Success(
                        data = SignupResponseDto(
                            message = "  User was created!  ",
                            userId = "  675c1234abcd  "
                        )
                    )
                }
            )
            val repository = AuthRepositoryImpl(
                remoteDataSource = remoteDataSource,
                sessionRepository = FakeSessionRepository(),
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
        val remoteDataSource = FakeAuthRemoteDataSource(
            onSignup = {
                NetworkResult.Success(
                    data = SignupResponseDto(
                        message = null,
                        userId = null
                    )
                )
            }
        )
        val repository = AuthRepositoryImpl(
            remoteDataSource = remoteDataSource,
            sessionRepository = FakeSessionRepository(),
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
        val remoteDataSource = FakeAuthRemoteDataSource(onSignup = { expectedError })
        val repository = AuthRepositoryImpl(
            remoteDataSource = remoteDataSource,
            sessionRepository = FakeSessionRepository(),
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
            remoteDataSource = FakeAuthRemoteDataSource(onSignup = { serverError }),
            sessionRepository = FakeSessionRepository(),
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )
        val networkRepo = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource(onSignup = { networkError }),
            sessionRepository = FakeSessionRepository(),
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val serverEmissions = serverRepo.signup("a@b.com", "secret", "Max").toList()
        val networkEmissions = networkRepo.signup("a@b.com", "secret", "Max").toList()

        assertTrue(serverEmissions[0] is NetworkResult.Loading)
        assertEquals(serverError, serverEmissions[1])
        assertTrue(networkEmissions[0] is NetworkResult.Loading)
        assertEquals(networkError, networkEmissions[1])
    }

    @Test
    fun `getUserStatus emits loading then success with trimmed GetUserStatusResult`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        val remoteDataSource = FakeAuthRemoteDataSource(
            onGetUserStatus = {
                NetworkResult.Success(
                    data = GetUserStatusResponseDto(
                        status = "  I am new!  "
                    )
                )
            }
        )
        val repository = AuthRepositoryImpl(
            remoteDataSource = remoteDataSource,
            sessionRepository = FakeSessionRepository(),
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val emissions = repository.getUserStatus().toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(
            NetworkResult.Success(
                data = GetUserStatusResult(status = "I am new!")
            ),
            emissions[1]
        )
    }

    @Test
    fun `getUserStatus normalizes null response status to empty string`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        val repository = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource(
                onGetUserStatus = {
                    NetworkResult.Success(
                        data = GetUserStatusResponseDto(status = null)
                    )
                }
            ),
            sessionRepository = FakeSessionRepository(),
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val emissions = repository.getUserStatus().toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(
            NetworkResult.Success(data = GetUserStatusResult(status = "")),
            emissions[1]
        )
    }

    @Test
    fun `getUserStatus transparently propagates HTTP and network errors`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        val unauthorizedError = NetworkResult.Error(
            code = HTTP_STATUS_UNAUTHORIZED,
            errorTitle = "$ERROR_HTTP_PREFIX $HTTP_STATUS_UNAUTHORIZED",
            errorBody = "Not authenticated."
        )
        val networkError = NetworkResult.Error(
            code = null,
            errorTitle = "$NO_SERVER_CONNECTION_PREFIX Failed to connect",
            errorBody = null
        )

        val unauthorizedRepo = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource(onGetUserStatus = { unauthorizedError }),
            sessionRepository = FakeSessionRepository(),
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )
        val networkRepo = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource(onGetUserStatus = { networkError }),
            sessionRepository = FakeSessionRepository(),
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val unauthorizedEmissions = unauthorizedRepo.getUserStatus().toList()
        val networkEmissions = networkRepo.getUserStatus().toList()

        assertTrue(unauthorizedEmissions[0] is NetworkResult.Loading)
        assertEquals(unauthorizedError, unauthorizedEmissions[1])
        assertTrue(networkEmissions[0] is NetworkResult.Loading)
        assertEquals(networkError, networkEmissions[1])
    }

    @Test
    fun `updateUserStatus emits loading then success with trimmed request DTO and mapped result`() =
        runTest {
            val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
            var capturedRequest: UpdateUserStatusRequestDto? = null
            val remoteDataSource = FakeAuthRemoteDataSource(
                onUpdateUserStatus = { request ->
                    capturedRequest = request
                    NetworkResult.Success(
                        data = UpdateUserStatusResponseDto(
                            message = "  User updated.  ",
                            status = "  Busy coding  "
                        )
                    )
                }
            )
            val repository = AuthRepositoryImpl(
                remoteDataSource = remoteDataSource,
                sessionRepository = FakeSessionRepository(),
                dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
            )

            val emissions = repository.updateUserStatus(status = "  Busy coding  ").toList()

            assertEquals(
                UpdateUserStatusRequestDto(status = "Busy coding"),
                capturedRequest
            )
            assertEquals(2, emissions.size)
            assertTrue(emissions[0] is NetworkResult.Loading)
            assertEquals(
                NetworkResult.Success(
                    data = UpdateUserStatusResult(
                        message = "User updated.",
                        status = "Busy coding"
                    )
                ),
                emissions[1]
            )
        }

    @Test
    fun `updateUserStatus normalizes missing response fields to empty strings`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        val repository = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource(
                onUpdateUserStatus = {
                    NetworkResult.Success(
                        data = UpdateUserStatusResponseDto(
                            message = null,
                            status = null
                        )
                    )
                }
            ),
            sessionRepository = FakeSessionRepository(),
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val emissions = repository.updateUserStatus(status = "Updated").toList()

        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is NetworkResult.Loading)
        assertEquals(
            NetworkResult.Success(
                data = UpdateUserStatusResult(
                    message = "",
                    status = ""
                )
            ),
            emissions[1]
        )
    }

    @Test
    fun `updateUserStatus transparently propagates 422 validation and network errors`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(scheduler = testScheduler)
        val validationError = NetworkResult.Error(
            code = 422,
            errorTitle = "$ERROR_HTTP_PREFIX 422",
            errorBody = "Validation failed!"
        )
        val networkError = NetworkResult.Error(
            code = null,
            errorTitle = "$NO_SERVER_CONNECTION_PREFIX Failed to connect",
            errorBody = null
        )

        val validationRepo = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource(onUpdateUserStatus = { validationError }),
            sessionRepository = FakeSessionRepository(),
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )
        val networkRepo = AuthRepositoryImpl(
            remoteDataSource = FakeAuthRemoteDataSource(onUpdateUserStatus = { networkError }),
            sessionRepository = FakeSessionRepository(),
            dispatchers = TestDispatcherProvider(dispatcher = testDispatcher)
        )

        val validationEmissions = validationRepo.updateUserStatus(status = "").toList()
        val networkEmissions = networkRepo.updateUserStatus(status = "Active").toList()

        assertTrue(validationEmissions[0] is NetworkResult.Loading)
        assertEquals(validationError, validationEmissions[1])
        assertTrue(networkEmissions[0] is NetworkResult.Loading)
        assertEquals(networkError, networkEmissions[1])
    }

    private class FakeAuthRemoteDataSource(
        private val onLogin: suspend (LoginRequestDto) -> NetworkResult<LoginResponseDto> = {
            NetworkResult.Success(data = LoginResponseDto())
        },
        private val onSignup: suspend (SignupRequestDto) -> NetworkResult<SignupResponseDto> = {
            NetworkResult.Success(data = SignupResponseDto())
        },
        private val onGetUserStatus: suspend () -> NetworkResult<GetUserStatusResponseDto> = {
            NetworkResult.Success(data = GetUserStatusResponseDto())
        },
        private val onUpdateUserStatus: suspend (UpdateUserStatusRequestDto) -> NetworkResult<UpdateUserStatusResponseDto> = {
            NetworkResult.Success(data = UpdateUserStatusResponseDto())
        }
    ) : AuthRemoteDataSource {
        override suspend fun login(request: LoginRequestDto): NetworkResult<LoginResponseDto> {
            return onLogin(request)
        }

        override suspend fun signup(request: SignupRequestDto): NetworkResult<SignupResponseDto> {
            return onSignup(request)
        }

        override suspend fun getUserStatus(): NetworkResult<GetUserStatusResponseDto> {
            return onGetUserStatus()
        }

        override suspend fun updateUserStatus(
            request: UpdateUserStatusRequestDto
        ): NetworkResult<UpdateUserStatusResponseDto> {
            return onUpdateUserStatus(request)
        }
    }

    private class FakeSessionRepository : SessionRepository {
        var savedSession: UserSession? = null
        override val sessionFlow: Flow<UserSession?> = MutableStateFlow(value = null)
        override val sessionExpiredEvents: Flow<Unit> = MutableSharedFlow()

        override suspend fun saveSession(session: UserSession) {
            savedSession = session
        }

        override suspend fun clearSession() {
            savedSession = null
        }

        override fun notifySessionExpired() = Unit
    }

    private class TestDispatcherProvider(
        dispatcher: CoroutineDispatcher
    ) : DispatcherProvider {
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
        override val main: CoroutineDispatcher = dispatcher
    }
}
