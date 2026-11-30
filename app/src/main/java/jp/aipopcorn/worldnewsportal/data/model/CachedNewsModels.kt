package jp.aipopcorn.worldnewsportal.data.model

data class CachedNewsFeed(
    val updatedAt: String,
    val isSample: Boolean,
    val articles: List<CachedArticle>,
)

data class CachedArticle(
    val url: String,
    val region: String,
    val source: String,
    val publishedAt: String,
    val originalTitle: String,
    val title: String,
    val summary: String,
    val translationStatus: String,
    val imageUrl: String? = null,
    val isBookmarked: Boolean = false,
    val bookmarkedAt: Long? = null,
)
