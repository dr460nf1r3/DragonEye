package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Mapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Series
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

/** Ported from public/app/plugins/panel/xychart/migrations.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class OldXyChartTest {
    private val manual = """"seriesMapping": "manual", "dims": {"frame": 0}"""

    @Test
    fun `new options stay as they are`() {
        val byName = """{"matcher": {"id": "byName", "options": "a"}}"""
        listOf(
            panel(""""mapping": "manual", "series": []""", version = "11.1.0"),
            panel(""""mapping": "auto", "series": [{"x": $byName}]"""),
            panel(""),
            panel(""""series": [{"x": "a"}]""", version = "x.y.z"),
            panel(""""dims": {}""", version = "13.4.0"),
            json("""{"type": "timeseries", "options": {"dims": {}}}"""),
        ).forEach { assertSame(it, withNewXyOptions(it)) }
    }

    @Test
    fun `options without a version are old if they have the old form`() {
        listOf(
            """"dims": {"frame": 0}, "series": []""",
            """"seriesMapping": "auto", "series": []""",
            """"series": [{"x": "a", "y": "b"}]""",
        ).forEach { options -> assertNotSame(options, panel(options), withNewXyOptions(panel(options))) }

        assertEquals(
            Matcher.ByName("a"),
            seriesOf("""$manual, "series": [{"x": "a", "y": "b"}]""", version = "10.4.0").x,
        )
    }

    @Test
    fun `a manual series without a frame takes the next one`() {
        val series = contentOf("""$manual, "series": [{"x": "x", "y": "y1"}, {"x": "x", "y": "y2"}]""").series

        assertEquals(listOf(0, 1), series.map { it.frame })
        assertEquals(listOf(Matcher.ByName("y1"), Matcher.ByName("y2")), series.map { it.y })
        assertEquals(7, seriesOf("""$manual, "series": [{"x": "a", "y": "b", "frame": 7}]""").frame)
    }

    @Test
    fun `a series without fields has the shared field, or each one with numbers`() {
        val shared = """"seriesMapping": "manual", "dims": {"frame": 0, "x": "shared"}, "series": [{"y": "y1"}]"""
        val number = Matcher.ByType(ColumnType.NUMBER)

        assertEquals(Series(frame = 0, x = Matcher.ByName("shared"), y = Matcher.ByName("y1")), seriesOf(shared))
        assertEquals(Series(frame = 0, x = number, y = number), seriesOf("""$manual, "series": [{}]"""))
    }

    @Test
    fun `an automatic chart ignores the series of the options`() {
        val content =
            contentOf(
                """"seriesMapping": "auto", "dims": {"frame": 3, "x": "cx"}, "series": [{"x": "no", "y": "no"}]""",
            )

        val series = Series(frame = 3, x = Matcher.ByName("cx"), y = Matcher.ByType(ColumnType.NUMBER))
        assertEquals(Mapping.AUTO to listOf(series), content.mapping to content.series)
        assertEquals(Mapping.MANUAL, contentOf(""""dims": {"frame": 0}, "series": [{"x": "x"}]""").mapping)
    }

    @Test
    fun `a field for the colour and one for the size stay in the series`() {
        val series =
            seriesOf(
                """
                $manual, "series": [{"x": "x", "y": "y", "pointColor": {"field": "noise", "fixed": "red"},
                "pointSize": {"field": "people", "fixed": 9}}]
                """.trimIndent(),
            )

        assertEquals(Matcher.ByName("noise") to Matcher.ByName("people"), series.color to series.size)
    }

    @Test
    fun `a fixed colour and a fixed size become options of the field`() {
        val series =
            """
            $manual, "series": [{"x": "x", "y": "y", "pointColor": {"fixed": "#aabbcc"}, "pointSize": {"fixed": 12}}]
            """.trimIndent()

        val overrides = overridesOf(panel(series, custom = """{"pointSize": {"fixed": 3}}"""))

        assertEquals(List(2) { Matcher.ByName("y") }, overrides.map { it.matcher })
        assertEquals(FieldColor(mode = "fixed", fixed = "#aabbcc"), overrides.firstNotNullOf { it.options.color })
        assertEquals(12.0, overrides.firstNotNullOf { it.options.points?.diameter }, 0.0)
    }

    @Test
    fun `the limits of the size become options of the field that gives it`() {
        val series =
            """$manual, "series": [{"x": "x", "y": "y", "pointSize": {"field": "people", "min": 2, "max": 50}}]"""

        val overrides = overridesOf(panel(series))

        assertEquals(List(2) { Matcher.ByName("people") }, overrides.map { it.matcher })
        assertEquals(listOf(2.0, null), overrides.map { it.options.points?.smallest })
        assertEquals(listOf(null, 50.0), overrides.map { it.options.points?.largest })
    }

    @Test
    fun `a default or an override of the user is not repeated`() {
        val series =
            """
            $manual, "series": [{"x": "x", "y": "y", "pointColor": {"fixed": "#00ff00"}, "pointSize": {"fixed": 42}}]
            """.trimIndent()
        val defaults = """{"pointColor": {"fixed": "#00ff00"}, "pointSize": {"fixed": 42}}"""
        val overrides =
            """
            [{"matcher": {"id": "byName", "options": "y"}, "properties": [
              {"id": "color", "value": {"mode": "fixed", "fixedColor": "#000000"}},
              {"id": "custom.pointSize.fixed", "value": 99}]}]
            """.trimIndent()

        assertEquals(0, overridesOf(panel(series, custom = defaults)).size)
        val own = overridesOf(panel(series, overrides = overrides)).single().options
        assertEquals("#000000" to 99.0, own.color?.fixed to own.points?.diameter)
    }

    private fun panel(
        options: String,
        version: String = "",
        custom: String = "{}",
        overrides: String = "[]",
    ) = json(
        """
        {"type": "xychart", "pluginVersion": "$version", "options": {$options},
         "fieldConfig": {"defaults": {"custom": $custom}, "overrides": $overrides}}
        """.trimIndent(),
    )

    private fun contentOf(
        options: String,
        version: String = "",
    ) = PanelContentParser.parse(withNewXyOptions(panel(options, version))) as XyChartContent

    private fun seriesOf(
        options: String,
        version: String = "",
    ) = contentOf(options, version).series.single()

    private fun overridesOf(panel: JsonObject) =
        FieldRulesParser.parse(withNewXyOptions(panel).group("fieldConfig")).overrides
}
