package jp.aipopcorn.worldnewsportal.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import jp.aipopcorn.worldnewsportal.data.repository.ImageCacheInfo
import jp.aipopcorn.worldnewsportal.data.repository.ImageCacheRepository
import jp.aipopcorn.worldnewsportal.data.repository.ImageCacheSizeFormatter
import jp.aipopcorn.worldnewsportal.data.repository.NewsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

class SettingsViewModel(
    private val imageCacheRepository: ImageCacheRepository,
    private val newsRepository: NewsRepository,
) : ViewModel() {

    internal data class ImageCacheUiPart(
        val info: ImageCacheInfo = ImageCacheInfo(usedBytes = 0L, maxBytes = 0L),
        val isLoading: Boolean = true,
        val isClearing: Boolean = false,
        val showConfirmDialog: Boolean = false,
    )

    internal data class ArticleActionUiPart(
        val isClearingArticles: Boolean = false,
        val showClearArticlesDialog: Boolean = false,
    )

    private val imageCachePart = MutableStateFlow(ImageCacheUiPart())
    private val articleActionPart = MutableStateFlow(ArticleActionUiPart())
    private val snackbarMessage = MutableStateFlow<SettingsMessage?>(null)
    private val messageIdGenerator = AtomicLong(0L)

    val uiState: StateFlow<SettingsUiState> = combine(
        imageCachePart,
        newsRepository.observeTotalArticleCount(),
        newsRepository.observeBookmarkedArticleCount(),
        articleActionPart,
        snackbarMessage,
    ) { imageCache, totalCount, bookmarkedCount, articleActions, message ->
        buildUiState(
            imageCache = imageCache,
            totalArticleCount = totalCount,
            bookmarkedArticleCount = bookmarkedCount,
            articleActions = articleActions,
            snackbarMessage = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    init {
        refreshCacheInfo()
    }

    fun refreshCacheInfo() {
        viewModelScope.launch {
            val info = imageCacheRepository.getCacheInfo()
            imageCachePart.update { current ->
                current.copy(
                    info = info,
                    isLoading = false,
                )
            }
        }
    }

    fun onClearCacheClick() {
        if (!uiState.value.canClearCache) return
        imageCachePart.update { it.copy(showConfirmDialog = true) }
    }

    fun onDismissConfirmDialog() {
        imageCachePart.update { it.copy(showConfirmDialog = false) }
    }

    fun onConfirmClearCache() {
        if (imageCachePart.value.isClearing) return
        imageCachePart.update {
            it.copy(
                showConfirmDialog = false,
                isClearing = true,
            )
        }

        viewModelScope.launch {
            val updatedInfo = imageCacheRepository.clearCache()
            imageCachePart.update { current ->
                current.copy(
                    info = updatedInfo,
                    isLoading = false,
                    isClearing = false,
                )
            }
            emitMessage(CACHE_CLEARED_MESSAGE)
        }
    }

    fun onClearArticlesClick() {
        if (!uiState.value.canClearArticles) return
        articleActionPart.update { it.copy(showClearArticlesDialog = true) }
    }

    fun onDismissClearArticlesDialog() {
        articleActionPart.update { it.copy(showClearArticlesDialog = false) }
    }

    fun onConfirmClearArticles() {
        if (articleActionPart.value.isClearingArticles) return
        articleActionPart.update {
            it.copy(
                showClearArticlesDialog = false,
                isClearingArticles = true,
            )
        }

        viewModelScope.launch {
            val deletedCount = newsRepository.clearUnbookmarkedArticles()
            articleActionPart.update { it.copy(isClearingArticles = false) }
            emitMessage("${deletedCount}件のキャッシュ記事を削除しました")
        }
    }

    fun onSnackbarMessageShown(messageId: Long) {
        snackbarMessage.update { current ->
            if (current?.id == messageId) null else current
        }
    }

    private fun emitMessage(text: String) {
        snackbarMessage.value = SettingsMessage(
            id = messageIdGenerator.incrementAndGet(),
            text = text,
        )
    }

    companion object {
        const val CACHE_CLEARED_MESSAGE = "画像キャッシュを削除しました"

        internal fun buildUiState(
            imageCache: ImageCacheUiPart,
            totalArticleCount: Int,
            bookmarkedArticleCount: Int,
            articleActions: ArticleActionUiPart = ArticleActionUiPart(),
            snackbarMessage: SettingsMessage? = null,
        ): SettingsUiState {
            val safeTotal = totalArticleCount.coerceAtLeast(0)
            val safeBookmarked = bookmarkedArticleCount.coerceIn(0, safeTotal)
            val unbookmarked = (safeTotal - safeBookmarked).coerceAtLeast(0)

            return SettingsUiState(
                usedBytes = imageCache.info.usedBytes,
                maxBytes = imageCache.info.maxBytes,
                cacheSizeText = ImageCacheSizeFormatter.formatUsage(
                    usedBytes = imageCache.info.usedBytes,
                    maxBytes = imageCache.info.maxBytes,
                ),
                cacheUsageRatio = imageCache.info.usageRatio,
                isLoading = imageCache.isLoading,
                isClearing = imageCache.isClearing,
                showConfirmDialog = imageCache.showConfirmDialog,
                totalArticleCount = safeTotal,
                bookmarkedArticleCount = safeBookmarked,
                unbookmarkedArticleCount = unbookmarked,
                isClearingArticles = articleActions.isClearingArticles,
                showClearArticlesDialog = articleActions.showClearArticlesDialog,
                snackbarMessage = snackbarMessage,
            )
        }
    }
}
