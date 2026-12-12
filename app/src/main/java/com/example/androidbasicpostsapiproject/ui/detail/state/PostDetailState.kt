package com.example.androidbasicpostsapiproject.ui.detail.state

import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseState
import com.example.androidbasicpostsapiproject.domain.model.Post

/**
 * Immutable UI state for the Post Detail screen following the UDF/MVI contract.
 *
 * @property baseData Common loading, error dialog, and notification dialog overlay state.
 * @property post Loaded domain [Post] when available, or `null` before load / on error.
 * @property hasLoadError `true` when the latest fetch failed so the screen can keep a persistent
 * inline recovery view visible even after the user dismisses the error dialog.
 * @property shouldRefreshFeedOnExit `true` when the detail lookup received `404 Not Found`,
 * signalling the parent dashboard to reload once resumed so deleted posts are cleared.
 */
data class PostDetailState(
    override val baseData: BaseData = BaseData(),
    val post: Post? = null,
    val hasLoadError: Boolean = false,
    val shouldRefreshFeedOnExit: Boolean = false
) : BaseState
