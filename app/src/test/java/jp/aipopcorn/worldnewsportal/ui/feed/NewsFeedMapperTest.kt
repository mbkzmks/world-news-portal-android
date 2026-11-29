package jp.aipopcorn.worldnewsportal.ui.feed

import jp.aipopcorn.worldnewsportal.data.model.NewsArticle
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.buildCategories
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.extractFaviconUrl
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.extractSourceInitials
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.formatTimestamp
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.regionLabelFor
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel.Companion.toUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId

class NewsFeedMapperTest {

    private val tokyoZone = ZoneId.of("Asia/Tokyo")

    @Test
    fun formatTimestamp_convertsIsoUtcToLocalDisplay() {
        val formatted = formatTimestamp("2026-11-27T08:31:00.000Z", tokyoZone)
        assertEquals("11/27 17:31", formatted)
    }

    @Test
    fun regionLabelFor_mapsKnownAndUnknownRegions() {
        assertEquals("東南アジア", regionLabelFor("sea"))
        assertEquals("欧州", regionLabelFor("eu"))
        assertEquals("AFRICA", regionLabelFor("africa"))
    }

    @Test
    fun extractFaviconUrl_parsesHostSafely() {
        assertEquals(
            "https://www.google.com/s2/favicons?domain=www.channelnewsasia.com&sz=128",
            extractFaviconUrl("https://www.channelnewsasia.com/business/example"),
        )
        assertNull(extractFaviconUrl("not a url"))
    }

    @Test
    fun extractSourceInitials_buildsTwoLetterBadge() {
        assertEquals("CN", extractSourceInitials("CNA"))
        assertEquals("AJ", extractSourceInitials("Al Jazeera"))
        assertEquals("TN", extractSourceInitials("The New York Times"))
    }

    @Test
    fun buildCategories_includesAllAndOrderedRegionsWithCounts() {
        val articles = listOf(
            sampleArticle(url = "https://a.example/1", region = "sea"),
            sampleArticle(url = "https://a.example/2", region = "us"),
            sampleArticle(url = "https://a.example/3", region = "sea"),
        ).map { it.toUiModel(tokyoZone) }

        val categories = buildCategories(articles)

        assertEquals(3, categories.size)
        assertEquals(NewsCategory(id = null, label = "すべて", count = 3), categories[0])
        assertEquals(NewsCategory(id = "us", label = "米国", count = 1), categories[1])
        assertEquals(NewsCategory(id = "sea", label = "東南アジア", count = 2), categories[2])
    }

    private fun sampleArticle(url: String, region: String) = NewsArticle(
        url = url,
        region = region,
        source = "CNA",
        publishedAt = "2026-11-27T08:31:00.000Z",
        originalTitle = "Original Title",
        title = "タイトル",
        summary = "要約",
        translationStatus = "translated",
    )
}
