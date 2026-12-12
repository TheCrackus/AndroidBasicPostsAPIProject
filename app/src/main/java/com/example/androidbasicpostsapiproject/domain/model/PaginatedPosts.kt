package com.example.androidbasicpostsapiproject.domain.model

/**
 * Pure domain model representing a single page of [Post] items returned by the paginated feed
 * endpoint along with the server-reported total count.
 *
 * @property posts Ordered list of posts belonging to the requested page.
 * @property totalItems Total number of posts available across all pages.
 */
data class PaginatedPosts(
    val posts: List<Post>,
    val totalItems: Int
)
