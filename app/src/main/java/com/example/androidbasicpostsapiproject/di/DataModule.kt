package com.example.androidbasicpostsapiproject.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.androidbasicpostsapiproject.core.constants.APPLICATION_SCOPE_QUALIFIER
import com.example.androidbasicpostsapiproject.core.constants.USER_SESSION_DATASTORE_NAME
import com.example.androidbasicpostsapiproject.core.coroutines.DispatcherProvider
import com.example.androidbasicpostsapiproject.data.local.AndroidImageContentReader
import com.example.androidbasicpostsapiproject.data.local.SessionLocalDataSource
import com.example.androidbasicpostsapiproject.data.local.SessionLocalDataSourceImpl
import com.example.androidbasicpostsapiproject.data.remote.datasource.AuthRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.datasource.AuthRemoteDataSourceImpl
import com.example.androidbasicpostsapiproject.data.remote.datasource.PostRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.datasource.PostRemoteDataSourceImpl
import com.example.androidbasicpostsapiproject.data.repository.AuthRepositoryImpl
import com.example.androidbasicpostsapiproject.data.repository.PostRepositoryImpl
import com.example.androidbasicpostsapiproject.data.repository.SessionRepositoryImpl
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import com.example.androidbasicpostsapiproject.domain.repository.ImageContentReader
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import com.example.androidbasicpostsapiproject.domain.repository.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

val dataModule = module {
    single<CoroutineScope>(qualifier = named(name = APPLICATION_SCOPE_QUALIFIER)) {
        CoroutineScope(
            context = SupervisorJob() + get<DispatcherProvider>().io
        )
    }

    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            scope = get(qualifier = named(name = APPLICATION_SCOPE_QUALIFIER)),
            produceFile = {
                androidContext().preferencesDataStoreFile(
                    name = USER_SESSION_DATASTORE_NAME
                )
            }
        )
    }

    single<SessionLocalDataSource> {
        SessionLocalDataSourceImpl(
            dataStore = get()
        )
    }

    single {
        SessionRepositoryImpl(
            localDataSource = get(),
            externalScope = get(qualifier = named(name = APPLICATION_SCOPE_QUALIFIER))
        )
    } bind SessionRepository::class

    single<ImageContentReader> {
        AndroidImageContentReader(
            context = androidContext(),
            dispatchers = get()
        )
    }

    single<PostRemoteDataSource> {
        PostRemoteDataSourceImpl(
            apiService = get(),
            dispatchers = get(),
            json = get()
        )
    }

    single<PostRepository> {
        PostRepositoryImpl(
            remoteDataSource = get(),
            dispatchers = get()
        )
    }

    single<AuthRemoteDataSource> {
        AuthRemoteDataSourceImpl(
            apiService = get(),
            dispatchers = get(),
            json = get()
        )
    }

    single<AuthRepository> {
        AuthRepositoryImpl(
            remoteDataSource = get(),
            sessionRepository = get(),
            dispatchers = get()
        )
    }
}
