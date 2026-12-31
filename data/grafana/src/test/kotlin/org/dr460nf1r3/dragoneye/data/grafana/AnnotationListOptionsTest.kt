package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.junit.Assert.assertEquals
import org.junit.Test

class AnnotationListOptionsTest {
    @Test
    fun `reads each option of an annotations list`() {
        val options =
            $$"""
            "limit": 3, "tags": ["deploy", "$host"], "onlyFromThisDashboard": true, "onlyInTimeRange": true,
            "showUser": false, "showTime": false, "showTags": false, "navigateToPanel": false,
            "navigateBefore": "1h", "navigateAfter": "2d"
            """.trimIndent()

        val expected =
            AnnotationListContent(
                limit = 3,
                tags = listOf("deploy", "\$host"),
                isOfDashboard = true,
                isInPeriod = true,
                hasAuthor = false,
                hasTime = false,
                hasTags = false,
                isOpeningPanel = false,
                before = "1h",
                after = "2d",
            )
        assertEquals(expected, parsed(options))
    }

    @Test
    fun `an option that is missing or has another type has the value of Grafana`() {
        assertEquals(AnnotationListContent(), parsed(""))
        assertEquals(AnnotationListContent(), parsed(""""limit": "many", "showTags": 7, "navigateBefore": null"""))
    }

    /** Grafana answers a request without a limit with 100 annotations, and no list needs more than the charts. */
    @Test
    fun `the limit is not larger than the one of the charts`() {
        assertEquals(listOf(1_000, 10), listOf("100000", "0").map { parsed(""""limit": $it""").limit })
    }

    private fun parsed(options: String) =
        PanelContentParser.parse(
            Json.parseToJsonElement("""{"type": "annolist", "options": {$options}}""").jsonObject,
        ) as AnnotationListContent
}
