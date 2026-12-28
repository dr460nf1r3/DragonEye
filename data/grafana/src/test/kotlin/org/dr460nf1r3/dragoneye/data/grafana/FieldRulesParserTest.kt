package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Display
import org.junit.Assert.assertEquals
import org.junit.Test

class FieldRulesParserTest {
    @Test
    fun `reads a list of names and the series that the user isolated in the legend`() {
        val hidden = """[{"id": "custom.hideFrom", "value": {"viz": true}}]"""
        val rules =
            parse(
                """
                {"overrides": [
                  {"matcher": {"id": "byNames", "options": {"names": ["a", "b"]}}, "properties": $hidden},
                  {"matcher": {"id": "byRegexpOrNames", "options": {"pattern": "/c.*/", "names": ["d"]}},
                    "properties": $hidden},
                  {"matcher": {"id": "byNames", "options": {"mode": "exclude", "names": ["up{a=\"/\"}", "x"]}},
                    "properties": $hidden}]}
                """.trimIndent(),
            )

        val expected =
            listOf(
                Matcher.ByNames(setOf("a", "b")),
                Matcher.AnyOf(listOf(Matcher.ByNames(setOf("d")), Matcher.ByRegexp("/c.*/"))),
                Matcher.ByNames(setOf("up{a=\"/\"}", "x", "Time"), isExcluding = true),
            )
        assertEquals(expected, rules.overrides.map { it.matcher })
        assertEquals(setOf(FieldVisibility(isHidden = true)), rules.overrides.map { it.options.visibility }.toSet())
    }

    @Test
    fun `reads the links of a field, and an override can remove them`() {
        val rules =
            parse(
                """
                {"defaults": {"links": [{"title": "Job", "url": "/d/job"}]},
                 "overrides": [{"matcher": {"id": "byName", "options": "a"},
                                "properties": [{"id": "links", "value": []}, {"id": "unit", "value": "s"}]},
                               {"matcher": {"id": "byName", "options": "b"}, "properties": [{"id": "unit"}]}]}
                """.trimIndent(),
            )

        assertEquals(listOf(DataLink("Job", url = "/d/job")), rules.defaults.links)
        assertEquals(listOf(emptyList<DataLink>(), null), rules.overrides.map { it.options.links })
    }

    @Test
    fun `reads the options of a graph`() {
        val style =
            GraphStyle(
                drawing = GraphStyle.Drawing.LINE,
                interpolation = GraphStyle.Interpolation.STEP_AFTER,
                fillOpacity = 40,
                points = GraphStyle.Points.NEVER,
                gaps = GraphStyle.Gaps.Open,
                stacking = GraphStyle.Stacking(GraphStyle.Stacking.Mode.PERCENT, group = "A"),
                axis = GraphStyle.Axis(GraphStyle.Axis.Placement.LEFT, softMax = 1.0),
                thresholds = GraphStyle.ThresholdStyle.OFF,
            )

        assertEquals(FieldOptions(unit = "percentunit", min = 0.0, graph = style), recordedRules(2).defaults)
    }

    @Test
    fun `reads the overrides in their order`() {
        val rules = recordedRules(3)

        assertEquals(GraphStyle.Gaps.ConnectedBelow(60_000), rules.defaults.graph?.gaps)
        val expected =
            listOf(
                FieldRules.Override(
                    Matcher.ByName("receive"),
                    FieldOptions(displayName = "Received", color = FieldColor(mode = "fixed", fixed = "blue")),
                ),
                FieldRules.Override(
                    Matcher.ByRegexp("/trans.*/"),
                    FieldOptions(
                        graph =
                            GraphStyle(fillOpacity = 10, axis = GraphStyle.Axis(GraphStyle.Axis.Placement.RIGHT)),
                    ),
                ),
                FieldRules.Override(Matcher.ByFrameRefId("Transmit"), FieldOptions(decimals = 1)),
            )
        assertEquals(expected, rules.overrides)
    }

    @Test
    fun `reads the thresholds and the mappings`() {
        val stat = recordedRules(5).defaults
        val gauge = recordedRules(6).defaults

        val steps = listOf(Thresholds.Step(start = null, color = "red"), Thresholds.Step(start = 1.0, color = "green"))
        assertEquals(Thresholds(Thresholds.Mode.ABSOLUTE, steps), stat.thresholds)
        assertEquals(Thresholds.Mode.PERCENTAGE, gauge.thresholds?.mode)
        assertEquals("No heap", gauge.noValue)
        val mappings =
            listOf(
                ValueMapping.Exact("0", Display(text = "Down", color = "red")),
                ValueMapping.Exact("1", Display(text = "Up", color = "green")),
                ValueMapping.Range(from = 2.0, to = null, display = Display(text = "Many", color = "blue")),
                ValueMapping.Pattern("err.*", Display(text = "Error", color = null)),
                ValueMapping.Special(ValueMapping.Special.Match.NULL_OR_NAN, Display(text = "Unknown", color = "gray")),
            )
        assertEquals(mappings, stat.mappings)
    }

    @Test
    fun `reads the options of a table column`() {
        val rules = recordedRules(8)

        assertEquals(CellStyle(look = CellStyle.Look.Plain), rules.defaults.cell)
        assertEquals(CellStyle(look = CellStyle.Look.ColoredText), rules.overrides[0].options.cell)
        assertEquals(FieldVisibility(isHidden = true), rules.overrides[1].options.visibility)
        assertEquals(Matcher.ByType(FieldRules.ColumnType.TIME), rules.overrides[2].matcher)
    }

    @Test
    fun `reads a logarithmic axis and the thresholds in the graph`() {
        val custom =
            """
            {"scaleDistribution": {"type": "log", "log": 10}, "thresholdsStyle": {"mode": "dashed+area"},
                        "axisLabel": "", "lineWidth": 2, "spanNulls": true}
            """.trimIndent()

        val expected =
            GraphStyle(
                lineWidth = 2,
                gaps = GraphStyle.Gaps.Connected,
                axis = GraphStyle.Axis(scale = GraphStyle.Axis.Scale.Logarithmic(base = 10)),
                thresholds = GraphStyle.ThresholdStyle.LINE_AND_AREA,
            )
        assertEquals(expected, parse("""{"defaults": {"custom": $custom}}""").defaults.graph)
    }

    @Test
    fun `reads each scale of an axis`() {
        val expected =
            mapOf(
                """{"type": "linear"}""" to Scale.Linear,
                """{"type": "log"}""" to Scale.Logarithmic(base = 2),
                """{"type": "symlog", "log": 10, "linearThreshold": 0.1}""" to Scale.SymmetricLogarithmic(10, 0.1),
                """{"type": "symlog", "log": 2}""" to Scale.SymmetricLogarithmic(base = 2, linearThreshold = 1.0),
            )

        assertEquals(
            expected,
            expected.mapValues { (scale, _) -> graph("""{"scaleDistribution": $scale}""")?.axis?.scale },
        )
        assertEquals(true, graph("""{"axisCenteredZero": true}""")?.axis?.hasCenteredZero)
    }

    @Test
    fun `reads the changes of the values before the panel draws them`() {
        assertEquals(GraphStyle.Transform.CONSTANT, graph("""{"transform": "constant"}""")?.transform)
        assertEquals(GraphStyle.Transform.NEGATIVE_Y, graph("""{"transform": "negative-Y"}""")?.transform)
        assertEquals(60_000L, graph("""{"insertNulls": 60000}""")?.longestStepMilliseconds)
        assertEquals(0L, graph("""{"insertNulls": false}""")?.longestStepMilliseconds)
    }

    @Test
    fun `reads the links, but not one that only Grafana itself can open`() {
        val rules =
            parse(
                $$"""
                {"defaults": {"links": [
                   {"title": "Host", "url": "/d/host?var-host=${__value.raw}", "targetBlank": true},
                   {"title": "Explore", "url": "", "internal": {"datasourceUid": "x"}}]},
                 "overrides": [
                   {"matcher": {"id": "byName", "options": "a"}, "properties": [{"id": "links", "value": []}]}]}
                """.trimIndent(),
            )

        val link = DataLink(title = "Host", url = "/d/host?var-host=\${__value.raw}")
        assertEquals(listOf(link), rules.defaults.links)
        val own = rules.overrides.single().options
        assertEquals(emptyList<DataLink>(), own.links)
    }

    @Test
    fun `reads where a field is hidden`() {
        val hidden =
            parse("""{"defaults": {"custom": {"hideFrom": {"viz": false, "legend": true, "tooltip": true}}}}""")

        val expected = FieldVisibility(isHidden = false, isHiddenInLegend = true, isHiddenInTooltip = true)
        assertEquals(expected, hidden.defaults.visibility)
    }

    @Test
    fun `an option with a wrong type or an unknown value counts as not set`() {
        val rules =
            parse(
                """
                {"defaults": {"unit": 5, "decimals": "", "min": null, "max": "abc", "mappings": [{"type": 1}],
                                "thresholds": {"steps": []}, "custom": {"drawStyle": "smoke", "hideFrom": {}}},
                                "overrides": [{"matcher": {"id": "byValue"}, "properties": []}, {}]}
                """.trimIndent(),
            )

        assertEquals(FieldRules(FieldOptions(unit = "5", mappings = emptyList()), emptyList()), rules)
        assertEquals(FieldRules(FieldOptions(), emptyList()), parse("{}"))
    }

    private fun recordedRules(panel: Int) = FieldRulesParser.parse(recordedPanel(panel).group("fieldConfig"))

    private fun graph(custom: String) = parse("""{"defaults": {"custom": $custom}}""").defaults.graph

    private fun parse(fieldConfig: String) = FieldRulesParser.parse(json(fieldConfig))
}
