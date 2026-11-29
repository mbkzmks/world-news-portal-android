package jp.aipopcorn.worldnewsportal.ui.feed

import androidx.compose.runtime.Immutable

@Immutable
data class NewsCategory(
    val id: String?,
    val label: String,
    val count: Int,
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
    val publishedAtFormatted: String,
    val heroImageUrl: String?,
    val faviconUrl: String?,
    val sourceInitials: String,
)

sealed interface NewsUiState {
    data object Loading : NewsUiState

    @Immutable
    data class Success(
        val articles: List<NewsArticleUiModel>,
        val totalArticleCount: Int,
        val availableCategories: List<NewsCategory>,
        val selectedCategoryId: String?,
        val searchQuery: String,
        val updatedAtLabel: String,
        val isRefreshing: Boolean = false,
        val refreshErrorMessage: String? = null,
    ) : NewsUiState

    @Immutable
    data class Error(
        val message: String,
    ) : NewsUiState
}
