package com.example.androidbasicpostsapiproject.di

import com.example.androidbasicpostsapiproject.ui.auth.login.state.LoginViewModel
import com.example.androidbasicpostsapiproject.ui.auth.signup.state.SignupViewModel
import com.example.androidbasicpostsapiproject.ui.create.state.CreatePostViewModel
import com.example.androidbasicpostsapiproject.ui.dashboard.state.PostsDashboardViewModel
import com.example.androidbasicpostsapiproject.ui.detail.state.PostDetailViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val uiModule = module {
    viewModelOf(
        constructor = ::LoginViewModel
    )
    viewModelOf(
        constructor = ::SignupViewModel
    )
    viewModelOf(
        constructor = ::PostsDashboardViewModel
    )
    viewModelOf(
        constructor = ::CreatePostViewModel
    )
    viewModelOf(
        constructor = ::PostDetailViewModel
    )
}
