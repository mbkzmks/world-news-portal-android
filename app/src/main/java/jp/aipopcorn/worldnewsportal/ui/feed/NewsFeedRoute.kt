package jp.aipopcorn.worldnewsportal.ui.feed

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.aipopcorn.worldnewsportal.ui.theme.AppTab
import org.koin.androidx.compose.koinViewModel

@Composable
fun NewsFeedRoute(
    displayMode: NewsDisplayMode,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NewsFeedViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(displayMode) {
        viewModel.onDisplayModeSelected(displayMode)
    }

    NewsFeedScreen(
        uiState = uiState,
        activeTab = when (displayMode) {
            NewsDisplayMode.ALL -> AppTab.NEWS
            NewsDisplayMode.BOOKMARKS -> AppTab.BOOKMARKS
        },
        onTabSelected = onTabSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onBookmarkToggle = viewModel::onBookmarkToggle,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onUserMessageShown = viewModel::onUserMessageShown,
        onArticleClick = viewModel::onArticleSelected,
        onArticleDetailDismiss = viewModel::onArticleDetailDismissed,
        onShareArticle = { title, url -> shareArticle(context, title, url) },
        onOpenOriginalArticle = { url -> openArticleInCustomTabs(context, url) },
        modifier = modifier,
    )
}

private fun shareArticle(context: Context, title: String, url: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n$url")
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "記事を共有"))
    }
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
