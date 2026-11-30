package jp.aipopcorn.worldnewsportal.data.repository

import jp.aipopcorn.worldnewsportal.data.api.NewsApiService
import jp.aipopcorn.worldnewsportal.data.local.ArticleEntity
import jp.aipopcorn.worldnewsportal.data.local.ArticleWithBookmark
import jp.aipopcorn.worldnewsportal.data.local.BookmarkEntity
import jp.aipopcorn.worldnewsportal.data.local.FeedMetadataEntity
import jp.aipopcorn.worldnewsportal.data.local.NewsDao
import jp.aipopcorn.worldnewsportal.data.model.NewsArticle
import jp.aipopcorn.worldnewsportal.data.model.NewsResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class DefaultNewsRepositoryTest {

    @Test
    fun syncNewsFeed_preservesBookmarksAndRetainsBookmarkedArticlesRemovedFromRemote() = runBlocking {
        val fakeApi = FakeNewsApiService()
        val fakeDao = InMemoryNewsDao()
        var now = 1_000L
        val repository = DefaultNewsRepository(
            apiService = fakeApi,
            newsDao = fakeDao,
            currentTimeMillis = { now },
        )

        // Initial remote sync with articles A and B
        fakeApi.nextResult = Result.success(
            NewsResponse(
                updatedAt = "2026-11-29T01:00:00.000Z",
                isSample = false,
                articles = listOf(
                    sampleArticle(url = "https://example.com/a", title = "記事A"),
                    sampleArticle(url = "https://example.com/b", title = "記事B"),
                ),
            ),
        )
        assertTrue(repository.syncNewsFeed().isSuccess)

        // Bookmark article A
        now = 2_000L
        assertTrue(repository.toggleBookmark("https://example.com/a"))

        // Second sync: article A disappeared from news.json, B updated, C added
        now = 3_000L
        fakeApi.nextResult = Result.success(
            NewsResponse(
                updatedAt = "2026-11-29T02:00:00.000Z",
                isSample = false,
                articles = listOf(
                    sampleArticle(url = "https://example.com/b", title = "記事B(更新)"),
                    sampleArticle(url = "https://example.com/c", title = "記事C"),
                ),
            ),
        )
        assertTrue(repository.syncNewsFeed().isSuccess)

        // Feed shows only latest articles (B updated, C)
        val feed = repository.observeNewsFeed().first()
        assertEquals("2026-11-29T02:00:00.000Z", feed.updatedAt)
        assertEquals(listOf("https://example.com/b", "https://example.com/c"), feed.articles.map { it.url })
        assertEquals("記事B(更新)", feed.articles.first().title)

        // Bookmarks still retain article A even though it disappeared from remote feed
        val bookmarks = repository.observeBookmarkedArticles().first()
        assertEquals(1, bookmarks.size)
        assertEquals("https://example.com/a", bookmarks.first().url)
        assertTrue(bookmarks.first().isBookmarked)

        // Unbookmarking article A removes it from bookmarks and cleans up orphan article
        assertFalse(repository.toggleBookmark("https://example.com/a"))
        assertTrue(repository.observeBookmarkedArticles().first().isEmpty())
        assertFalse(fakeDao.containsArticle("https://example.com/a"))
    }

    @Test
    fun syncNewsFeed_keepsBookmarkFlagTrueWhenArticleRemainsInRefreshedFeed() = runBlocking {
        val fakeApi = FakeNewsApiService()
        val fakeDao = InMemoryNewsDao()
        val repository = DefaultNewsRepository(
            apiService = fakeApi,
            newsDao = fakeDao,
            currentTimeMillis = { 5_000L },
        )

        val response = NewsResponse(
            updatedAt = "2026-11-29T01:00:00.000Z",
            isSample = false,
            articles = listOf(
                sampleArticle(url = "https://example.com/a", title = "記事A"),
            ),
        )
        fakeApi.nextResult = Result.success(response)
        repository.syncNewsFeed()

        assertTrue(repository.toggleBookmark("https://example.com/a"))

        // Re-sync same article with updated title
        fakeApi.nextResult = Result.success(
            response.copy(
                updatedAt = "2026-11-29T03:00:00.000Z",
                articles = listOf(
                    sampleArticle(url = "https://example.com/a", title = "記事A(改訂)"),
                ),
            ),
        )
        assertTrue(repository.syncNewsFeed().isSuccess)

        val feed = repository.observeNewsFeed().first()
        assertEquals(1, feed.articles.size)
        assertEquals("記事A(改訂)", feed.articles.first().title)
        assertTrue(feed.articles.first().isBookmarked)
    }

    @Test
    fun syncNewsFeed_preservesCachedFeedWhenOfflineErrorOccurs() = runBlocking {
        val fakeApi = FakeNewsApiService()
        val fakeDao = InMemoryNewsDao()
        val repository = DefaultNewsRepository(
            apiService = fakeApi,
            newsDao = fakeDao,
            currentTimeMillis = { 10_000L },
        )

        fakeApi.nextResult = Result.success(
            NewsResponse(
                updatedAt = "2026-11-29T01:00:00.000Z",
                isSample = false,
                articles = listOf(sampleArticle(url = "https://example.com/a", title = "キャッシュ記事")),
            ),
        )
        assertTrue(repository.syncNewsFeed().isSuccess)

        // Simulate offline failure on subsequent refresh
        fakeApi.nextResult = Result.failure(IOException("Offline"))
        val syncResult = repository.syncNewsFeed()
        assertTrue(syncResult.isFailure)

        // Cached feed remains intact in SSOT Flow
        val cachedFeed = repository.observeNewsFeed().first()
        assertEquals(1, cachedFeed.articles.size)
        assertEquals("キャッシュ記事", cachedFeed.articles.first().title)
    }

    @Test
    fun clearUnbookmarkedArticles_deletesOnlyUnbookmarkedAndUpdatesCountFlows() = runBlocking {
        val fakeApi = FakeNewsApiService()
        val fakeDao = InMemoryNewsDao()
        val repository = DefaultNewsRepository(
            apiService = fakeApi,
            newsDao = fakeDao,
            currentTimeMillis = { 20_000L },
        )

        fakeApi.nextResult = Result.success(
            NewsResponse(
                updatedAt = "2026-11-29T04:00:00.000Z",
                isSample = false,
                articles = listOf(
                    sampleArticle(url = "https://example.com/1", title = "記事1"),
                    sampleArticle(url = "https://example.com/2", title = "記事2"),
                    sampleArticle(url = "https://example.com/3", title = "記事3"),
                ),
            ),
        )
        assertTrue(repository.syncNewsFeed().isSuccess)
        assertTrue(repository.toggleBookmark("https://example.com/2"))

        assertEquals(3, repository.observeTotalArticleCount().first())
        assertEquals(1, repository.observeBookmarkedArticleCount().first())

        val deletedCount = repository.clearUnbookmarkedArticles()
        assertEquals(2, deletedCount)
        assertEquals(1, repository.observeTotalArticleCount().first())
        assertEquals(1, repository.observeBookmarkedArticleCount().first())

        val remainingBookmarks = repository.observeBookmarkedArticles().first()
        assertEquals(listOf("https://example.com/2"), remainingBookmarks.map { it.url })
    }

    private fun sampleArticle(url: String, title: String) = NewsArticle(
        url = url,
        region = "sea",
        source = "CNA",
        publishedAt = "2026-11-29T01:00:00.000Z",
        originalTitle = "Original $title",
        title = title,
        summary = "要約 $title",
        translationStatus = "translated",
    )

    private class FakeNewsApiService : NewsApiService {
        var nextResult: Result<NewsResponse> = Result.failure(IllegalStateException("Unset"))

        override suspend fun fetchNewsFeed(): NewsResponse {
            return nextResult.getOrThrow()
        }
    }

    private class InMemoryNewsDao : NewsDao {
        private val articlesState = MutableStateFlow<Map<String, ArticleEntity>>(emptyMap())
        private val bookmarksState = MutableStateFlow<Map<String, BookmarkEntity>>(emptyMap())
        private val metadataState = MutableStateFlow<FeedMetadataEntity?>(null)

        fun containsArticle(url: String): Boolean = articlesState.value.containsKey(url)

        override fun observeFeedArticles(): Flow<List<ArticleWithBookmark>> {
            return combine(articlesState, bookmarksState) { articles, bookmarks ->
                articles.values
                    .filter { it.isInLatestFeed }
                    .sortedWith(compareBy<ArticleEntity> { it.feedOrder }.thenByDescending { it.publishedAt })
                    .map { article ->
                        val bookmark = bookmarks[article.url]
                        ArticleWithBookmark(
                            article = article,
                            isBookmarked = bookmark != null,
                            bookmarkedAt = bookmark?.bookmarkedAt,
                        )
                    }
            }
        }

        override fun observeBookmarkedArticles(): Flow<List<ArticleWithBookmark>> {
            return combine(articlesState, bookmarksState) { articles, bookmarks ->
                bookmarks.values
                    .sortedByDescending { it.bookmarkedAt }
                    .mapNotNull { bookmark ->
                        articles[bookmark.articleUrl]?.let { article ->
                            ArticleWithBookmark(
                                article = article,
                                isBookmarked = true,
                                bookmarkedAt = bookmark.bookmarkedAt,
                            )
                        }
                    }
            }
        }

        override suspend fun getAllArticles(): List<ArticleEntity> {
            return articlesState.value.values
                .sortedWith(compareBy<ArticleEntity> { it.feedOrder }.thenByDescending { it.publishedAt })
        }

        override fun observeFeedMetadata(id: Int): Flow<FeedMetadataEntity?> = metadataState

        override fun observeTotalArticleCount(): Flow<Int> {
            return articlesState.map { it.size }
        }

        override fun observeBookmarkedArticleCount(): Flow<Int> {
            return combine(articlesState, bookmarksState) { articles, bookmarks ->
                bookmarks.keys.count { it in articles }
            }
        }

        override suspend fun deleteUnbookmarkedArticles(): Int {
            val bookmarkedUrls = bookmarksState.value.keys
            val before = articlesState.value.size
            articlesState.value = articlesState.value.filterKeys { it in bookmarkedUrls }
            return before - articlesState.value.size
        }

        override suspend fun isBookmarked(articleUrl: String): Boolean {
            return bookmarksState.value.containsKey(articleUrl)
        }

        override suspend fun markAllArticlesNotInLatestFeed() {
            articlesState.value = articlesState.value.mapValues { (_, entity) ->
                entity.copy(isInLatestFeed = false)
            }
        }

        override suspend fun upsertArticles(articles: List<ArticleEntity>) {
            val updated = articlesState.value.toMutableMap()
            articles.forEach { updated[it.url] = it }
            articlesState.value = updated
        }

        override suspend fun deleteStaleUnbookmarkedArticles() {
            val bookmarkedUrls = bookmarksState.value.keys
            articlesState.value = articlesState.value.filterValues { entity ->
                entity.isInLatestFeed || entity.url in bookmarkedUrls
            }
        }

        override suspend fun upsertFeedMetadata(metadata: FeedMetadataEntity) {
            metadataState.value = metadata
        }

        override suspend fun upsertBookmark(bookmark: BookmarkEntity) {
            bookmarksState.value = bookmarksState.value + (bookmark.articleUrl to bookmark)
        }

        override suspend fun deleteBookmark(articleUrl: String) {
            bookmarksState.value = bookmarksState.value - articleUrl
        }

        override suspend fun deleteOrphanArticleIfRemovedFromFeed(articleUrl: String) {
            val article = articlesState.value[articleUrl]
            if (article != null && !article.isInLatestFeed) {
                articlesState.value = articlesState.value - articleUrl
            }
        }
    }
}
