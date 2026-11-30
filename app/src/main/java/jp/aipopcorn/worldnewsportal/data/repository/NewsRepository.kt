package jp.aipopcorn.worldnewsportal.data.repository

import jp.aipopcorn.worldnewsportal.data.api.NewsApiService
import jp.aipopcorn.worldnewsportal.data.local.ArticleEntity
import jp.aipopcorn.worldnewsportal.data.local.ArticleWithBookmark
import jp.aipopcorn.worldnewsportal.data.local.FeedMetadataEntity
import jp.aipopcorn.worldnewsportal.data.local.NewsDao
import jp.aipopcorn.worldnewsportal.data.model.CachedArticle
import jp.aipopcorn.worldnewsportal.data.model.CachedNewsFeed
import jp.aipopcorn.worldnewsportal.data.model.NewsArticle
import jp.aipopcorn.worldnewsportal.data.model.NewsResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

interface NewsRepository {
    fun observeNewsFeed(): Flow<CachedNewsFeed>

    fun observeBookmarkedArticles(): Flow<List<CachedArticle>>

    fun observeTotalArticleCount(): Flow<Int>

    fun observeBookmarkedArticleCount(): Flow<Int>

    suspend fun syncNewsFeed(): Result<Unit>

    suspend fun toggleBookmark(articleUrl: String): Boolean

    suspend fun clearUnbookmarkedArticles(): Int
}

class DefaultNewsRepository(
    private val apiService: NewsApiService,
    private val newsDao: NewsDao,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) : NewsRepository {

    override fun observeNewsFeed(): Flow<CachedNewsFeed> {
        return combine(
            newsDao.observeFeedArticles(),
            newsDao.observeFeedMetadata(),
        ) { articles, metadata ->
            CachedNewsFeed(
                updatedAt = metadata?.updatedAt.orEmpty(),
                isSample = metadata?.isSample ?: false,
                articles = articles.map { it.toCachedArticle() },
            )
        }
    }

    override fun observeBookmarkedArticles(): Flow<List<CachedArticle>> {
        return newsDao.observeBookmarkedArticles().map { articles ->
            articles.map { it.toCachedArticle() }
        }
    }

    override fun observeTotalArticleCount(): Flow<Int> {
        return newsDao.observeTotalArticleCount()
    }

    override fun observeBookmarkedArticleCount(): Flow<Int> {
        return newsDao.observeBookmarkedArticleCount()
    }

    override suspend fun syncNewsFeed(): Result<Unit> {
        return try {
            val response = apiService.fetchNewsFeed()
            persistResponse(response)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun toggleBookmark(articleUrl: String): Boolean {
        return newsDao.toggleBookmark(
            articleUrl = articleUrl,
            bookmarkedAt = currentTimeMillis(),
        )
    }

    override suspend fun clearUnbookmarkedArticles(): Int {
        return newsDao.deleteUnbookmarkedArticles()
    }

    private suspend fun persistResponse(response: NewsResponse) {
        val entities = response.articles.mapIndexed { index, article ->
            article.toEntity(feedOrder = index)
        }
        val metadata = FeedMetadataEntity(
            updatedAt = response.updatedAt,
            isSample = response.isSample,
            lastSyncedAtEpochMillis = currentTimeMillis(),
        )
        newsDao.syncFeed(
            articles = entities,
            metadata = metadata,
        )
    }
}

private fun NewsArticle.toEntity(feedOrder: Int): ArticleEntity {
    return ArticleEntity(
        url = url,
        region = region,
        source = source,
        publishedAt = publishedAt,
        originalTitle = originalTitle,
        title = title,
        summary = summary,
        translationStatus = translationStatus,
        imageUrl = imageUrl,
        isInLatestFeed = true,
        feedOrder = feedOrder,
    )
}

private fun ArticleWithBookmark.toCachedArticle(): CachedArticle {
    return CachedArticle(
        url = article.url,
        region = article.region,
        source = article.source,
        publishedAt = article.publishedAt,
        originalTitle = article.originalTitle,
        title = article.title,
        summary = article.summary,
        translationStatus = article.translationStatus,
        imageUrl = article.imageUrl,
        isBookmarked = isBookmarked,
        bookmarkedAt = bookmarkedAt,
    )
}
