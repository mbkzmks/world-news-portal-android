package jp.aipopcorn.worldnewsportal.data.model

import jp.aipopcorn.worldnewsportal.data.di.createNewsJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NewsModelsTest {

    private val json = createNewsJson()

    @Test
    fun decodeNewsResponse_matchesActualSchemaAndIgnoresUnknownKeys() {
        val rawJson = """
            {
              "updatedAt": "2026-11-27T08:38:01.287Z",
              "isSample": false,
              "unexpectedTopLevelField": "should-be-ignored",
              "articles": [
                {
                  "url": "https://www.channelnewsasia.com/business/china-stocks-rally-beijing-stronger-market-support-6586971",
                  "region": "sea",
                  "source": "CNA",
                  "publishedAt": "2026-11-27T08:31:00.000Z",
                  "originalTitle": "China stocks surge most in two years as Beijing vows stronger market support",
                  "title": "中国政府が市場支援の強化を誓約する中、中国株はここ2年で最も大幅に上昇",
                  "summary": "中国政府が市場への支援強化を示唆したことを受けて、中国の基準株価指数は約４％上昇し、２年以上ぶりの１日当たりの上昇幅を記録した。",
                  "translationStatus": "translated",
                  "unexpectedArticleField": 123
                }
              ]
            }
        """.trimIndent()

        val response = json.decodeFromString<NewsResponse>(rawJson)

        assertEquals("2026-11-27T08:38:01.287Z", response.updatedAt)
        assertFalse(response.isSample)
        assertEquals(1, response.articles.size)

        val article = response.articles.first()
        assertEquals(
            "https://www.channelnewsasia.com/business/china-stocks-rally-beijing-stronger-market-support-6586971",
            article.url,
        )
        assertEquals("sea", article.region)
        assertEquals("CNA", article.source)
        assertEquals("2026-11-27T08:31:00.000Z", article.publishedAt)
        assertEquals(
            "China stocks surge most in two years as Beijing vows stronger market support",
            article.originalTitle,
        )
        assertEquals(
            "中国政府が市場支援の強化を誓約する中、中国株はここ2年で最も大幅に上昇",
            article.title,
        )
        assertEquals(
            "中国政府が市場への支援強化を示唆したことを受けて、中国の基準株価指数は約４％上昇し、２年以上ぶりの１日当たりの上昇幅を記録した。",
            article.summary,
        )
        assertEquals("translated", article.translationStatus)
    }
}
