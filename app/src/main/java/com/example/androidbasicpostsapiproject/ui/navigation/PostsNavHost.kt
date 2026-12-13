package com.example.androidbasicpostsapiproject.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import com.example.androidbasicpostsapiproject.core.constants.NAV_RESULT_POST_CREATED
import com.example.androidbasicpostsapiproject.ui.auth.login.screen.LoginRoot
import com.example.androidbasicpostsapiproject.ui.auth.signup.screen.SignupRoot
import com.example.androidbasicpostsapiproject.ui.create.screen.CreatePostRoot
import com.example.androidbasicpostsapiproject.ui.dashboard.screen.PostsDashboardRoot
import com.example.androidbasicpostsapiproject.ui.detail.screen.PostDetailRoot
import kotlinx.serialization.Serializable

/** Type-safe navigation route for the user login screen. */
@Serializable
object Login

/** Type-safe navigation route for the user signup screen. */
@Serializable
object Signup

/** Type-safe navigation route for the main posts feed dashboard. */
@Serializable
object PostsDashboard

/**
 * Type-safe navigation route for creating a new post or editing an existing post when [postId]
 * is provided.
 */
@Serializable
data class CreatePost(
    val postId: String? = null
)

/** Type-safe navigation route for viewing the details of a single post. */
@Serializable
data class PostDetail(
    val postId: String
)

/**
 * Root Navigation Compose graph defining the app's type-safe destinations.
 *
 * Starts at [Login] while preserving the Posts feature graph ([PostsDashboard], [PostDetail], and
 * [CreatePost]) intact for JWT login integration. Owns all [NavHostController] interactions while
 * hoisting navigation callbacks out of individual `*Root` screens to keep feature screens
 * decoupled from the navigation controller and keeping this graph free of `ViewModel` instances.
 * Cross-destination results (such as refreshing the feed after creating a post) are passed through
 * `SavedStateHandle` on the back stack entry, observing results at [Lifecycle.State.RESUMED] per
 * Navigation Compose guidance for dialog destinations.
 *
 * @param navHostController Controller managing the back stack and navigation transitions.
 * @param modifier [Modifier] applied to the underlying [NavHost].
 */
@Composable
fun PostsNavHost(
    navHostController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navHostController,
        startDestination = Login,
        modifier = modifier
    ) {
        composable<Login> {
            LoginRoot()
        }

        composable<Signup> {
            SignupRoot(
                onNavigateToLogin = {
                    val popped = navHostController.popBackStack(
                        route = Login,
                        inclusive = false
                    )
                    if (!popped) {
                        navHostController.navigate(route = Login) {
                            launchSingleTop = true
                            popUpTo(route = Signup) {
                                inclusive = true
                            }
                        }
                    }
                }
            )
        }

        composable<PostsDashboard> { backStackEntry ->
            val shouldRefreshPosts by backStackEntry.savedStateHandle
                .getStateFlow(
                    key = NAV_RESULT_POST_CREATED,
                    initialValue = false
                ).collectAsStateWithLifecycle(
                    lifecycle = backStackEntry.lifecycle,
                    minActiveState = Lifecycle.State.RESUMED
                )

            PostsDashboardRoot(
                shouldRefreshPosts = shouldRefreshPosts,
                onRefreshConsumed = {
                    backStackEntry.savedStateHandle[NAV_RESULT_POST_CREATED] = false
                },
                onNavigateToCreate = {
                    navHostController.navigate(route = CreatePost())
                },
                onNavigateToDetail = { postId ->
                    if (postId.isNotBlank()) {
                        navHostController.navigate(
                            route = PostDetail(postId = postId)
                        )
                    }
                },
                onNavigateToEdit = { postId ->
                    if (postId.isNotBlank()) {
                        navHostController.navigate(
                            route = CreatePost(postId = postId)
                        )
                    }
                }
            )
        }

        composable<PostDetail> {
            PostDetailRoot(
                onNavigateBack = {
                    navHostController.popBackStack()
                },
                onMarkFeedStale = {
                    navHostController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(
                            key = NAV_RESULT_POST_CREATED,
                            value = true
                        )
                }
            )
        }

        dialog<CreatePost> {
            CreatePostRoot(
                onNavigateBack = {
                    navHostController.popBackStack()
                },
                onNavigateBackWithSuccess = {
                    navHostController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(
                            key = NAV_RESULT_POST_CREATED,
                            value = true
                        )
                    navHostController.popBackStack()
                },
                onMarkFeedStale = {
                    navHostController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(
                            key = NAV_RESULT_POST_CREATED,
                            value = true
                        )
                }
            )
        }
    }
}
