package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.junit.Assert.assertEquals
import org.junit.Test

class NewsOptionsTest {
    @Test
    fun `a news panel without an address has the blog of Grafana`() {
        assertEquals(NewsContent("https://grafana.com/blog/news.xml"), parsed(""))
        assertEquals(NewsContent(""), parsed(""""feedUrl": """""))
        assertEquals(NewsContent("https://example.org/feed"), parsed(""""feedUrl": "https://example.org/feed""""))
    }

    private fun parsed(options: String) =
        PanelContentParser.parse(Json.parseToJsonElement("""{"type": "news", "options": {$options}}""").jsonObject)
}
