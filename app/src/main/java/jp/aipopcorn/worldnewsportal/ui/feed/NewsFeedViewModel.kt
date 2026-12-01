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
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URI
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class NewsFeedViewModel(
    private val newsRepository: NewsRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val nowProvider: () -> Instant = Instant::now,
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
    private val selectedArticleId = MutableStateFlow<String?>(null)
    private val _isInitialLocalCheckComplete = MutableStateFlow(false)
    val isInitialLocalCheckComplete: StateFlow<Boolean> = _isInitialLocalCheckComplete.asStateFlow()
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
    }.onEach {
        _isInitialLocalCheckComplete.value = true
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
        selectedArticleId,
    ) { localSnapshot, filters, sync, selectedId ->
        computeUiState(
            localSnapshot = localSnapshot,
            filters = filters,
            sync = sync,
            selectedArticleId = selectedId,
            zoneId = zoneId,
            now = nowProvider(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NewsUiState.Loading,
    )

    init {
        viewModelScope.launch {
            // Release SplashScreen as soon as local Room DB initial state is determined,
            // never waiting on Ktor network calls or timeouts.
            withTimeoutOrNull(MAX_SPLASH_HOLD_MS) {
                newsRepository.observeNewsFeed().first()
            }
            _isInitialLocalCheckComplete.value = true
        }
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

    fun onArticleSelected(articleUrl: String) {
        selectedArticleId.value = articleUrl
    }

    fun onArticleDetailDismissed() {
        selectedArticleId.value = null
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

    companion object {
        const val OFFLINE_CACHE_MESSAGE = "オフラインのためキャッシュを表示しています"
        private const val MAX_SPLASH_HOLD_MS = 1_000L

        private val DISPLAY_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MM/dd HH:mm", Locale.JAPAN)

        private val SHORT_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("M/d", Locale.JAPAN)

        private data class RegionMeta(
            val code: String,
            val label: String,
            val icon: String,
            val englishLabel: String,
        )

        // Exact 7-region taxonomy from https://worldnewsportal.aipopcorn.jp/js/config.js
        private val ORDERED_REGIONS = listOf(
            RegionMeta("us", "アメリカ", "🇺🇸", "AMERICA"),
            RegionMeta("eu", "EU", "🇪🇺", "EUROPE"),
            RegionMeta("china", "中国", "🇨🇳", "CHINA"),
            RegionMeta("sea", "東南アジア", "🌏", "SOUTHEAST ASIA"),
            RegionMeta("india", "インド", "🇮🇳", "INDIA"),
            RegionMeta("mideast", "中東", "🕌", "MIDDLE EAST"),
            RegionMeta("latam", "南米", "🌎", "SOUTH AMERICA"),
        )

        private val REGION_META_BY_CODE = ORDERED_REGIONS.associateBy { it.code }
        private val REGION_ORDER = ORDERED_REGIONS.map { it.code }

        internal fun computeUiState(
            localSnapshot: LocalSnapshot,
            filters: FilterState,
            sync: SyncState,
            selectedArticleId: String? = null,
            zoneId: ZoneId,
            now: Instant = Instant.now(),
        ): NewsUiState {
            if (!localSnapshot.isLoaded) {
                return NewsUiState.Loading
            }

            val feedArticles = localSnapshot.feed.articles.map { it.toUiModel(zoneId, now) }
            val bookmarkedArticles = localSnapshot.bookmarkedArticles.map { it.toUiModel(zoneId, now) }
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
            val selectedCategory = categories.firstOrNull { it.id == effectiveCategoryId }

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

            val (sectionEyebrow, sectionTitle) = when (filters.displayMode) {
                NewsDisplayMode.BOOKMARKS -> {
                    if (selectedCategory?.id == null) {
                        "SAVED ARTICLES" to "ブックマークした記事"
                    } else {
                        selectedCategory.englishLabel to "${selectedCategory.label}のブックマーク"
                    }
                }

                NewsDisplayMode.ALL -> {
                    if (selectedCategory?.id == null) {
                        "THE LATEST" to "世界の最新ニュース"
                    } else {
                        selectedCategory.englishLabel to "${selectedCategory.label}の最新ニュース"
                    }
                }
            }

            val selectedArticle = selectedArticleId?.let { id ->
                activeSourceArticles.firstOrNull { it.url == id }
                    ?: feedArticles.firstOrNull { it.url == id }
                    ?: bookmarkedArticles.firstOrNull { it.url == id }
            }

            return NewsUiState.Success(
                articles = filteredArticles,
                totalArticleCountInMode = activeSourceArticles.size,
                bookmarkCount = bookmarkedArticles.size,
                displayMode = filters.displayMode,
                sectionEyebrow = sectionEyebrow,
                sectionTitle = sectionTitle,
                availableCategories = categories,
                selectedCategoryId = effectiveCategoryId,
                searchQuery = filters.searchQuery,
                updatedAtLabel = localSnapshot.feed.updatedAt
                    .takeIf { it.isNotBlank() }
                    ?.let { formatTimestamp(it, zoneId) }
                    .orEmpty(),
                selectedArticle = selectedArticle,
                isRefreshing = sync.isManualRefreshing,
                userMessage = sync.userMessage,
            )
        }

        internal fun regionLabelFor(regionCode: String): String {
            return REGION_META_BY_CODE[regionCode.lowercase(Locale.ROOT)]?.label
                ?: regionCode.uppercase(Locale.ROOT)
        }

        internal fun regionIconFor(regionCode: String): String {
            return REGION_META_BY_CODE[regionCode.lowercase(Locale.ROOT)]?.icon ?: "🌐"
        }

        internal fun regionEnglishLabelFor(regionCode: String): String {
            return REGION_META_BY_CODE[regionCode.lowercase(Locale.ROOT)]?.englishLabel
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
                    icon = "🌐",
                    englishLabel = "WORLD",
                    count = articles.size,
                ),
            )
            sortedCodes.forEach { code ->
                result += NewsCategory(
                    id = code,
                    label = regionLabelFor(code),
                    icon = regionIconFor(code),
                    englishLabel = regionEnglishLabelFor(code),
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

        internal fun formatRelativeTime(
            isoTimestamp: String,
            now: Instant,
            zoneId: ZoneId,
        ): String {
            return runCatching {
                val published = Instant.parse(isoTimestamp)
                val duration = Duration.between(published, now)
                when {
                    duration.isNegative || duration.toMinutes() < 1L -> "たった今"
                    duration.toMinutes() < 60L -> "${duration.toMinutes()}分前"
                    duration.toHours() < 24L -> "${duration.toHours()}時間前"
                    duration.toDays() == 1L -> "昨日"
                    duration.toDays() < 7L -> "${duration.toDays()}日前"
                    else -> published.atZone(zoneId).format(SHORT_DATE_FORMATTER)
                }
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

        internal fun CachedArticle.toUiModel(
            zoneId: ZoneId,
            now: Instant = Instant.now(),
        ): NewsArticleUiModel {
            return NewsArticleUiModel(
                url = url,
                title = title.ifBlank { originalTitle },
                originalTitle = originalTitle,
                summary = summary.trim(),
                source = source,
                regionCode = region,
                regionLabel = regionLabelFor(region),
                regionIcon = regionIconFor(region),
                publishedAtFormatted = formatTimestamp(publishedAt, zoneId),
                relativeTimeLabel = formatRelativeTime(publishedAt, now, zoneId),
                heroImageUrl = imageUrl?.takeIf { it.isNotBlank() },
                faviconUrl = extractFaviconUrl(url),
                sourceInitials = extractSourceInitials(source),
                isBookmarked = isBookmarked,
            )
        }
    }
}
