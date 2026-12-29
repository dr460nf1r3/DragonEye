package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Mapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Series
import org.junit.Assert.assertEquals
import org.junit.Test

class XyChartOptionsTest {
    private val complete = """"frame": ${matcher(id = "byIndex", options = "1")}, "x": ${byName("load")}, "y": ${byName(
        "heat",
    )}"""

    @Test
    fun `reads where the values of a series come from`() {
        val series =
            """{"name": {"fixed": "Room"}, $complete, "size": ${byName("people")}, "color": ${byName("noise")}}"""

        val content = parse(""""mapping": "manual", "series": [$series]""")

        val expected =
            Series(
                name = "Room",
                frame = 1,
                x = Matcher.ByName("load"),
                y = Matcher.ByName("heat"),
                size = Matcher.ByName("people"),
                color = Matcher.ByName("noise"),
            )
        assertEquals(Mapping.MANUAL to listOf(expected), content.mapping to content.series)
    }

    @Test
    fun `an automatic chart without entries has one for all fields`() {
        listOf("", """"mapping": "auto", "series": []""", """"mapping": "auto", "series": [{}]""").forEach { options ->
            val content = parse(options)
            assertEquals(options, Mapping.AUTO to listOf(Series()), content.mapping to content.series)
        }
    }

    @Test
    fun `an entry that finds no field in Grafana is left out`() {
        val byName = """"frame": ${matcher(id = "byName", options = "\"A\"")}"""
        val unusable =
            listOf(
                "{}",
                """{"x": ${byName("load")}, "y": ${byName("heat")}}""",
                """{"frame": ${matcher(id = "byIndex", options = "0")}, "y": ${byName("heat")}}""",
                """{$byName, "x": ${byName("load")}, "y": ${byName("heat")}}""",
                """{$complete, "x": ${matcher(id = "unknown", options = "1")}}""",
            )

        unusable.forEach { entry ->
            assertEquals(entry, emptyList<Series>(), parse(""""mapping": "manual", "series": [$entry]""").series)
        }
        assertEquals(emptyList<Series>(), parse(""""series": [{$byName}]""").series)
        assertEquals(1, parse(""""mapping": "manual", "series": [{$complete}, {}]""").series.size)
    }

    @Test
    fun `reads how the points of a field look`() {
        val custom =
            """
            {"show": "points+lines", "pointShape": "square", "pointSize": {"fixed": 7, "min": 2, "max": 40},
             "pointStrokeWidth": 3, "lineStyle": {"fill": "dash", "dash": [10, 5]}}
            """.trimIndent()

        val expected =
            PointStyle(
                marks = PointStyle.Marks.POINTS_AND_LINES,
                shape = PointStyle.Shape.SQUARE,
                diameter = 7.0,
                smallest = 2.0,
                largest = 40.0,
                outlineWidth = 3.0,
                line = PointStyle.Line(listOf(10.0, 5.0)),
            )
        assertEquals(expected, styleOf(custom))
        assertEquals(null, styleOf("""{"lineWidth": 3}"""))
    }

    @Test
    fun `a line without lengths has the dashes of Grafana`() {
        val lines =
            mapOf(
                """{"fill": "solid"}""" to PointStyle.Line(emptyList()),
                """{"fill": "dash"}""" to PointStyle.Line(listOf(10.0, 10.0)),
                """{"fill": "dot", "dash": [0, 6]}""" to PointStyle.Line(listOf(0.0, 6.0), isDotted = true),
            )

        assertEquals(lines, lines.mapValues { (style, _) -> styleOf("""{"lineStyle": $style}""")?.line })
    }

    @Test
    fun `the default of an axis is any field with numbers`() {
        val series = """{"x": ${matcher(id = "byType", options = "\"number\"")}}"""

        assertEquals(Matcher.ByType(ColumnType.NUMBER), parse(""""series": [$series]""").series.single().x)
    }

    private fun byName(name: String) = matcher(id = "byName", options = "\"$name\"")

    private fun matcher(
        id: String,
        options: String,
    ) = """{"matcher": {"id": "$id", "options": $options}}"""

    private fun styleOf(custom: String) =
        FieldRulesParser.parse(json("""{"defaults": {"custom": $custom}}""")).defaults.points

    private fun parse(options: String) =
        PanelContentParser.parse(json("""{"type": "xychart", "options": {$options}}""")) as XyChartContent
}
