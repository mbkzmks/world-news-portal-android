package jp.aipopcorn.worldnewsportal.data.repository

import android.content.Context
import coil3.SingletonImageLoader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class ImageCacheInfo(
    val usedBytes: Long,
    val maxBytes: Long,
) {
    val usageRatio: Float
        get() = if (maxBytes > 0L) {
            (usedBytes.toFloat() / maxBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

interface ImageCacheRepository {
    suspend fun getCacheInfo(): ImageCacheInfo

    suspend fun clearCache(): ImageCacheInfo
}

class CoilImageCacheRepository(
    private val appContext: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ImageCacheRepository {

    override suspend fun getCacheInfo(): ImageCacheInfo = withContext(ioDispatcher) {
        readCacheInfo()
    }

    override suspend fun clearCache(): ImageCacheInfo = withContext(ioDispatcher) {
        val imageLoader = SingletonImageLoader.get(appContext)
        imageLoader.diskCache?.clear()
        imageLoader.memoryCache?.clear()
        readCacheInfo()
    }

    private fun readCacheInfo(): ImageCacheInfo {
        val diskCache = SingletonImageLoader.get(appContext).diskCache
        return ImageCacheInfo(
            usedBytes = diskCache?.size ?: 0L,
            maxBytes = diskCache?.maxSize ?: 0L,
        )
    }
}

object ImageCacheSizeFormatter {
    private const val BYTES_PER_MB = 1024.0 * 1024.0

    fun formatMegabytes(bytes: Long): String {
        if (bytes <= 0L) return "0.0 MB"
        val megabytes = bytes / BYTES_PER_MB
        return String.format(Locale.US, "%.1f MB", megabytes)
    }

    fun formatUsage(usedBytes: Long, maxBytes: Long): String {
        val usedText = formatMegabytes(usedBytes)
        return if (maxBytes > 0L) {
            "$usedText / ${formatMegabytes(maxBytes)}"
        } else {
            usedText
        }
    }
}
