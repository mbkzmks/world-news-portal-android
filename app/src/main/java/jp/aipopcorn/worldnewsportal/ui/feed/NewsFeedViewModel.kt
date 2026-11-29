package jp.aipopcorn.worldnewsportal.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import jp.aipopcorn.worldnewsportal.data.model.NewsArticle
import jp.aipopcorn.worldnewsportal.data.model.NewsResponse
import jp.aipopcorn.worldnewsportal.data.repository.NewsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.net.URI
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class NewsFeedViewModel(
    private val newsRepository: NewsRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private data class LoadState(
        val feed: NewsResponse? = null,
        val isInitialLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val errorMessage: String? = null,
        val refreshErrorMessage: String? = null,
    )

    private val loadState = MutableStateFlow(LoadState())
    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<NewsUiState> = combine(
        loadState,
        selectedCategoryId,
        searchQuery,
    ) { currentLoad, categoryId, query ->
        buildUiState(
            loadState = currentLoad,
            selectedCategoryId = categoryId,
            searchQuery = query,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NewsUiState.Loading,
    )

    init {
        loadNews(isRefresh = false)
    }

    fun onCategorySelected(categoryId: String?) {
        selectedCategoryId.value = categoryId
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onRefresh() {
        if (loadState.value.isRefreshing || loadState.value.isInitialLoading) return
        loadNews(isRefresh = true)
    }

    fun onRetry() {
        loadNews(isRefresh = false)
    }

    fun onRefreshErrorDismissed() {
        loadState.value = loadState.value.copy(refreshErrorMessage = null)
    }

    private fun loadNews(isRefresh: Boolean) {
        viewModelScope.launch {
            if (isRefresh && loadState.value.feed != null) {
                loadState.value = loadState.value.copy(
                    isRefreshing = true,
                    refreshErrorMessage = null,
                )
            } else {
                loadState.value = loadState.value.copy(
                    isInitialLoading = true,
                    isRefreshing = false,
                    errorMessage = null,
                    refreshErrorMessage = null,
                )
            }

            newsRepository.getNewsFeed()
                .onSuccess { response ->
                    loadState.value = LoadState(
                        feed = response,
                        isInitialLoading = false,
                        isRefreshing = false,
                        errorMessage = null,
                        refreshErrorMessage = null,
                    )
                }
                .onFailure { error ->
                    val readableMessage = error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "ニュースの取得に失敗しました。通信環境を確認してください。"
                    val existingFeed = loadState.value.feed
                    if (isRefresh && existingFeed != null) {
                        loadState.value = loadState.value.copy(
                            isRefreshing = false,
                            refreshErrorMessage = "更新に失敗しました: $readableMessage",
                        )
                    } else {
                        loadState.value = LoadState(
                            feed = null,
                            isInitialLoading = false,
                            isRefreshing = false,
                            errorMessage = readableMessage,
                            refreshErrorMessage = null,
                        )
                    }
                }
        }
    }

    private fun buildUiState(
        loadState: LoadState,
        selectedCategoryId: String?,
        searchQuery: String,
    ): NewsUiState {
        if (loadState.isInitialLoading && loadState.feed == null) {
            return NewsUiState.Loading
        }
        val feed = loadState.feed
            ?: return NewsUiState.Error(
                message = loadState.errorMessage ?: "ニュースの取得に失敗しました。",
            )

        val allArticles = feed.articles.map { it.toUiModel(zoneId) }
        val categories = buildCategories(allArticles)
        val effectiveCategoryId = selectedCategoryId?.takeIf { id ->
            categories.any { it.id == id }
        }

        val normalizedQuery = searchQuery.trim().lowercase(Locale.ROOT)
        val filteredArticles = allArticles.filter { article ->
            val matchesCategory = effectiveCategoryId == null || article.regionCode == effectiveCategoryId
            val matchesQuery = normalizedQuery.isEmpty() ||
                article.title.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                article.originalTitle.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                article.summary.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                article.source.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                article.regionLabel.lowercase(Locale.ROOT).contains(normalizedQuery)
            matchesCategory && matchesQuery
        }

        return NewsUiState.Success(
            articles = filteredArticles,
            totalArticleCount = allArticles.size,
            availableCategories = categories,
            selectedCategoryId = effectiveCategoryId,
            searchQuery = searchQuery,
            updatedAtLabel = formatTimestamp(feed.updatedAt, zoneId),
            isRefreshing = loadState.isRefreshing,
            refreshErrorMessage = loadState.refreshErrorMessage,
        )
    }

    companion object {
        private val DISPLAY_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MM/dd HH:mm", Locale.JAPAN)

        private val REGION_ORDER = listOf(
            "us",
            "eu",
            "china",
            "sea",
            "india",
            "mideast",
            "latam",
        )

        private val REGION_LABELS = mapOf(
            "us" to "米国",
            "eu" to "欧州",
            "china" to "中国",
            "sea" to "東南アジア",
            "india" to "インド",
            "mideast" to "中東",
            "latam" to "中南米",
        )

        internal fun regionLabelFor(regionCode: String): String {
            return REGION_LABELS[regionCode.lowercase(Locale.ROOT)]
                ?: regionCode.uppercase(Locale.ROOT)
        }

        internal fun buildCategories(articles: List<NewsArticleUiModel>): List<NewsCategory> {
            val countsByRegion = articles.groupingBy { it.regionCode }.eachCount()
            val sortedCodes = countsByRegion.keys.sortedWith(
                compareBy<String> { code ->
                    val idx = REGION_ORDER.indexOf(code.lowercase(Locale.ROOT))
                    if (idx >= 0) idx else Int.MAX_VALUE
                }.thenBy { it },
            )
            val result = mutableListOf(
                NewsCategory(
                    id = null,
                    label = "すべて",
                    count = articles.size,
                ),
            )
            sortedCodes.forEach { code ->
                result += NewsCategory(
                    id = code,
                    label = regionLabelFor(code),
                    count = countsByRegion[code] ?: 0,
                )
            }
            return result
        }

        internal fun formatTimestamp(isoTimestamp: String, zoneId: ZoneId): String {
            return runCatching {
                Instant.parse(isoTimestamp)
                    .atZone(zoneId)
                    .format(DISPLAY_DATE_FORMATTER)
            }.getOrDefault(isoTimestamp)
        }

        internal fun extractFaviconUrl(articleUrl: String): String? {
            return runCatching {
                val host = URI(articleUrl).host?.takeIf { it.isNotBlank() } ?: return null
                "https://www.google.com/s2/favicons?domain=$host&sz=128"
            }.getOrNull()
        }

        internal fun extractSourceInitials(source: String): String {
            val words = source.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                words.isEmpty() -> "NW"
                words.size == 1 -> words[0].take(2).uppercase(Locale.ROOT)
                else -> "${words[0].first()}${words[1].first()}".uppercase(Locale.ROOT)
            }
        }

        internal fun NewsArticle.toUiModel(zoneId: ZoneId): NewsArticleUiModel {
            return NewsArticleUiModel(
                url = url,
                title = title.ifBlank { originalTitle },
                originalTitle = originalTitle,
                summary = summary.trim(),
                source = source,
                regionCode = region,
                regionLabel = regionLabelFor(region),
                publishedAtFormatted = formatTimestamp(publishedAt, zoneId),
                heroImageUrl = imageUrl?.takeIf { it.isNotBlank() },
                faviconUrl = extractFaviconUrl(url),
                sourceInitials = extractSourceInitials(source),
            )
        }
    }
}
