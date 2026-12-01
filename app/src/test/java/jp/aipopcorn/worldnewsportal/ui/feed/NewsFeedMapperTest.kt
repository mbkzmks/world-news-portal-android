package jp.aipopcorn.worldnewsportal.ui.feed

import jp.aipopcorn.worldnewsportal.data.model.CachedArticle
import jp.aipopcorn.worldnewsportal.data.model.CachedNewsFeed
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.OFFLINE_CACHE_MESSAGE
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.buildCategories
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.computeUiState
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.extractFaviconUrl
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.extractSourceInitials
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.formatRelativeTime
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.formatTimestamp
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.regionLabelFor
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.toUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class NewsFeedMapperTest {

    private val tokyoZone = ZoneId.of("Asia/Tokyo")
    private val fixedNow = Instant.parse("2026-11-30T00:00:00.000Z")

    @Test
    fun formatTimestamp_convertsIsoUtcToLocalDisplay() {
        val formatted = formatTimestamp("2026-11-27T08:31:00.000Z", tokyoZone)
        assertEquals("11/27 17:31", formatted)
    }

    @Test
    fun formatRelativeTime_formatsJapaneseRelativeStrings() {
        assertEquals("たった今", formatRelativeTime("2026-11-29T23:59:30.000Z", fixedNow, tokyoZone))
        assertEquals("15分前", formatRelativeTime("2026-11-29T23:45:00.000Z", fixedNow, tokyoZone))
        assertEquals("2時間前", formatRelativeTime("2026-11-29T22:00:00.000Z", fixedNow, tokyoZone))
        assertEquals("昨日", formatRelativeTime("2026-11-28T20:00:00.000Z", fixedNow, tokyoZone))
        assertEquals("3日前", formatRelativeTime("2026-11-27T00:00:00.000Z", fixedNow, tokyoZone))
        assertEquals("11/20", formatRelativeTime("2026-11-20T00:00:00.000Z", fixedNow, tokyoZone))
    }

    @Test
    fun regionLabelFor_mapsWebPortalRegionsAndUnknownFallback() {
        assertEquals("アメリカ", regionLabelFor("us"))
        assertEquals("EU", regionLabelFor("eu"))
        assertEquals("中国", regionLabelFor("china"))
        assertEquals("東南アジア", regionLabelFor("sea"))
        assertEquals("インド", regionLabelFor("india"))
        assertEquals("中東", regionLabelFor("mideast"))
        assertEquals("南米", regionLabelFor("latam"))
        assertEquals("AFRICA", regionLabelFor("africa"))
    }

    @Test
    fun extractFaviconUrl_parsesHostSafely() {
        assertEquals(
            "https://www.google.com/s2/favicons?domain=www.channelnewsasia.com&sz=128",
            extractFaviconUrl("https://www.channelnewsasia.com/business/example"),
        )
        assertNull(extractFaviconUrl("not a url"))
    }

    @Test
    fun extractSourceInitials_buildsTwoLetterBadge() {
        assertEquals("CN", extractSourceInitials("CNA"))
        assertEquals("AJ", extractSourceInitials("Al Jazeera"))
        assertEquals("TN", extractSourceInitials("The New York Times"))
    }

    @Test
    fun buildCategories_includesAllAndOrderedWebRegionsWithCounts() {
        val articles = listOf(
            sampleArticle(url = "https://a.example/1", region = "sea"),
            sampleArticle(url = "https://a.example/2", region = "us"),
            sampleArticle(url = "https://a.example/3", region = "sea"),
        ).map { it.toUiModel(tokyoZone, fixedNow) }

        val categories = buildCategories(articles)

        assertEquals(3, categories.size)
        assertEquals(
            NewsCategory(id = null, label = "すべて", icon = "🌐", englishLabel = "WORLD", count = 3),
            categories[0],
        )
        assertEquals(
            NewsCategory(id = "us", label = "アメリカ", icon = "🇺🇸", englishLabel = "AMERICA", count = 1),
            categories[1],
        )
        assertEquals(
            NewsCategory(id = "sea", label = "東南アジア", icon = "🌏", englishLabel = "SOUTHEAST ASIA", count = 2),
            categories[2],
        )
    }

    @Test
    fun computeUiState_showsCachedArticlesWithOfflineSnackbarWhenSyncFails() {
        val cachedArticle = sampleArticle(url = "https://a.example/1", region = "sea", isBookmarked = true)
        val state = computeUiState(
            localSnapshot = NewsFeedViewModel.LocalSnapshot(
                isLoaded = true,
                feed = CachedNewsFeed(
                    updatedAt = "2026-11-27T08:38:01.287Z",
                    isSample = false,
                    articles = listOf(cachedArticle),
                ),
                bookmarkedArticles = listOf(cachedArticle),
            ),
            filters = NewsFeedViewModel.FilterState(),
            sync = NewsFeedViewModel.SyncState(
                isSyncing = false,
                isManualRefreshing = false,
                lastSyncError = "No network",
                userMessage = UserMessage(id = 1L, message = OFFLINE_CACHE_MESSAGE),
            ),
            zoneId = tokyoZone,
            now = fixedNow,
        )

        assertTrue(state is NewsUiState.Success)
        val success = state as NewsUiState.Success
        assertEquals(1, success.articles.size)
        assertEquals(OFFLINE_CACHE_MESSAGE, success.userMessage?.message)
        assertEquals("11/27 17:38", success.updatedAtLabel)
        assertEquals("THE LATEST", success.sectionEyebrow)
        assertEquals("世界の最新ニュース", success.sectionTitle)
    }

    @Test
    fun computeUiState_showsFullScreenErrorOnlyWhenCacheIsEmptyAndSyncFails() {
        val state = computeUiState(
            localSnapshot = NewsFeedViewModel.LocalSnapshot(
                isLoaded = true,
                feed = CachedNewsFeed(updatedAt = "", isSample = false, articles = emptyList()),
                bookmarkedArticles = emptyList(),
            ),
            filters = NewsFeedViewModel.FilterState(),
            sync = NewsFeedViewModel.SyncState(
                isSyncing = false,
                isManualRefreshing = false,
                lastSyncError = "Offline error",
                userMessage = UserMessage(id = 1L, message = OFFLINE_CACHE_MESSAGE),
            ),
            zoneId = tokyoZone,
            now = fixedNow,
        )

        assertEquals(NewsUiState.Error("Offline error"), state)
    }

    @Test
    fun computeUiState_appliesCategoryAndSearchFiltersWithinBookmarkMode() {
        val feedArticle = sampleArticle(url = "https://a.example/feed", region = "eu", title = "欧州経済")
        val bookmarkedUs = sampleArticle(
            url = "https://a.example/bm-us",
            region = "us",
            title = "米国AI規制",
            isBookmarked = true,
        )
        val bookmarkedSea = sampleArticle(
            url = "https://a.example/bm-sea",
            region = "sea",
            title = "東南アジア半導体",
            isBookmarked = true,
        )

        val state = computeUiState(
            localSnapshot = NewsFeedViewModel.LocalSnapshot(
                isLoaded = true,
                feed = CachedNewsFeed(
                    updatedAt = "2026-11-27T08:38:01.287Z",
                    isSample = false,
                    articles = listOf(feedArticle),
                ),
                bookmarkedArticles = listOf(bookmarkedUs, bookmarkedSea),
            ),
            filters = NewsFeedViewModel.FilterState(
                displayMode = NewsDisplayMode.BOOKMARKS,
                selectedCategoryId = "us",
                searchQuery = "AI",
            ),
            sync = NewsFeedViewModel.SyncState(isSyncing = false),
            zoneId = tokyoZone,
            now = fixedNow,
        )

        assertTrue(state is NewsUiState.Success)
        val success = state as NewsUiState.Success
        assertEquals(NewsDisplayMode.BOOKMARKS, success.displayMode)
        assertEquals(2, success.bookmarkCount)
        assertEquals(1, success.articles.size)
        assertEquals("https://a.example/bm-us", success.articles.first().url)
        assertEquals("AMERICA", success.sectionEyebrow)
        assertEquals("アメリカのブックマーク", success.sectionTitle)
        assertEquals(listOf(null, "us", "sea"), success.availableCategories.map { it.id })
    }

    @Test
    fun computeUiState_derivesSelectedArticleLiveFromRoomSnapshotForBookmarkSync() {
        val url = "https://a.example/live-sync"
        val unsavedArticle = sampleArticle(url = url, region = "sea", title = "同期検証記事", isBookmarked = false)
        val savedArticle = unsavedArticle.copy(isBookmarked = true)

        val beforeToggle = computeUiState(
            localSnapshot = NewsFeedViewModel.LocalSnapshot(
                isLoaded = true,
                feed = CachedNewsFeed(
                    updatedAt = "2026-11-30T00:00:00.000Z",
                    isSample = false,
                    articles = listOf(unsavedArticle),
                ),
                bookmarkedArticles = emptyList(),
            ),
            filters = NewsFeedViewModel.FilterState(),
            sync = NewsFeedViewModel.SyncState(isSyncing = false),
            selectedArticleId = url,
            zoneId = tokyoZone,
            now = fixedNow,
        ) as NewsUiState.Success

        assertEquals(url, beforeToggle.selectedArticle?.url)
        assertEquals(false, beforeToggle.selectedArticle?.isBookmarked)

        // Room emits updated bookmark state while sheet remains open with the same selectedArticleId
        val afterToggle = computeUiState(
            localSnapshot = NewsFeedViewModel.LocalSnapshot(
                isLoaded = true,
                feed = CachedNewsFeed(
                    updatedAt = "2026-11-30T00:00:00.000Z",
                    isSample = false,
                    articles = listOf(savedArticle),
                ),
                bookmarkedArticles = listOf(savedArticle),
            ),
            filters = NewsFeedViewModel.FilterState(),
            sync = NewsFeedViewModel.SyncState(isSyncing = false),
            selectedArticleId = url,
            zoneId = tokyoZone,
            now = fixedNow,
        ) as NewsUiState.Success

        assertEquals(url, afterToggle.selectedArticle?.url)
        assertEquals(true, afterToggle.selectedArticle?.isBookmarked)
    }

    private fun sampleArticle(
        url: String,
        region: String,
        title: String = "タイトル",
        isBookmarked: Boolean = false,
    ) = CachedArticle(
        url = url,
        region = region,
        source = "CNA",
        publishedAt = "2026-11-27T08:31:00.000Z",
        originalTitle = "Original Title",
        title = title,
        summary = "要約",
        translationStatus = "translated",
        isBookmarked = isBookmarked,
    )
}
