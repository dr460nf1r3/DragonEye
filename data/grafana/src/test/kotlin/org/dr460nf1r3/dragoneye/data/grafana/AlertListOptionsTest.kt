package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Origin
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.State
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.View
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.junit.Assert.assertEquals
import org.junit.Test

class AlertListOptionsTest {
    @Test
    fun `reads each option of an alert list`() {
        val options =
            $$"""
            "maxItems": 5, "sortOrder": 3, "dashboardAlerts": true, "alertName": "Disk $host",
            "alertInstanceLabelFilter": "{job=\"node\"}", "showInactiveAlerts": true,
            "stateFilter": {"firing": true, "pending": false, "normal": true, "error": true}
            """.trimIndent()

        val expected =
            AlertListContent(
                limit = 5,
                order = Order.IMPORTANCE,
                isOfDashboard = true,
                name = "Disk \$host",
                matchers = "{job=\"node\"}",
                states = setOf(State.FIRING, State.INACTIVE),
                hasQuietRules = true,
            )
        assertEquals(expected, alertList(options))
    }

    @Test
    fun `an option of an alert list that is not set has the default of Grafana`() {
        assertEquals(AlertListContent(), alertList(""))
        assertEquals(AlertListContent(), alertList(""""sortOrder": 9, "stateFilter": {"noData": true}"""))
    }

    @Test
    fun `the views of an alert list come from three options`() {
        assertEquals(View.RULES, alertList(""""viewMode": "list", "groupMode": "default"""").view)
        assertEquals(View.RULES_AND_ALERTS, alertList(""""showInstances": true""").view)
        val grouped = alertList(""""groupMode": "custom", "groupBy": ["job", "host"], "showInstances": true""")
        assertEquals(View.GROUPS to listOf("job", "host"), grouped.view to grouped.groups)
        assertEquals(View.NUMBER, alertList(""""viewMode": "stat", "groupMode": "custom"""").view)
    }

    @Test
    fun `a filter from an older version calls the normal state inactive`() {
        val filter = """"stateFilter": {"firing": false, "pending": false, "inactive": true}"""

        assertEquals(setOf(State.INACTIVE), alertList(filter).states)
    }

    @Test
    fun `an alert list knows whose rules it asks for`() {
        val folder = """"folder": {"uid": "abc", "title": "Linux"}"""

        assertEquals(Origin.Any, alertList(""""datasource": null, "folder": null""").origin)
        assertEquals(Origin.Grafana, alertList(""""datasource": "-- Grafana --", $folder""").origin)
        assertEquals(Origin.Folder("Linux"), alertList(folder).origin)
        assertEquals(Origin.Source("Loki"), alertList(""""datasource": "Loki", $folder""").origin)
    }

    @Test
    fun `the name of a data source becomes its UID`() {
        val names =
            DataSourceNames(listOf(DataSource(uid = "p1", name = "Main", type = "prometheus", isDefault = true)))
        val named = AlertListContent(origin = Origin.Source("Main"))

        assertEquals(AlertListContent(origin = Origin.Source("Main", uid = "p1")), named.withSourceUid(names))
        assertEquals(AlertListContent(), AlertListContent().withSourceUid(names))
    }

    private fun alertList(options: String) =
        PanelContentParser.parse(
            Json.parseToJsonElement("""{"type": "alertlist", "options": {$options}}""").jsonObject,
        ) as AlertListContent
}
