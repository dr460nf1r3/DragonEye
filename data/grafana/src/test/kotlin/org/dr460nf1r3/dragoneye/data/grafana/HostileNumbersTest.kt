package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val LARGEST = 1_000.0

/** Anybody who can edit a dashboard chooses its numbers, and the app must be able to draw each of them. */
class HostileNumbersTest {
    @Test
    fun `a list has no negative number of entries`() {
        HOSTILE.forEach { number ->
            val options = """"options": {"maxItems": $number}"""
            listOf("""{"type": "dashlist", $options}""", """{"type": "dashlist", "limit": $number}""").forEach {
                assertCount(number, content<DashboardListContent>(it).limit)
            }
            assertCount(number, content<AlertListContent>("""{"type": "alertlist", $options}""").limit)
        }
        assertEquals(0, content<DashboardListContent>("""{"type": "dashlist", "options": {"maxItems": -1}}""").limit)
    }

    @Test
    fun `points and lines have a size that the screen can show`() {
        val opacities = listOf(null) + (0..100)
        HOSTILE.forEach { number ->
            val custom =
                """
                {"pointSize": {"fixed": $number, "min": $number, "max": $number}, "pointStrokeWidth": $number,
                 "lineWidth": $number, "fillOpacity": $number, "lineStyle": {"fill": "dash", "dash": [$number, 5]}}
                """.trimIndent()
            val fields = parsed("""{"type": "xychart", "fieldConfig": {"defaults": {"custom": $custom}}}""")

            fields.sizes().forEach { assertTrue("$number gave $it", it in 0.0..LARGEST) }
            assertTrue(number, fields.graph?.fillOpacity in opacities)
        }
    }

    @Test
    fun `an old XY chart has the same limits`() {
        HOSTILE.forEach { number ->
            val series =
                listOf(""""fixed": $number""", """"field": "size", "min": $number, "max": $number""")
                    .joinToString { """{"x": "a", "y": "b", "pointSize": {$it}}""" }
            val options = """{"seriesMapping": "manual", "series": [$series]}"""
            val panel = json("""{"type": "xychart", "pluginVersion": "10.4.0", "options": $options}""")

            val rules = PanelParser(Fixtures.names, hasLoki = true).parse(panel, PanelKey("1")).fields
            rules.overrides.flatMap { it.options.sizes() }.forEach {
                assertTrue("$number gave $it", it in 0.0..LARGEST)
            }
        }
    }

    @Test
    fun `a line without a visible dash is solid as in a browser`() {
        listOf("[-5, 5]", "[0, 0]", "[1e-9, 1e-9]", """["NaN", 5]""", "[null, 5]").forEach { dash ->
            val style = """{"lineStyle": {"fill": "dash", "dash": $dash}}"""

            assertEquals(dash, emptyList<Double>(), pointStyle(json(style))?.line?.dashes)
        }
    }

    @Test
    fun `an axis has only limits that are numbers`() {
        listOf("1e999", "-1e999", "\"NaN\"", "\"Infinity\"").forEach { number ->
            val custom = """{"axisSoftMin": $number, "axisSoftMax": $number}"""
            val options =
                parsed("""{"fieldConfig": {"defaults": {"min": $number, "max": $number, "custom": $custom}}}""")

            assertEquals(FieldOptions(), options)
        }
    }

    private fun assertCount(
        number: String,
        count: Int,
    ) = assertTrue("$number gave $count", count >= 0)

    private fun FieldOptions.sizes(): List<Double> =
        listOfNotNull(
            points?.diameter,
            points?.smallest,
            points?.largest,
            points?.outlineWidth,
            graph?.lineWidth?.toDouble(),
        ) + points?.line?.dashes.orEmpty()

    private inline fun <reified T : Any> content(panel: String): T = PanelContentParser.parse(json(panel)).cast()

    private fun parsed(panel: String): FieldOptions =
        PanelParser(Fixtures.names, hasLoki = true).parse(json(panel), PanelKey("1")).fields.defaults

    private companion object {
        val HOSTILE =
            listOf(
                "-1",
                "0",
                "-0.5",
                "1e-300",
                "2147483648",
                "-2147483649",
                "1e308",
                "-1e308",
                "1e999",
                "-1e999",
                "\"NaN\"",
                "\"-Infinity\"",
                "\"text\"",
                "null",
                "[]",
            )
    }
}
