package jp.aipopcorn.worldnewsportal.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NewsResponse(
    @SerialName("updatedAt")
    val updatedAt: String,
    @SerialName("isSample")
    val isSample: Boolean = false,
    @SerialName("articles")
    val articles: List<NewsArticle> = emptyList(),
)

@Serializable
data class NewsArticle(
    @SerialName("url")
    val url: String,
    @SerialName("region")
    val region: String,
    @SerialName("source")
    val source: String,
    @SerialName("publishedAt")
    val publishedAt: String,
    @SerialName("originalTitle")
    val originalTitle: String,
    @SerialName("title")
    val title: String,
    @SerialName("summary")
    val summary: String,
    @SerialName("translationStatus")
    val translationStatus: String,
    @SerialName("imageUrl")
    val imageUrl: String? = null,
)
