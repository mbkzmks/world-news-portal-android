package jp.aipopcorn.worldnewsportal.data.local

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class NewsDaoDeletionTest {

    private lateinit var database: AppDatabase
    private lateinit var newsDao: NewsDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java,
        )
            .allowMainThreadQueries()
            .build()
        newsDao = database.newsDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun deleteUnbookmarkedArticles_keepsBookmarkedArticles_andDeletesOnlyUnbookmarked() = runTest {
        val unbookmarked1 = sampleArticle(url = "https://example.com/news/1", title = "未保存記事1", feedOrder = 0)
        val bookmarked1 = sampleArticle(url = "https://example.com/news/2", title = "ブックマーク記事1", feedOrder = 1)
        val unbookmarked2 = sampleArticle(url = "https://example.com/news/3", title = "未保存記事2", feedOrder = 2)
        val bookmarked2 = sampleArticle(
            url = "https://example.com/news/4",
            title = "ブックマーク記事2",
            feedOrder = 3,
            isInLatestFeed = false,
        )
        val unbookmarked3 = sampleArticle(url = "https://example.com/news/5", title = "未保存記事3", feedOrder = 4)

        newsDao.upsertArticles(
            listOf(unbookmarked1, bookmarked1, unbookmarked2, bookmarked2, unbookmarked3),
        )
        newsDao.upsertBookmark(BookmarkEntity(articleUrl = bookmarked1.url, bookmarkedAt = 1_000L))
        newsDao.upsertBookmark(BookmarkEntity(articleUrl = bookmarked2.url, bookmarkedAt = 2_000L))

        val deletedCount = newsDao.deleteUnbookmarkedArticles()

        assertEquals(3, deletedCount)

        val remainingArticles = newsDao.getAllArticles()
        assertEquals(2, remainingArticles.size)
        assertEquals(
            listOf(
                bookmarked1.url to bookmarked1.title,
                bookmarked2.url to bookmarked2.title,
            ),
            remainingArticles.map { it.url to it.title },
        )

        val remainingBookmarks = newsDao.observeBookmarkedArticles().first()
        assertEquals(2, remainingBookmarks.size)
        assertTrue(remainingBookmarks.all { it.isBookmarked })
    }

    @Test
    fun deleteUnbookmarkedArticles_whenAllArticlesAreBookmarked_deletesNothing() = runTest {
        val articles = listOf(
            sampleArticle(url = "https://example.com/bm/1", title = "保護記事1", feedOrder = 0),
            sampleArticle(url = "https://example.com/bm/2", title = "保護記事2", feedOrder = 1),
            sampleArticle(url = "https://example.com/bm/3", title = "保護記事3", feedOrder = 2),
        )
        newsDao.upsertArticles(articles)
        articles.forEachIndexed { index, article ->
            newsDao.upsertBookmark(
                BookmarkEntity(
                    articleUrl = article.url,
                    bookmarkedAt = (index + 1) * 1_000L,
                ),
            )
        }

        val deletedCount = newsDao.deleteUnbookmarkedArticles()

        assertEquals(0, deletedCount)

        val remainingArticles = newsDao.getAllArticles()
        assertEquals(3, remainingArticles.size)
        assertEquals(
            articles.map { it.url to it.title },
            remainingArticles.map { it.url to it.title },
        )
    }

    @Test
    fun deleteUnbookmarkedArticles_whenDatabaseIsEmpty_returnsZeroWithoutError() = runTest {
        val deletedCount = newsDao.deleteUnbookmarkedArticles()

        assertEquals(0, deletedCount)
        assertTrue(newsDao.getAllArticles().isEmpty())
    }

    @Test
    fun countFlows_updateAutomatically_afterDeletion() = runTest {
        val articles = listOf(
            sampleArticle(url = "https://example.com/flow/1", title = "記事1", feedOrder = 0),
            sampleArticle(url = "https://example.com/flow/2", title = "記事2", feedOrder = 1),
            sampleArticle(url = "https://example.com/flow/3", title = "記事3", feedOrder = 2),
            sampleArticle(url = "https://example.com/flow/4", title = "記事4", feedOrder = 3),
            sampleArticle(url = "https://example.com/flow/5", title = "記事5", feedOrder = 4),
        )
        newsDao.upsertArticles(articles)
        newsDao.upsertBookmark(BookmarkEntity(articleUrl = articles[1].url, bookmarkedAt = 1_000L))
        newsDao.upsertBookmark(BookmarkEntity(articleUrl = articles[3].url, bookmarkedAt = 2_000L))

        val totalCountFlow = newsDao.observeTotalArticleCount()
        val bookmarkedCountFlow = newsDao.observeBookmarkedArticleCount()

        // Verify initial counts before deletion (total = 5, bookmarked = 2)
        assertEquals(5, totalCountFlow.first())
        assertEquals(2, bookmarkedCountFlow.first())

        // Subscribe to the active Flow before deletion to confirm automatic Room invalidation
        val nextTotalCountDeferred = async {
            totalCountFlow.first { it == 2 }
        }

        val deletedCount = newsDao.deleteUnbookmarkedArticles()
        assertEquals(3, deletedCount)

        // Verify Flow emits updated total count (2) and bookmarked count remains (2)
        assertEquals(2, nextTotalCountDeferred.await())
        assertEquals(2, bookmarkedCountFlow.first())
    }

    private fun sampleArticle(
        url: String,
        title: String,
        feedOrder: Int,
        isInLatestFeed: Boolean = true,
    ) = ArticleEntity(
        url = url,
        region = "us",
        source = "NPR News",
        publishedAt = "2026-11-29T08:00:00.000Z",
        originalTitle = "Original $title",
        title = title,
        summary = "要約: $title",
        translationStatus = "translated",
        imageUrl = null,
        isInLatestFeed = isInLatestFeed,
        feedOrder = feedOrder,
    )
}
