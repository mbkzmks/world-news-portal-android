package jp.aipopcorn.worldnewsportal.data.repository

import jp.aipopcorn.worldnewsportal.ui.settings.SettingsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCacheSizeFormatterTest {

    @Test
    fun formatMegabytes_formatsZeroAndDecimalValues() {
        assertEquals("0.0 MB", ImageCacheSizeFormatter.formatMegabytes(0L))
        assertEquals("0.0 MB", ImageCacheSizeFormatter.formatMegabytes(-100L))
        assertEquals("24.5 MB", ImageCacheSizeFormatter.formatMegabytes(25_690_112L))
        assertEquals("150.0 MB", ImageCacheSizeFormatter.formatMegabytes(150L * 1024L * 1024L))
    }

    @Test
    fun formatUsage_combinesUsedAndMaxBytes() {
        val maxBytes = 150L * 1024L * 1024L
        assertEquals(
            "24.5 MB / 150.0 MB",
            ImageCacheSizeFormatter.formatUsage(25_690_112L, maxBytes),
        )
        assertEquals(
            "0.0 MB / 150.0 MB",
            ImageCacheSizeFormatter.formatUsage(0L, maxBytes),
        )
        assertEquals(
            "0.0 MB",
            ImageCacheSizeFormatter.formatUsage(0L, 0L),
        )
    }

    @Test
    fun buildUiState_computesImageAndArticleCacheStatesAccurately() {
        val maxBytes = 150L * 1024L * 1024L

        val populated = SettingsViewModel.buildUiState(
            imageCache = SettingsViewModel.ImageCacheUiPart(
                info = ImageCacheInfo(usedBytes = 25_690_112L, maxBytes = maxBytes),
                isLoading = false,
            ),
            totalArticleCount = 123,
            bookmarkedArticleCount = 5,
        )
        assertTrue(populated.canClearCache)
        assertTrue(populated.canClearArticles)
        assertEquals("24.5 MB / 150.0 MB", populated.cacheSizeText)
        assertEquals(123, populated.totalArticleCount)
        assertEquals(5, populated.bookmarkedArticleCount)
        assertEquals(118, populated.unbookmarkedArticleCount)

        val bookmarksOnly = SettingsViewModel.buildUiState(
            imageCache = SettingsViewModel.ImageCacheUiPart(
                info = ImageCacheInfo(usedBytes = 0L, maxBytes = maxBytes),
                isLoading = false,
            ),
            totalArticleCount = 5,
            bookmarkedArticleCount = 5,
        )
        assertFalse(bookmarksOnly.canClearCache)
        assertFalse(bookmarksOnly.canClearArticles)
        assertEquals("0.0 MB / 150.0 MB", bookmarksOnly.cacheSizeText)
        assertEquals(5, bookmarksOnly.totalArticleCount)
        assertEquals(5, bookmarksOnly.bookmarkedArticleCount)
        assertEquals(0, bookmarksOnly.unbookmarkedArticleCount)
    }
}
