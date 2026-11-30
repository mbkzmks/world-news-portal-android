package jp.aipopcorn.worldnewsportal

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import io.ktor.client.HttpClient
import jp.aipopcorn.worldnewsportal.data.di.IMAGE_HTTP_CLIENT_QUALIFIER
import jp.aipopcorn.worldnewsportal.data.di.dataModule
import jp.aipopcorn.worldnewsportal.ui.feed.feedModule
import jp.aipopcorn.worldnewsportal.ui.settings.settingsModule
import okio.Path.Companion.toOkioPath
import org.koin.android.ext.android.getKoin
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named

class WorldNewsApplication : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@WorldNewsApplication)
            modules(dataModule, feedModule, settingsModule)
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                // Intentionally omit CacheControlCacheStrategy so Coil 3 keeps its
                // default disk-cache-first behavior even when external image servers
                // return Cache-Control: no-cache or short max-age headers.
                add(
                    KtorNetworkFetcherFactory(
                        httpClient = {
                            getKoin().get<HttpClient>(named(IMAGE_HTTP_CLIENT_QUALIFIER))
                        },
                    ),
                )
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, MEMORY_CACHE_PERCENT)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve(IMAGE_CACHE_DIR_NAME).toOkioPath())
                    .maxSizeBytes(DISK_CACHE_MAX_BYTES)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }

    companion object {
        private const val IMAGE_CACHE_DIR_NAME = "image_cache"
        private const val MEMORY_CACHE_PERCENT = 0.25
        private const val DISK_CACHE_MAX_BYTES = 150L * 1024L * 1024L // 150 MB
    }
}
