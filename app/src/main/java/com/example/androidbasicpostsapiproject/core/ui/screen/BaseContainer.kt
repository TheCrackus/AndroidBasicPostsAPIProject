package com.example.androidbasicpostsapiproject.core.ui.screen

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.example.androidbasicpostsapiproject.R
import com.example.androidbasicpostsapiproject.core.constants.BORDER_WIDTH_THIN
import com.example.androidbasicpostsapiproject.core.constants.CORNER_RADIUS_EXTRA_SMALL
import com.example.androidbasicpostsapiproject.core.constants.SPACING_COMPACT
import com.example.androidbasicpostsapiproject.core.constants.SPACING_DEFAULT
import com.example.androidbasicpostsapiproject.core.constants.SPACING_EXTRA_SMALL
import com.example.androidbasicpostsapiproject.ui.theme.AndroidBasicPostsAPIProjectTheme

/**
 * Top-level application container providing the Material 3 [Scaffold] and the branded
 * MessageNode [TopAppBar].
 *
 * Automatically applies the scaffold's `innerPadding` to [content] so child destinations render
 * cleanly below the app bar and respect system edge-to-edge insets. Optionally displays a back
 * navigation icon for detail or secondary destinations.
 *
 * @param modifier [Modifier] applied to the root [Scaffold].
 * @param showBackButton When `true`, displays a back arrow [IconButton] in the app bar's
 * navigation slot.
 * @param onBackClick Callback invoked when the back navigation icon is tapped.
 * @param onFeedClick Callback invoked when the `Feed` action button in the app bar is tapped.
 * @param content Main screen or navigation host rendered inside the scaffold body.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaseContainer(
    modifier: Modifier = Modifier,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    onFeedClick: () -> Unit = {},
    content: @Composable () -> Unit
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(id = R.string.cd_navigate_back),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                },
                title = {
                    Box(
                        modifier = Modifier
                            .border(
                                width = BORDER_WIDTH_THIN,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = RoundedCornerShape(
                                    size = CORNER_RADIUS_EXTRA_SMALL
                                )
                            )
                            .padding(
                                horizontal = SPACING_COMPACT,
                                vertical = SPACING_EXTRA_SMALL
                            )
                    ) {
                        Text(
                            text = stringResource(id = R.string.app_header_title),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onFeedClick) {
                        Text(
                            text = stringResource(id = R.string.nav_feed),
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(onClick = { /* TODO: Logout action */ }) {
                        Text(
                            text = stringResource(id = R.string.nav_logout),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = innerPadding)
        ) {
            content()
        }
    }
}

@PreviewLightDark
@Composable
private fun BaseContainerPreview() {
    AndroidBasicPostsAPIProjectTheme {
        BaseContainer(
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = stringResource(id = R.string.app_header_title),
                modifier = Modifier.padding(all = SPACING_DEFAULT),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun BaseContainerWithBackPreview() {
    AndroidBasicPostsAPIProjectTheme {
        BaseContainer(
            modifier = Modifier.fillMaxSize(),
            showBackButton = true
        ) {
            Text(
                text = stringResource(id = R.string.app_header_title),
                modifier = Modifier.padding(all = SPACING_DEFAULT),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
