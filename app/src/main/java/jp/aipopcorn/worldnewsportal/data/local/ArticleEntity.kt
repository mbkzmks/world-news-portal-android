package jp.aipopcorn.worldnewsportal.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey
    val url: String,
    val region: String,
    val source: String,
    val publishedAt: String,
    val originalTitle: String,
    val title: String,
    val summary: String,
    val translationStatus: String,
    val imageUrl: String?,
    val isInLatestFeed: Boolean,
    val feedOrder: Int,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey
    val articleUrl: String,
    val bookmarkedAt: Long,
)

@Entity(tableName = "feed_metadata")
data class FeedMetadataEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val updatedAt: String,
    val isSample: Boolean,
    val lastSyncedAtEpochMillis: Long,
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}

data class ArticleWithBookmark(
    @Embedded
    val article: ArticleEntity,
    @ColumnInfo(name = "isBookmarked")
    val isBookmarked: Boolean,
    @ColumnInfo(name = "bookmarkedAt")
    val bookmarkedAt: Long?,
)
