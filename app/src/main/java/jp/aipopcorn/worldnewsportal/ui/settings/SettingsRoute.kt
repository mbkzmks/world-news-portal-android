package jp.aipopcorn.worldnewsportal.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.aipopcorn.worldnewsportal.ui.theme.AppTab
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsRoute(
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshCacheInfo()
    }

    SettingsScreen(
        uiState = uiState,
        onTabSelected = onTabSelected,
        onClearCacheClick = viewModel::onClearCacheClick,
        onDismissConfirmDialog = viewModel::onDismissConfirmDialog,
        onConfirmClearCache = viewModel::onConfirmClearCache,
        onClearArticlesClick = viewModel::onClearArticlesClick,
        onDismissClearArticlesDialog = viewModel::onDismissClearArticlesDialog,
        onConfirmClearArticles = viewModel::onConfirmClearArticles,
        onSnackbarMessageShown = viewModel::onSnackbarMessageShown,
        modifier = modifier,
    )
}
