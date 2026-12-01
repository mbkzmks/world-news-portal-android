package jp.aipopcorn.worldnewsportal.ui.feed

import androidx.compose.runtime.Immutable

enum class NewsDisplayMode {
    ALL,
    BOOKMARKS,
}

@Immutable
data class NewsCategory(
    val id: String?,
    val label: String,
    val icon: String,
    val englishLabel: String,
    val count: Int,
)

@Immutable
data class UserMessage(
    val id: Long,
    val message: String,
)

@Immutable
data class NewsArticleUiModel(
    val url: String,
    val title: String,
    val originalTitle: String,
    val summary: String,
    val source: String,
    val regionCode: String,
    val regionLabel: String,
    val regionIcon: String,
    val publishedAtFormatted: String,
    val relativeTimeLabel: String,
    val heroImageUrl: String?,
    val faviconUrl: String?,
    val sourceInitials: String,
    val isBookmarked: Boolean,
)

sealed interface NewsUiState {
    data object Loading : NewsUiState

    @Immutable
    data class Success(
        val articles: List<NewsArticleUiModel>,
        val totalArticleCountInMode: Int,
        val bookmarkCount: Int,
        val displayMode: NewsDisplayMode,
        val sectionEyebrow: String,
        val sectionTitle: String,
        val availableCategories: List<NewsCategory>,
        val selectedCategoryId: String?,
        val searchQuery: String,
        val updatedAtLabel: String,
        val selectedArticle: NewsArticleUiModel? = null,
        val isRefreshing: Boolean = false,
        val userMessage: UserMessage? = null,
    ) : NewsUiState

    @Immutable
    data class Error(
        val message: String,
    ) : NewsUiState
}
