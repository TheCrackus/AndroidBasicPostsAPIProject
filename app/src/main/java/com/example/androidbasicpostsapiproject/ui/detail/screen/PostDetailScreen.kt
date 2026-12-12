package com.example.androidbasicpostsapiproject.ui.detail.screen

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.compose.SubcomposeAsyncImage
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.BORDER_WIDTH_THIN
import com.example.androidbasicpostsapiproject.core.constants.CORNER_RADIUS_SMALL
import com.example.androidbasicpostsapiproject.core.constants.POST_DETAIL_IMAGE_MAX_HEIGHT
import com.example.androidbasicpostsapiproject.core.constants.POST_DETAIL_IMAGE_MIN_HEIGHT
import com.example.androidbasicpostsapiproject.core.constants.SPACING_COMPACT
import com.example.androidbasicpostsapiproject.core.constants.SPACING_DEFAULT
import com.example.androidbasicpostsapiproject.core.constants.SPACING_EXTRA_LARGE
import com.example.androidbasicpostsapiproject.core.constants.SPACING_MEDIUM_SMALL
import com.example.androidbasicpostsapiproject.core.ui.screen.BaseScreenOverlay
import com.example.androidbasicpostsapiproject.core.ui.screen.ObserveAsEvents
import com.example.androidbasicpostsapiproject.core.utils.formatPostDate
import com.example.androidbasicpostsapiproject.core.utils.resolvePostImageUrl
import com.example.androidbasicpostsapiproject.domain.model.Creator
import com.example.androidbasicpostsapiproject.domain.model.Post
import com.example.androidbasicpostsapiproject.ui.detail.state.PostDetailEffect
import com.example.androidbasicpostsapiproject.ui.detail.state.PostDetailEvent
import com.example.androidbasicpostsapiproject.ui.detail.state.PostDetailState
import com.example.androidbasicpostsapiproject.ui.detail.state.PostDetailViewModel
import com.example.androidbasicpostsapiproject.ui.theme.AndroidBasicPostsAPIProjectTheme
import org.koin.androidx.compose.koinViewModel

/**
 * Stateful entry point for the Post Detail navigation destination.
 *
 * Obtains [PostDetailViewModel] via Koin, collects [PostDetailViewModel.uiState] with lifecycle
 * awareness, observes one-off [PostDetailEffect] events through [ObserveAsEvents], and delegates
 * rendering to the stateless [PostDetailScreen].
 *
 * @param viewModel Feature ViewModel scoped to this navigation destination.
 * @param onNavigateBack Callback invoked when the screen requests navigating back to the feed.
 * @param onMarkFeedStale Callback invoked when the requested post returns `404 Not Found` so the
 * dashboard refreshes automatically once resumed regardless of how the user navigates back.
 */
@Composable
fun PostDetailRoot(
    viewModel: PostDetailViewModel = koinViewModel(),
    onNavigateBack: () -> Unit = {},
    onMarkFeedStale: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(key1 = uiState.shouldRefreshFeedOnExit) {
        if (uiState.shouldRefreshFeedOnExit) {
            onMarkFeedStale()
        }
    }

    ObserveAsEvents(
        flow = viewModel.uiEffects
    ) { effect ->
        when (effect) {
            PostDetailEffect.NavigateBack -> onNavigateBack()
        }
    }

    PostDetailScreen(
        uiState = uiState,
        onAction = viewModel::onAction
    )
}

/**
 * Stateless presentation composable for the MessageNode post detail screen.
 *
 * Displays the post title, creator and creation date subtitle, horizontal divider, optional remote
 * image loaded via Coil 3, and full post body centered vertically inside a scrollable container.
 * When loading fails and no post is available, renders a persistent recovery view allowing the
 * user to retry or return to the feed.
 *
 * @param uiState Current immutable snapshot of the post detail UI state.
 * @param onAction Dispatcher callback invoked for every user [PostDetailEvent].
 * @param modifier [Modifier] applied to the underlying content container.
 */
@Composable
fun PostDetailScreen(
    uiState: PostDetailState,
    onAction: (PostDetailEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    BaseScreenOverlay(
        baseData = uiState.baseData,
        onErrorDismiss = {
            onAction(PostDetailEvent.DismissError)
        }
    ) {
        val post = uiState.post

        when {
            post != null -> {
                PostDetailContent(
                    post = post,
                    modifier = modifier
                )
            }

            uiState.hasLoadError && !uiState.baseData.isLoading -> {
                PostDetailErrorSection(
                    onRetryClick = {
                        onAction(PostDetailEvent.RetryClick)
                    },
                    onNavigateBackClick = {
                        onAction(PostDetailEvent.NavigateBackClick)
                    },
                    modifier = modifier
                )
            }

            else -> {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .background(color = MaterialTheme.colorScheme.background)
                )
            }
        }
    }
}

@Composable
private fun PostDetailContent(
    post: Post,
    modifier: Modifier = Modifier
) {
    val creatorName = post.creator?.name ?: stringResource(id = R.string.default_post_creator)

    val formattedDate = formatPostDate(dateString = post.createdAt)
        ?: stringResource(id = R.string.invalid_post_date)

    val resolvedImageUrl = resolvePostImageUrl(imageUrl = post.imageUrl)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.background)
            .verticalScroll(state = rememberScrollState())
            .padding(
                horizontal = SPACING_EXTRA_LARGE,
                vertical = SPACING_EXTRA_LARGE
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = post.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(height = SPACING_MEDIUM_SMALL))

        Text(
            text = stringResource(
                id = R.string.post_detail_header_format,
                creatorName,
                formattedDate
            ),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(height = SPACING_DEFAULT))

        HorizontalDivider(
            modifier = Modifier.fillMaxWidth(),
            thickness = BORDER_WIDTH_THIN,
            color = MaterialTheme.colorScheme.outline
        )

        Spacer(modifier = Modifier.height(height = SPACING_EXTRA_LARGE))

        if (resolvedImageUrl != null) {
            SubcomposeAsyncImage(
                model = resolvedImageUrl,
                contentDescription = post.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(
                        min = POST_DETAIL_IMAGE_MIN_HEIGHT,
                        max = POST_DETAIL_IMAGE_MAX_HEIGHT
                    )
                    .clip(
                        shape = RoundedCornerShape(
                            size = CORNER_RADIUS_SMALL
                        )
                    ),
                contentScale = ContentScale.Fit,
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = POST_DETAIL_IMAGE_MIN_HEIGHT),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                },
                error = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = POST_DETAIL_IMAGE_MIN_HEIGHT)
                            .background(color = MaterialTheme.colorScheme.surfaceVariant)
                            .padding(all = SPACING_DEFAULT),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(id = R.string.post_detail_image_error),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(height = SPACING_EXTRA_LARGE))
        }

        Text(
            text = post.content,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PostDetailErrorSection(
    onRetryClick: () -> Unit,
    onNavigateBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.background)
            .padding(all = SPACING_EXTRA_LARGE),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(id = R.string.post_detail_error_message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(height = SPACING_DEFAULT))

        OutlinedButton(onClick = onRetryClick) {
            Text(
                text = stringResource(id = R.string.btn_retry_post_detail)
            )
        }

        Spacer(modifier = Modifier.height(height = SPACING_COMPACT))

        TextButton(onClick = onNavigateBackClick) {
            Text(
                text = stringResource(id = R.string.btn_back_to_feed)
            )
        }
    }
}

@OptIn(ExperimentalCoilApi::class)
@Composable
private fun PostDetailPreviewContainer(
    darkTheme: Boolean,
    uiState: PostDetailState
) {
    AndroidBasicPostsAPIProjectTheme(darkTheme = darkTheme) {
        val previewColor = MaterialTheme.colorScheme.surfaceVariant.toArgb()
        val previewHandler = AsyncImagePreviewHandler {
            ColorImage(color = previewColor)
        }

        CompositionLocalProvider(
            value = LocalAsyncImagePreviewHandler provides previewHandler
        ) {
            PostDetailScreen(
                uiState = uiState,
                onAction = {}
            )
        }
    }
}

@Preview(
    name = "Light",
    showBackground = true
)
@Composable
private fun PostDetailLightPreview() {
    PostDetailPreviewContainer(
        darkTheme = false,
        uiState = PostDetailState(
            post = Post(
                id = "67490a1b2c3d4e5f6a7b8c9d",
                title = "Does that work?",
                content = "Exploring how MessageNode renders full post details with centered typography and remote media.",
                imageUrl = "images/astronaut_toy.png",
                creator = Creator(name = "Edgar CF"),
                createdAt = "2026-11-28T20:15:00.000Z"
            )
        )
    )
}

@Preview(
    name = "Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun PostDetailDarkPreview() {
    PostDetailPreviewContainer(
        darkTheme = true,
        uiState = PostDetailState(
            post = Post(
                id = "67490a1b2c3d4e5f6a7b8c9d",
                title = "Does that work?",
                content = "Exploring how MessageNode renders full post details with centered typography and remote media.",
                imageUrl = "images/astronaut_toy.png",
                creator = Creator(name = "Edgar CF"),
                createdAt = "2026-11-28T20:15:00.000Z"
            )
        )
    )
}

@Preview(
    name = "No Image",
    showBackground = true
)
@Composable
private fun PostDetailNoImagePreview() {
    PostDetailPreviewContainer(
        darkTheme = false,
        uiState = PostDetailState(
            post = Post(
                id = "67490a1b2c3d4e5f6a7b8c9e",
                title = "Post without image",
                content = "This post has no attached image, so the layout renders title, subtitle, divider, and content cleanly.",
                imageUrl = null,
                creator = Creator(name = "Edgar CF"),
                createdAt = "2026-11-28T20:15:00.000Z"
            )
        )
    )
}

@Preview(
    name = "Error",
    showBackground = true
)
@Composable
private fun PostDetailErrorPreview() {
    PostDetailPreviewContainer(
        darkTheme = false,
        uiState = PostDetailState(
            post = null,
            hasLoadError = true
        )
    )
}
