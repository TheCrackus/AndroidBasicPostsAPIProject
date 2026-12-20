package com.example.androidbasicpostsapiproject.di

import com.example.androidbasicpostsapiproject.domain.usecase.CreatePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.DeletePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostByIdUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostsUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetUserStatusUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.LoginUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.LogoutUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.ObserveSessionExpiredUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.ObserveSessionUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.SignupUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.UpdatePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.UpdateUserStatusUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val domainModule = module {
    factoryOf(constructor = ::GetPostsUseCase)
    factoryOf(constructor = ::GetPostByIdUseCase)
    factoryOf(constructor = ::CreatePostUseCase)
    factoryOf(constructor = ::UpdatePostUseCase)
    factoryOf(constructor = ::DeletePostUseCase)
    factoryOf(constructor = ::LoginUseCase)
    factoryOf(constructor = ::SignupUseCase)
    factoryOf(constructor = ::ObserveSessionUseCase)
    factoryOf(constructor = ::ObserveSessionExpiredUseCase)
    factoryOf(constructor = ::LogoutUseCase)
    factoryOf(constructor = ::GetUserStatusUseCase)
    factoryOf(constructor = ::UpdateUserStatusUseCase)
}
