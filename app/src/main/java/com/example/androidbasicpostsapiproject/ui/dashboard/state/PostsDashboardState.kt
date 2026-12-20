package com.example.androidbasicpostsapiproject.ui.dashboard.state

import com.example.androidbasicpostsapiproject.core.constants.BASE_EMPTY_STRING
import com.example.androidbasicpostsapiproject.core.constants.DEFAULT_POSTS_PER_PAGE
import com.example.androidbasicpostsapiproject.core.constants.INITIAL_POSTS_PAGE
import com.example.androidbasicpostsapiproject.core.ui.state.BaseData
import com.example.androidbasicpostsapiproject.core.ui.state.BaseState
import com.example.androidbasicpostsapiproject.domain.model.Post

/**
 * Immutable UI state snapshot for the posts dashboard screen.
 *
 * @property baseData Shared loading, error, and confirmation/notification dialog state.
 * @property posts Current ordered list of posts displayed in the active page of the dashboard feed.
 * @property currentUserId Identifier of the currently authenticated user used to gate edit/delete
 * actions to posts owned by the active session.
 * @property currentPage 1-based index of the currently displayed page.
 * @property totalItems Total number of posts available across all pages reported by the backend.
 * @property perPage Fixed page size matching the backend pagination contract.
 * @property statusText Current text entered in the status input bar.
 * @property isStatusLoading `true` while an initial status fetch or status update request is in
 * flight.
 * @property pendingDeletePostId Identifier of the post awaiting user confirmation before deletion,
 * or `null` when no delete confirmation dialog is active.
 */
data class PostsDashboardState(
    override val baseData: BaseData = BaseData(),
    val posts: List<Post> = emptyList(),
    val currentUserId: String = BASE_EMPTY_STRING,
    val currentPage: Int = INITIAL_POSTS_PAGE,
    val totalItems: Int = 0,
    val perPage: Int = DEFAULT_POSTS_PER_PAGE,
    val statusText: String = BASE_EMPTY_STRING,
    val isStatusLoading: Boolean = false,
    val pendingDeletePostId: String? = null
) : BaseState {
    /** Total number of pages derived from [totalItems] and [perPage] (minimum [INITIAL_POSTS_PAGE]). */
    val totalPages: Int
        get() = if (totalItems <= 0) {
            INITIAL_POSTS_PAGE
        } else {
            (totalItems + perPage - 1) / perPage
        }

    /** `true` when there is at least one page preceding [currentPage]. */
    val hasPreviousPage: Boolean
        get() = currentPage > INITIAL_POSTS_PAGE

    /** `true` when additional items exist beyond [currentPage]. */
    val hasNextPage: Boolean
        get() = currentPage * perPage < totalItems

    /** `true` when at least one pagination navigation action should be rendered. */
    val showPaginationControls: Boolean
        get() = hasPreviousPage || hasNextPage

    /** `true` when [statusText] is non-blank and no status or blocking operation is active. */
    val isUpdateStatusEnabled: Boolean
        get() = statusText.isNotBlank() && !isStatusLoading && !baseData.isLoading
}
