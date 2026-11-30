package jp.aipopcorn.worldnewsportal.ui.feed

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel

@Composable
fun NewsFeedRoute(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NewsFeedViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    NewsFeedScreen(
        uiState = uiState,
        onDisplayModeSelected = viewModel::onDisplayModeSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onBookmarkToggle = viewModel::onBookmarkToggle,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onUserMessageShown = viewModel::onUserMessageShown,
        onArticleClick = { url -> openArticleInCustomTabs(context, url) },
        onSettingsClick = onSettingsClick,
        modifier = modifier,
    )
}

private fun openArticleInCustomTabs(context: Context, url: String) {
    val uri = runCatching { url.toUri() }.getOrNull() ?: return
    val scheme = uri.scheme?.lowercase()
    if (scheme != "https" && scheme != "http") return

    runCatching {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, uri)
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }
}
