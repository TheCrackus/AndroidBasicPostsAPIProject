package com.example.androidbasicpostsapiproject.di

import com.example.androidbasicpostsapiproject.domain.usecase.CreatePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.DeletePostUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostByIdUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.GetPostsUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.SignupUseCase
import com.example.androidbasicpostsapiproject.domain.usecase.UpdatePostUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val domainModule = module {
    factoryOf(constructor = ::GetPostsUseCase)
    factoryOf(constructor = ::GetPostByIdUseCase)
    factoryOf(constructor = ::CreatePostUseCase)
    factoryOf(constructor = ::UpdatePostUseCase)
    factoryOf(constructor = ::DeletePostUseCase)
    factoryOf(constructor = ::SignupUseCase)
}
