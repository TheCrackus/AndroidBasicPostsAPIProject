package com.example.androidbasicpostsapiproject.di

import com.example.androidbasicpostsapiproject.data.local.AndroidImageContentReader
import com.example.androidbasicpostsapiproject.data.remote.datasource.AuthRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.datasource.AuthRemoteDataSourceImpl
import com.example.androidbasicpostsapiproject.data.remote.datasource.PostRemoteDataSource
import com.example.androidbasicpostsapiproject.data.remote.datasource.PostRemoteDataSourceImpl
import com.example.androidbasicpostsapiproject.data.repository.AuthRepositoryImpl
import com.example.androidbasicpostsapiproject.data.repository.PostRepositoryImpl
import com.example.androidbasicpostsapiproject.domain.repository.AuthRepository
import com.example.androidbasicpostsapiproject.domain.repository.ImageContentReader
import com.example.androidbasicpostsapiproject.domain.repository.PostRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val dataModule = module {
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
            dispatchers = get()
        )
    }
}
