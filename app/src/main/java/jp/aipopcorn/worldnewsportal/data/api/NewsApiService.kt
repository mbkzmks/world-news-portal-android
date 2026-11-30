package jp.aipopcorn.worldnewsportal.data.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import jp.aipopcorn.worldnewsportal.data.model.NewsResponse

interface NewsApiService {
    suspend fun fetchNewsFeed(): NewsResponse

    companion object {
        const val NEWS_FEED_URL = "https://worldnewsportal.aipopcorn.jp/data/news.json"
    }
}

class KtorNewsApiService(
    private val httpClient: HttpClient,
) : NewsApiService {
    override suspend fun fetchNewsFeed(): NewsResponse {
        return httpClient.get(NewsApiService.NEWS_FEED_URL).body()
    }
}
