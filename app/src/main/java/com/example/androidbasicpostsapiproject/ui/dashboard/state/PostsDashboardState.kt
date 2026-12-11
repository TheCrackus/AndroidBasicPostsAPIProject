package com.example.androidbasicpostsapiproject.ui.dashboard.state

import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseState
import com.example.androidbasicpostsapiproject.domain.model.Post

/**
 * Immutable UI state snapshot for the posts dashboard screen.
 *
 * @property baseData Shared loading, error, and confirmation/notification dialog state.
 * @property posts Current ordered list of posts displayed in the dashboard feed.
 * @property statusText Current text entered in the status input bar.
 * @property pendingDeletePostId Identifier of the post awaiting user confirmation before deletion,
 * or `null` when no delete confirmation dialog is active.
 */
data class PostsDashboardState(
    override val baseData: BaseData = BaseData(),
    val posts: List<Post> = emptyList(),
    val statusText: String = BASE_EMPTY_STRING,
    val pendingDeletePostId: String? = null
) : BaseState
