package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.PanelChoice
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS
import org.junit.Assert.assertEquals
import org.junit.Test

private const val PROMETHEUS = """"datasource": {"type": "prometheus", "uid": "prometheus"}"""
private const val GRAFANA = """"datasource": {"type": "grafana", "uid": "-- Grafana --"}"""
private val BUILT_IN =
    AnnotationQuery(
        name = "Annotations & Alerts",
        color = "rgba(0, 211, 255, 1)",
        isOn = true,
        isHidden = true,
        isBuiltIn = true,
        source = Source.ThisDashboard(limit = 100),
    )

/**
 * The tests with the word "target" have the data of `prepareAnnotation` in `packages/grafana-prometheus/src/
 * annotations.test.ts` of the plugin 13.2.5 of Grafana for Prometheus (AGPL-3.0-only).
 */
class AnnotationQueryParserTest {
    private val parser = AnnotationQueryParser(Fixtures.names)

    @Test
    fun `adds the built-in query to a dashboard that has none`() {
        assertEquals(listOf(BUILT_IN), parser.parse(json("{}")))
        assertEquals(
            listOf(BUILT_IN.copy(isOn = false)),
            parser.parse(
                dashboard(
                    """
                    {"builtIn": 1, "enable": false,
                                "hide": true, "type": "dashboard", "name": "Annotations & Alerts", "iconColor": "rgba(0, 211, 255, 1)",
                                $GRAFANA}
                    """.trimIndent(),
                ),
            ),
        )
    }

    @Test
    fun `reads a query for tags in the old and in the new form`() {
        val expected = Source.Tagged(tags = listOf("deploy", "node"), isAnyEnough = true, limit = 7)
        val options = """"type": "tags", "tags": ["deploy", "node"], "matchAny": true, "limit": 7"""

        assertEquals(expected, sourceOf("""$GRAFANA, $options"""))
        assertEquals(expected, sourceOf("""$GRAFANA, "target": {$options}"""))
        assertEquals(expected, sourceOf(""""datasource": "-- Grafana --", $options"""))
    }

    @Test
    fun `reads the queries of a dashboard of the v2 form`() {
        val parsed =
            parser.parse(
                json(
                    """
                    {"annotations": [
                      {"kind": "AnnotationQuery", "spec": {
                        "name": "Annotations & Alerts", "enable": false, "hide": true, "builtIn": true,
                        "iconColor": "rgba(0, 211, 255, 1)", "legacyOptions": {"type": "dashboard"},
                        "query": {"kind": "DataQuery", "group": "grafana", "version": "v0", "spec": {},
                                  "datasource": {"name": "-- Grafana --"}}}},
                      {"kind": "AnnotationQuery", "spec": {
                        "name": "Restarts", "enable": true, "hide": false, "iconColor": "red",
                        "filter": {"ids": [3], "exclude": true}, "legacyOptions": {"titleFormat": "{{job}}"},
                        "query": {"kind": "DataQuery", "group": "prometheus", "version": "v0",
                                  "datasource": {"name": "prometheus"}, "spec": {"expr": "changes(up[5m])"}}}}
                    ]}
                    """.trimIndent(),
                ),
            )

        val restarts =
            AnnotationQuery(
                name = "Restarts",
                color = "red",
                isOn = true,
                isHidden = false,
                isBuiltIn = false,
                source =
                    Source.Prometheus(
                        sourceUid = "prometheus",
                        expression = "changes(up[5m])",
                        titleFormat = "{{job}}",
                    ),
                panels = PanelChoice(ids = listOf(3), isExcluding = true),
            )
        assertEquals(listOf(BUILT_IN.copy(isOn = false), restarts), parsed)
    }

    @Test
    fun `a query cannot ask for more than the app shows`() {
        val source = sourceOf("""$GRAFANA, "type": "dashboard", "limit": 1000000""")

        assertEquals(Source.ThisDashboard(limit = MOST_EVENTS), source)
    }

    /** Grafana finds its own data source by its UID, by its name and by a type without a UID. */
    @Test
    fun `reads each form of the data source of Grafana`() {
        val forms =
            listOf(
                """{"type": "grafana", "uid": "-- Grafana --"}""",
                """{"type": "datasource", "uid": "-- Grafana --"}""",
                """{"type": "grafana", "uid": "grafana"}""",
                """{"type": "datasource", "uid": "grafana"}""",
                """{"uid": "grafana"}""",
                """{"type": "grafana"}""",
                """{"type": "datasource"}""",
                "\"-- Grafana --\"",
                "\"grafana\"",
            )

        val sources = forms.associateWith { sourceOf(""""datasource": $it, "type": "dashboard"""") }

        assertEquals(forms.associateWith { Source.ThisDashboard(limit = 100) }, sources)
    }

    @Test
    fun `a UID wins over the type, and the other parts of Grafana have no annotations`() {
        val prometheus = Source.Prometheus(sourceUid = "prometheus", expression = "up")

        assertEquals(prometheus, sourceOf(""""datasource": {"type": "grafana", "uid": "prometheus"}, "expr": "up""""))
        assertEquals(Source.Unsupported, sourceOf(""""datasource": {"type": "datasource", "uid": "-- Mixed --"}"""))
        assertEquals(Source.Unsupported, sourceOf(""""datasource": {"type": "grafana", "uid": "deleted"}"""))
    }

    @Test
    fun `reads the panels and the switch of a query`() {
        val query = parse(""""filter": {"exclude": true, "ids": [2, 5]}, "enable": true, "hide": true, $PROMETHEUS""")

        assertEquals(PanelChoice(listOf(2, 5), isExcluding = true), query.panels)
        assertEquals(listOf(true, true, false), query.run { listOf(isOn, isHidden, isBuiltIn) })
    }

    @Test
    fun `existing values of the target win`() {
        val options =
            """
            "expr": "rate(prometheus_http_requests_total[5m])", "step": "10s", $PROMETHEUS,
            "target": {"expr": "original_expr", "interval": "original_interval"}
            """.trimIndent()

        assertEquals(
            Source.Prometheus(sourceUid = "prometheus", expression = "original_expr", step = "original_interval"),
            sourceOf(options),
        )
    }

    @Test
    fun `the old values replace an empty or missing target`() {
        val expected = Source.Prometheus(sourceUid = "prometheus", expression = "up", step = "30s")

        assertEquals(expected, sourceOf(""""expr": "up", "step": "30s", $PROMETHEUS, "target": {"expr": ""}"""))
        assertEquals(expected, sourceOf(""""expr": "up", "step": "30s", $PROMETHEUS"""))
    }

    @Test
    fun `reads the formats and the time of a Prometheus query`() {
        val options =
            """
            $PROMETHEUS, "expr": "up", "titleFormat": "{{job}}", "textFormat": "is down", "tagKeys": "job, instance",
            "useValueForTime": true
            """.trimIndent()

        assertEquals(
            Source.Prometheus(
                sourceUid = "prometheus",
                expression = "up",
                titleFormat = "{{job}}",
                textFormat = "is down",
                tagLabels = listOf("job", "instance"),
                isValueTime = true,
            ),
            sourceOf(options),
        )
    }

    @Test
    fun `a variable can be the data source of a Prometheus query`() {
        val source = $$"${source}"

        assertEquals(
            Source.Prometheus(sourceUid = source, expression = "up"),
            sourceOf(""""datasource": {"type": "prometheus", "uid": "$source"}, "expr": "up""""),
        )
    }

    @Test
    fun `does not run a query of another data source and a query for time regions`() {
        val loki = """"datasource": {"type": "loki", "uid": "loki"}, "expr": "{job=~\".+\"}""""
        val times = """$GRAFANA, "target": {"queryType": "timeRegions", "timeRegion": {"from": "08:00"}}"""

        assertEquals(Source.Unsupported, sourceOf(loki))
        assertEquals(Source.Unsupported, sourceOf(times))
    }

    private fun sourceOf(options: String) = parse(options).source

    private fun parse(options: String) =
        parser.parse(dashboard("""{"name": "Notes", $options}""")).single { !it.isBuiltIn }

    private fun dashboard(query: String): JsonObject = json("""{"annotations": {"list": [$query]}}""")
}
