package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition.OnVariable.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.Conditions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.RepeatLayout
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits.Place
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class SectionReaderTest {
    @Test
    fun `reads the settings and the panel of the v2 form`() {
        val dashboard =
            parse(
                layout = grid(item("one", place = """"x": 12, "y": 3, "width": 6, "height": 5""")),
                settings =
                    """
                    "timeSettings": {"from": "now-2h", "to": "now-1h", "autoRefresh": "10s", "timezone": "utc"},
                    "links": [{"type": "link", "title": "Docs", "url": "/docs"}],
                    """.trimIndent(),
            )

        assertEquals(TimeWindow(from = "now-2h", to = "now-1h"), dashboard.window)
        assertEquals(10.seconds, dashboard.refresh)
        assertEquals(listOf("Docs"), dashboard.links.map { it.title })
        val panel =
            dashboard.rows
                .single()
                .panels
                .single()
        assertEquals("One", panel.title)
        assertEquals(GridPosition(x = 12, y = 3, width = 6, height = 5), panel.grid)
        assertTrue(panel.content is PanelContent.Stat)
        assertEquals("1m", panel.query.minInterval)
        assertEquals("s", panel.fields.defaults.unit)
        assertEquals(listOf("reduce", "organize"), panel.transformations.map { it.id })
        assertEquals(listOf("A" to "prometheus", "B" to "\${source}"), panel.targets.map { it.refId to it.sourceUid })
        assertEquals(listOf("up", "down"), panel.targets.map { it.expression })
        assertEquals(listOf("/d/\$job"), panel.links.map { it.url })
    }

    @Test
    fun `a row and a tab in another one name it as their parent`() {
        val inner =
            rows(
                row(
                    title = "Inner",
                    layout = grid(item("one")),
                ),
                row(
                    title = "Inner",
                    layout = grid(item("two")),
                ),
            )
        val rows =
            parse(
                tabs(
                    tab(
                        title = "First",
                        layout = inner,
                    ),
                    tab(
                        title = "Second",
                        layout = grid(item("one")),
                    ),
                ),
            ).rows

        assertEquals(listOf("First", "Inner", "Inner", "Second"), rows.map { it.title })
        assertEquals(listOf(true, false, false, true), rows.map { it.isTab })
        val first = SectionKey("First")
        assertEquals(listOf(null, first, first, null), rows.map { it.parent })
        assertEquals(4, rows.map { it.key }.toSet().size)
        assertEquals(
            listOf(emptyList(), listOf("One"), listOf("Two"), listOf("One")),
            rows.map { row -> row.panels.map { it.title } },
        )
        assertEquals(
            "Each place of a panel has its own key",
            3,
            rows
                .flatMap { it.panels }
                .map { it.key }
                .toSet()
                .size,
        )
    }

    @Test
    fun `reads the options of a row`() {
        val options = """"collapse": true, "hideHeader": true, "repeat": {"mode": "variable", "value": "job"}, """
        val variable =
            kind(
                name = "CustomVariable",
                spec = """"name": "level", "query": "row"""",
            )
        val row =
            parse(
                rows(
                    row(
                        title = "Row",
                        layout = grid(),
                        options = """$options "variables": [$variable],""",
                    ),
                ),
            ).rows.single()

        assertTrue(row.isCollapsed && row.isHeaderHidden)
        assertEquals("job", row.repeat)
        assertEquals(listOf("level"), row.variables.map { it.name })
    }

    @Test
    fun `the copies of a panel get lines of their own in the automatic grid`() {
        val repeat = """"repeat": {"mode": "variable", "value": "job"},"""
        val items =
            listOf(
                item("one"),
                item(
                    element = "two",
                    options = repeat,
                ),
                item("one"),
                item("missing"),
                item("two"),
            ).joinToString()
        val spec = """"maxColumnCount": 2, "rowHeightMode": "short", "items": [$items]"""
        val layout = """{"kind": "AutoGridLayout", "spec": {$spec}}"""
        val panels = parse(layout).rows.single().panels

        val places =
            listOf(0 to 0, 0 to 5, 0 to 10, 0 to 15).map { (x, y) ->
                GridPosition(x = x, y = y, width = 12, height = 5)
            }
        assertEquals(places, panels.map { it.grid })
        assertEquals(listOf(null, "job", null, null), panels.map { it.repeat })
        assertEquals(RepeatLayout(perRow = 2), panels[1].repeatLayout)
    }

    @Test
    fun `reads the direction of a repeated panel`() {
        val repeat = """"repeat": {"value": "job", "direction": "v", "maxPerRow": 2},"""
        val panel =
            parse(
                grid(
                    item(
                        element = "one",
                        options = repeat,
                    ),
                ),
            ).rows
                .single()
                .panels
                .single()

        assertEquals("job", panel.repeat)
        assertEquals(RepeatLayout(isVertical = true, perRow = 2), panel.repeatLayout)
    }

    @Test
    fun `reads the conditions, and one that depends on data only for a panel`() {
        val conditions =
            """
            "conditionalRendering": {"kind": "ConditionalRenderingGroup", "spec": {
              "visibility": "hide", "condition": "or", "items": [
                {"kind": "ConditionalRenderingVariable", "spec": {"variable": "env", "operator": "notMatches", "value": "^p"}},
                {"kind": "ConditionalRenderingData", "spec": {"value": false}},
                {"kind": "ConditionalRenderingTimeRangeSize", "spec": {"value": "7d"}},
                {"kind": "ConditionalRenderingVariable", "spec": {"variable": "env", "operator": "unknown"}},
                {"kind": "ConditionalRenderingWeather", "spec": {"value": "rain"}}
              ]}},
            """.trimIndent()
        val row =
            parse(
                rows(
                    row(
                        title = "Row",
                        layout =
                            grid(
                                item(
                                    element = "one",
                                    options = conditions,
                                ),
                            ),
                        options = conditions,
                    ),
                ),
            ).rows.single()

        val onVariable = Condition.OnVariable(name = "env", comparison = Comparison.NOT_MATCHES, value = "^p")
        val onTime = Condition.OnTimeRange("7d")
        val expected = Conditions(items = listOf(onVariable, onTime), isEachNeeded = false, isShownWhenMet = false)
        assertEquals(expected, row.conditions)
        val ofPanel = expected.copy(items = listOf(onVariable, Condition.OnData(isExpected = false), onTime))
        assertEquals(ofPanel, row.panels.single().conditions)
        assertNull(
            parse(
                rows(
                    row(
                        title = "Row",
                        layout = grid(),
                    ),
                ),
            ).rows.single().conditions,
        )
    }

    @Test
    fun `reads each kind of variable`() {
        val query =
            """
            "name": "job", "query": {"kind": "DataQuery", $SOURCE, "spec": {"query": "label_values(job)", "refId": "A"}},
            "sort": "numericalDesc", "refresh": "onTimeRangeChanged", "hide": "hideLabel", "multi": true
            """.trimIndent()
        val kinds =
            listOf(
                "Query" to query,
                "Query" to """"name": "old", "query": {$SOURCE, "spec": {"__legacyStringValue": "up"}}""",
                "Text" to """"name": "text", "query": "a", "hide": "inControlsMenu"""",
                "Constant" to """"name": "constant", "query": "b", "hide": "hideVariable"""",
                "Interval" to """"name": "step", "query": "1m,5m"""",
                "Datasource" to """"name": "source", "pluginId": "loki"""",
                "Switch" to """"name": "lights", "current": "off", "enabledValue": "on", "disabledValue": "off"""",
                "Adhoc" to """"name": "filters"""",
                "GroupBy" to """"name": "groups", "current": {"value": ["job"]}""",
                "Holodeck" to """"name": "future"""",
            )
        val variables = variablesOf(kinds.map { (type, spec) -> kind("${type}Variable", spec = spec) })

        val job = variables.first().cast<Variable.Query>()
        assertEquals("prometheus" to "label_values(job)", job.sourceUid to job.query)
        assertEquals(Variable.Sort(Order.NUMERICAL, isDescending = true), job.sort)
        assertTrue(job.hasTimeRefresh && job.choice.isMulti)
        assertEquals("up", variables[1].cast<Variable.Query>().query)
        assertEquals(
            listOf(Place.CHIP_WITHOUT_LABEL, Place.CHIP, Place.MENU),
            variables.take(3).map { it.traits.place },
        )
        assertTrue(variables[3].isHidden)
        assertEquals(VariableValue.Chosen(listOf(VariableOption("b", value = "b"))), variables[3].saved)
        assertEquals(2, variables[4].cast<Variable.Interval>().options.size)
        assertEquals("loki", variables[5].cast<Variable.DataSource>().sourceType)
        assertEquals(VariableValue.Chosen(listOf(VariableOption("off", value = "off"))), variables[6].saved)
        assertEquals(VariableValue.Filtered(emptyList(), groups = listOf("job")), variables[7].saved)
        assertEquals("HolodeckVariable", variables[8].cast<Variable.Unsupported>().typeName)
        assertEquals(9, variables.size)
    }

    private fun variablesOf(variables: List<String>) =
        parse(grid(), settings = """"variables": [${variables.joinToString()}],""").variables

    private fun parse(
        layout: String,
        settings: String = "",
    ): Dashboard {
        val two = """{"kind": "Panel", "spec": {"id": 2, "title": "Two"}}"""
        val spec = """{"title": "A", $settings "elements": {"one": $ONE, "two": $two}, "layout": $layout}"""
        val answer = """{"metadata": {"name": "a"}, "spec": $spec}"""
        return DashboardParser(Fixtures.names, hasLoki = true).parse(answer, isStarred = false).value()
    }

    private fun kind(
        name: String,
        spec: String,
        options: String = SOURCE,
    ) = """{"kind": "$name", $options, "spec": {$spec}}"""

    private fun grid(vararg items: String) = """{"kind": "GridLayout", "spec": {"items": [${items.joinToString()}]}}"""

    private fun rows(vararg rows: String) = """{"kind": "RowsLayout", "spec": {"rows": [${rows.joinToString()}]}}"""

    private fun tabs(vararg tabs: String) = """{"kind": "TabsLayout", "spec": {"tabs": [${tabs.joinToString()}]}}"""

    private fun row(
        title: String,
        layout: String,
        options: String = "",
    ) = """{"kind": "RowsLayoutRow", "spec": {"title": "$title", $options "layout": $layout}}"""

    private fun tab(
        title: String,
        layout: String,
    ) = """{"kind": "TabsLayoutTab", "spec": {"title": "$title", "layout": $layout}}"""

    private fun item(
        element: String,
        options: String = "",
        place: String = """"x": 0, "y": 0""",
    ) = """{"spec": {$options $place, "element": {"kind": "ElementReference", "name": "$element"}}}"""

    private companion object {
        const val SOURCE = """"group": "prometheus", "datasource": {"name": "prometheus"}"""

        val ONE =
            $$"""
            {"kind": "Panel", "spec": {
              "id": 1, "title": "One", "links": [{"title": "Job", "url": "/d/$job"}],
              "vizConfig": {"group": "stat", "spec": {"options": {}, "fieldConfig": {"defaults": {"unit": "s"}}}},
              "data": {"kind": "QueryGroup", "spec": {
                "queryOptions": {"interval": "1m"},
                "transformations": [{"kind": "Transformation", "group": "reduce", "spec": {"options": {}}},
                  {"kind": "organize", "spec": {"id": "organize", "options": {}}}],
                "queries": [
                  {"spec": {"refId": "A", "query": {"group": "prometheus", "spec": {"expr": "up"}}}},
                  {"spec": {"refId": "B", "query": {
                    "group": "prometheus", "datasource": {"name": "${source}"}, "spec": {"expr": "down"}}}},
                  {"spec": {"refId": "C", "hidden": true, "query": {"group": "prometheus", "spec": {"expr": "no"}}}}
                ]}}}}
            """.trimIndent()
    }
}
