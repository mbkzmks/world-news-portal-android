package jp.aipopcorn.worldnewsportal.data.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import jp.aipopcorn.worldnewsportal.data.api.NewsApiService
import jp.aipopcorn.worldnewsportal.data.repository.DefaultNewsRepository
import jp.aipopcorn.worldnewsportal.data.repository.NewsRepository
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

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

    singleOf(::NewsApiService)
    singleOf(::DefaultNewsRepository) bind NewsRepository::class
}
