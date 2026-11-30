package jp.aipopcorn.worldnewsportal.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import jp.aipopcorn.worldnewsportal.data.model.CachedArticle
import jp.aipopcorn.worldnewsportal.data.model.CachedNewsFeed
import jp.aipopcorn.worldnewsportal.data.repository.NewsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URI
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class NewsFeedViewModel(
    private val newsRepository: NewsRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    internal data class SyncState(
        val isSyncing: Boolean = true,
        val isManualRefreshing: Boolean = false,
        val lastSyncError: String? = null,
        val userMessage: UserMessage? = null,
    )

    internal data class FilterState(
        val displayMode: NewsDisplayMode = NewsDisplayMode.ALL,
        val selectedCategoryId: String? = null,
        val searchQuery: String = "",
    )

    internal data class LocalSnapshot(
        val isLoaded: Boolean,
        val feed: CachedNewsFeed,
        val bookmarkedArticles: List<CachedArticle>,
    )

    private val syncState = MutableStateFlow(SyncState())
    private val filterState = MutableStateFlow(FilterState())
    private val messageIdGenerator = AtomicLong(0L)

    private val localSnapshotFlow: Flow<LocalSnapshot> = combine(
        newsRepository.observeNewsFeed(),
        newsRepository.observeBookmarkedArticles(),
    ) { feed, bookmarks ->
        LocalSnapshot(
            isLoaded = true,
            feed = feed,
            bookmarkedArticles = bookmarks,
        )
    }.onStart {
        emit(
            LocalSnapshot(
                isLoaded = false,
                feed = CachedNewsFeed(
                    updatedAt = "",
                    isSample = false,
                    articles = emptyList(),
                ),
                bookmarkedArticles = emptyList(),
            ),
        )
    }

    val uiState: StateFlow<NewsUiState> = combine(
        localSnapshotFlow,
        filterState,
        syncState,
    ) { localSnapshot, filters, sync ->
        buildUiState(
            localSnapshot = localSnapshot,
            filters = filters,
            sync = sync,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NewsUiState.Loading,
    )

    init {
        syncNews(isManualRefresh = false)
    }

    fun onDisplayModeSelected(mode: NewsDisplayMode) {
        filterState.update { it.copy(displayMode = mode) }
    }

    fun onCategorySelected(categoryId: String?) {
        filterState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun onSearchQueryChanged(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun onBookmarkToggle(articleUrl: String) {
        viewModelScope.launch {
            newsRepository.toggleBookmark(articleUrl)
        }
    }

    fun onRefresh() {
        if (syncState.value.isSyncing) return
        syncNews(isManualRefresh = true)
    }

    fun onRetry() {
        if (syncState.value.isSyncing) return
        syncNews(isManualRefresh = false)
    }

    fun onUserMessageShown(messageId: Long) {
        syncState.update { current ->
            if (current.userMessage?.id == messageId) {
                current.copy(userMessage = null)
            } else {
                current
            }
        }
    }

    private fun syncNews(isManualRefresh: Boolean) {
        viewModelScope.launch {
            syncState.update { current ->
                current.copy(
                    isSyncing = true,
                    isManualRefreshing = isManualRefresh,
                    lastSyncError = null,
                    userMessage = null,
                )
            }

            newsRepository.syncNewsFeed()
                .onSuccess {
                    syncState.update { current ->
                        current.copy(
                            isSyncing = false,
                            isManualRefreshing = false,
                            lastSyncError = null,
                            userMessage = null,
                        )
                    }
                }
                .onFailure { error ->
                    val readableError = error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "ニュースの取得に失敗しました。通信環境を確認してください。"
                    syncState.update { current ->
                        current.copy(
                            isSyncing = false,
                            isManualRefreshing = false,
                            lastSyncError = readableError,
                            userMessage = UserMessage(
                                id = messageIdGenerator.incrementAndGet(),
                                message = OFFLINE_CACHE_MESSAGE,
                            ),
                        )
                    }
                }
        }
    }

    private fun buildUiState(
        localSnapshot: LocalSnapshot,
        filters: FilterState,
        sync: SyncState,
    ): NewsUiState = computeUiState(
        localSnapshot = localSnapshot,
        filters = filters,
        sync = sync,
        zoneId = zoneId,
    )

    companion object {
        const val OFFLINE_CACHE_MESSAGE = "オフラインのためキャッシュを表示しています"

        internal fun computeUiState(
            localSnapshot: LocalSnapshot,
            filters: FilterState,
            sync: SyncState,
            zoneId: ZoneId,
        ): NewsUiState {
            if (!localSnapshot.isLoaded) {
                return NewsUiState.Loading
            }

            val feedArticles = localSnapshot.feed.articles.map { it.toUiModel(zoneId) }
            val bookmarkedArticles = localSnapshot.bookmarkedArticles.map { it.toUiModel(zoneId) }
            val hasCachedContent = feedArticles.isNotEmpty() || bookmarkedArticles.isNotEmpty()

            if (!hasCachedContent) {
                if (sync.isSyncing) {
                    return NewsUiState.Loading
                }
                if (sync.lastSyncError != null) {
                    return NewsUiState.Error(message = sync.lastSyncError)
                }
            }

            val activeSourceArticles = when (filters.displayMode) {
                NewsDisplayMode.ALL -> feedArticles
                NewsDisplayMode.BOOKMARKS -> bookmarkedArticles
            }

            val categories = buildCategories(activeSourceArticles)
            val effectiveCategoryId = filters.selectedCategoryId?.takeIf { id ->
                categories.any { it.id == id }
            }

            val normalizedQuery = filters.searchQuery.trim().lowercase(Locale.ROOT)
            val filteredArticles = activeSourceArticles.filter { article ->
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
                totalArticleCountInMode = activeSourceArticles.size,
                bookmarkCount = bookmarkedArticles.size,
                displayMode = filters.displayMode,
                availableCategories = categories,
                selectedCategoryId = effectiveCategoryId,
                searchQuery = filters.searchQuery,
                updatedAtLabel = localSnapshot.feed.updatedAt
                    .takeIf { it.isNotBlank() }
                    ?.let { formatTimestamp(it, zoneId) }
                    .orEmpty(),
                isRefreshing = sync.isManualRefreshing,
                userMessage = sync.userMessage,
            )
        }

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

        internal fun CachedArticle.toUiModel(zoneId: ZoneId): NewsArticleUiModel {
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
                isBookmarked = isBookmarked,
            )
        }
    }
}
