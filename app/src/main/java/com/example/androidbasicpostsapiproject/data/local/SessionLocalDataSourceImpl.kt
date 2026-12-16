package com.example.androidbasicpostsapiproject.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.androidbasicpostsapiproject.core.constants.SESSION_EXPIRES_AT_KEY
import com.example.androidbasicpostsapiproject.core.constants.SESSION_TOKEN_KEY
import com.example.androidbasicpostsapiproject.core.constants.SESSION_USER_ID_KEY
import com.example.androidbasicpostsapiproject.domain.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Default [SessionLocalDataSource] implementation backed by Jetpack Preferences [DataStore].
 *
 * Recovers gracefully from disk [IOException]s by emitting [emptyPreferences] per the official
 * Jetpack DataStore guidance, while rethrowing unexpected exceptions.
 *
 * @param dataStore Process-wide singleton [DataStore] instance dedicated to user session state.
 */
class SessionLocalDataSourceImpl(
    private val dataStore: DataStore<Preferences>
) : SessionLocalDataSource {

    override val sessionFlow: Flow<UserSession?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(value = emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val token = preferences[TOKEN_KEY]?.trim().orEmpty()
            val userId = preferences[USER_ID_KEY]?.trim().orEmpty()
            val expiresAtMillis = preferences[EXPIRES_AT_KEY]

            if (token.isNotEmpty() && userId.isNotEmpty() && expiresAtMillis != null) {
                UserSession(
                    token = token,
                    userId = userId,
                    expiresAtMillis = expiresAtMillis
                )
            } else {
                null
            }
        }

    override suspend fun saveSession(session: UserSession) {
        dataStore.edit { preferences ->
            preferences[TOKEN_KEY] = session.token
            preferences[USER_ID_KEY] = session.userId
            preferences[EXPIRES_AT_KEY] = session.expiresAtMillis
        }
    }

    override suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }

    private companion object {
        val TOKEN_KEY = stringPreferencesKey(name = SESSION_TOKEN_KEY)
        val USER_ID_KEY = stringPreferencesKey(name = SESSION_USER_ID_KEY)
        val EXPIRES_AT_KEY = longPreferencesKey(name = SESSION_EXPIRES_AT_KEY)
    }
}
