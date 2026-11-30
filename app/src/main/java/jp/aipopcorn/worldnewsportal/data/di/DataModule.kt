package jp.aipopcorn.worldnewsportal.data.di

import androidx.room.Room
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import jp.aipopcorn.worldnewsportal.data.api.KtorNewsApiService
import jp.aipopcorn.worldnewsportal.data.api.NewsApiService
import jp.aipopcorn.worldnewsportal.data.local.AppDatabase
import jp.aipopcorn.worldnewsportal.data.local.NewsDao
import jp.aipopcorn.worldnewsportal.data.repository.CoilImageCacheRepository
import jp.aipopcorn.worldnewsportal.data.repository.DefaultNewsRepository
import jp.aipopcorn.worldnewsportal.data.repository.ImageCacheRepository
import jp.aipopcorn.worldnewsportal.data.repository.NewsRepository
import kotlinx.serialization.json.Json
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

const val IMAGE_HTTP_CLIENT_QUALIFIER = "image_http_client"

fun createNewsJson(): Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

val dataModule = module {
    single<Json> { createNewsJson() }

    single<HttpClient> {
        HttpClient(OkHttp) {
            expectSuccess = true
            install(ContentNegotiation) {
                json(get())
            }
            engine {
                config {
                    connectTimeout(15, TimeUnit.SECONDS)
                    readTimeout(15, TimeUnit.SECONDS)
                }
            }
        }
    }

    single<HttpClient>(named(IMAGE_HTTP_CLIENT_QUALIFIER)) {
        HttpClient(OkHttp) {
            expectSuccess = false
            followRedirects = true
            engine {
                config {
                    connectTimeout(15, TimeUnit.SECONDS)
                    readTimeout(15, TimeUnit.SECONDS)
                }
            }
        }
    }

    single<AppDatabase> {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME,
        ).build()
    }

    single<NewsDao> { get<AppDatabase>().newsDao() }

    singleOf(::KtorNewsApiService) bind NewsApiService::class

    single<NewsRepository> {
        DefaultNewsRepository(
            apiService = get(),
            newsDao = get(),
        )
    }

    single<ImageCacheRepository> {
        CoilImageCacheRepository(
            appContext = androidContext(),
        )
    }
}
