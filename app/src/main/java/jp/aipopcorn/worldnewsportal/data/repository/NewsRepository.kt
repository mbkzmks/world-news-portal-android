package jp.aipopcorn.worldnewsportal.data.repository

import jp.aipopcorn.worldnewsportal.data.api.NewsApiService
import jp.aipopcorn.worldnewsportal.data.model.NewsResponse
import kotlinx.coroutines.CancellationException

interface NewsRepository {
    suspend fun getNewsFeed(): Result<NewsResponse>
}

class DefaultNewsRepository(
    private val apiService: NewsApiService,
) : NewsRepository {
    override suspend fun getNewsFeed(): Result<NewsResponse> {
        return try {
            Result.success(apiService.fetchNewsFeed())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
