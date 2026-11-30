package jp.aipopcorn.worldnewsportal.ui.settings

import androidx.compose.runtime.Immutable

@Immutable
data class SettingsMessage(
    val id: Long,
    val text: String,
)

@Immutable
data class SettingsUiState(
    val usedBytes: Long = 0L,
    val maxBytes: Long = 0L,
    val cacheSizeText: String = "0.0 MB",
    val cacheUsageRatio: Float = 0f,
    val isLoading: Boolean = true,
    val isClearing: Boolean = false,
    val showConfirmDialog: Boolean = false,
    val totalArticleCount: Int = 0,
    val bookmarkedArticleCount: Int = 0,
    val unbookmarkedArticleCount: Int = 0,
    val isClearingArticles: Boolean = false,
    val showClearArticlesDialog: Boolean = false,
    val snackbarMessage: SettingsMessage? = null,
) {
    val canClearCache: Boolean
        get() = usedBytes > 0L && !isLoading && !isClearing

    val canClearArticles: Boolean
        get() = unbookmarkedArticleCount > 0 && !isClearingArticles
}
