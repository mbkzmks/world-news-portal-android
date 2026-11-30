package jp.aipopcorn.worldnewsportal.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {

    @Query(
        """
        SELECT articles.*,
               CASE WHEN bookmarks.articleUrl IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked,
               bookmarks.bookmarkedAt AS bookmarkedAt
        FROM articles
        LEFT JOIN bookmarks ON articles.url = bookmarks.articleUrl
        WHERE articles.isInLatestFeed = 1
        ORDER BY articles.feedOrder ASC, articles.publishedAt DESC
        """,
    )
    fun observeFeedArticles(): Flow<List<ArticleWithBookmark>>

    @Query(
        """
        SELECT articles.*,
               1 AS isBookmarked,
               bookmarks.bookmarkedAt AS bookmarkedAt
        FROM articles
        INNER JOIN bookmarks ON articles.url = bookmarks.articleUrl
        ORDER BY bookmarks.bookmarkedAt DESC
        """,
    )
    fun observeBookmarkedArticles(): Flow<List<ArticleWithBookmark>>

    @Query("SELECT * FROM articles ORDER BY feedOrder ASC, publishedAt DESC")
    suspend fun getAllArticles(): List<ArticleEntity>

    @Query("SELECT * FROM feed_metadata WHERE id = :id LIMIT 1")
    fun observeFeedMetadata(id: Int = FeedMetadataEntity.SINGLETON_ID): Flow<FeedMetadataEntity?>

    @Query("SELECT COUNT(*) FROM articles")
    fun observeTotalArticleCount(): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM articles
        INNER JOIN bookmarks ON articles.url = bookmarks.articleUrl
        """,
    )
    fun observeBookmarkedArticleCount(): Flow<Int>

    @Query(
        """
        DELETE FROM articles
        WHERE url NOT IN (SELECT articleUrl FROM bookmarks)
        """,
    )
    suspend fun deleteUnbookmarkedArticles(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE articleUrl = :articleUrl)")
    suspend fun isBookmarked(articleUrl: String): Boolean

    @Query("UPDATE articles SET isInLatestFeed = 0")
    suspend fun markAllArticlesNotInLatestFeed()

    @Upsert
    suspend fun upsertArticles(articles: List<ArticleEntity>)

    @Query(
        """
        DELETE FROM articles
        WHERE isInLatestFeed = 0
          AND url NOT IN (SELECT articleUrl FROM bookmarks)
        """,
    )
    suspend fun deleteStaleUnbookmarkedArticles()

    @Upsert
    suspend fun upsertFeedMetadata(metadata: FeedMetadataEntity)

    @Upsert
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE articleUrl = :articleUrl")
    suspend fun deleteBookmark(articleUrl: String)

    @Query("DELETE FROM articles WHERE url = :articleUrl AND isInLatestFeed = 0")
    suspend fun deleteOrphanArticleIfRemovedFromFeed(articleUrl: String)

    @Transaction
    suspend fun syncFeed(
        articles: List<ArticleEntity>,
        metadata: FeedMetadataEntity,
    ) {
        markAllArticlesNotInLatestFeed()
        upsertArticles(articles)
        deleteStaleUnbookmarkedArticles()
        upsertFeedMetadata(metadata)
    }

    @Transaction
    suspend fun toggleBookmark(
        articleUrl: String,
        bookmarkedAt: Long,
    ): Boolean {
        return if (isBookmarked(articleUrl)) {
            deleteBookmark(articleUrl)
            deleteOrphanArticleIfRemovedFromFeed(articleUrl)
            false
        } else {
            upsertBookmark(
                BookmarkEntity(
                    articleUrl = articleUrl,
                    bookmarkedAt = bookmarkedAt,
                ),
            )
            true
        }
    }
}
