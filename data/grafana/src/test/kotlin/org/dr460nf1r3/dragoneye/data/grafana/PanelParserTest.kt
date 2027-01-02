package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelParserTest {
    private val parser = PanelParser(Fixtures.names, hasLoki = true)

    // The first case is ported from
    // packages/grafana-ui/src/components/SingleStatShared/SingleStatBaseOptions.test.ts of Grafana 13.4.0 (Apache-2.0).
    @Test
    fun `a percentage of a panel from before Grafana 8 has limits`() {
        val panels =
            mapOf(
                """"type": "bargauge", "fieldConfig": {"defaults": {"unit": "percentunit"}}""" to (0.0 to 1.0),
                """"type": "gauge", "fieldConfig": {"defaults": {"unit": "percent", "max": 50}}""" to (0.0 to 50.0),
                """"type": "stat", "pluginVersion": "7.5.1", "fieldConfig": {"defaults": {"unit": "percent"}}""" to
                    (0.0 to 100.0),
                """"type": "stat", "pluginVersion": "11.2.0", "fieldConfig": {"defaults": {"unit": "percent"}}""" to
                    (null to null),
                """"type": "stat", "pluginVersion": "\u0669", "fieldConfig": {"defaults": {"unit": "percent"}}""" to
                    (0.0 to 100.0),
                """"type": "stat", "fieldConfig": {"defaults": {"unit": "s"}}""" to (null to null),
                """"type": "timeseries", "fieldConfig": {"defaults": {"unit": "percent"}}""" to (null to null),
            )

        panels.forEach { (panel, limits) ->
            val fields = parser.parse(json("{$panel}"), PanelKey("1")).fields.defaults
            assertEquals(panel, limits, fields.min to fields.max)
        }
    }

    @Test
    fun `reads what all panel types have`() {
        val stat = parser.parse(recordedPanel(5), PanelKey("5"))
        val table = parser.parse(recordedPanel(8), PanelKey("8"))

        assertEquals("Target \$job", stat.title)
        assertEquals(GridPosition(x = 0, y = 10, width = 8, height = 4), stat.grid)
        assertEquals("job", stat.repeat)
        assertTrue(stat.transformations.isEmpty())
        assertNull(table.repeat)
        assertEquals(
            listOf(Transformation("organize", json("""{"excludeByName": {"instance": true}}"""))),
            table.transformations,
        )
    }

    /** As `buildGridItemKind` in `apps/dashboard/pkg/migration/conversion/v1_to_v2alpha1.go` of Grafana 13.4.0. */
    @Test
    fun `a panel without a size is as large as in Grafana`() {
        val sizes =
            mapOf(
                """{"id": 1}""" to GridPosition(x = 0, y = 0, width = 6, height = 3),
                """{"id": 1, "gridPos": {"x": 2, "w": 9}}""" to GridPosition(x = 2, y = 0, width = 9, height = 3),
            )

        sizes.forEach { (text, size) -> assertEquals(text, size, parser.parse(json(text), PanelKey("1")).grid) }
    }

    @Test
    fun `reads the query options and the transformations of its queries`() {
        val panel =
            json(
                """
                {"maxDataPoints": 50, "interval": "30s", "timeFrom": "2h", "timeShift": "", "repeat": "",
                                "description": "Why", "transformations": [
                                  {"id": "merge", "disabled": true},
                                  {"id": "limit", "topic": "annotations"},
                                  {"id": "limit", "topic": "series", "options": {"limitField": 5}},
                                  {"id": "reduce", "filter": {"id": "byRefId", "options": "A"}},
                                  {"options": {}}]}
                """.trimIndent(),
            )

        val parsed = parser.parse(panel, PanelKey("1"))

        assertEquals(
            QueryOptions(maxDataPoints = 50, minInterval = "30s", relativeTime = "2h", timeShift = null),
            parsed.query,
        )
        assertEquals("Why", parsed.description)
        assertNull(parsed.repeat)
        assertEquals(
            listOf(
                Transformation("limit", json("""{"limitField": 5}""")),
                Transformation(
                    id = "reduce",
                    options = json("{}"),
                    filter = json("""{"id": "byRefId", "options": "A"}"""),
                ),
            ),
            parsed.transformations,
        )
    }

    @Test
    fun `reads the links and leaves out one without an address`() {
        val links = """[{"title": "Job", "url": "/d/job"}, {"title": "Unfinished", "url": ""}, {"url": "/x"}]"""
        val panel = parser.parse(json("""{"links": $links}"""), PanelKey("1"))

        assertEquals(listOf(DataLink("Job", url = "/d/job"), DataLink("", url = "/x")), panel.links)
    }
}
