package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Unread
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Test
import org.robolectric.annotation.Config

private val LIST = AlertListContent()
private val ROWS = alerts(FIRING, PENDING, QUIET, *Array(6) { FIRING.copy(name = "ProbeFailed $it") })
private val FIRST = ListSample("Alerts", LIST, ROWS)
private val COUNT = ListSample("Firing rules", AlertListContent(view = AlertListContent.View.NUMBER), ROWS)
private val EMPTY = ListSample("Alerts of the disks", LIST, alerts(unread = Unread(Unread.Kind.ALSO_GRAFANA)))
private val OF_GRAFANA = ListSample("Alerts of the site", LIST, alerts(unread = Unread(Unread.Kind.GRAFANA)))
private val IN_GROUPS =
    ListSample(
        title = "Alerts of each job",
        content = AlertListContent(view = AlertListContent.View.GROUPS),
        items =
            AlertItems(
                sections =
                    listOf(
                        AlertItems.Section(
                            labels = mapOf("job" to "node"),
                            rows = listOf(FIRING, PENDING).map { it.copy(alerts = null) },
                        ),
                        AlertItems.Section(
                            labels = null,
                            rows = listOf(FIRING.copy(name = "Watchdog", labels = emptyMap(), alerts = null)),
                        ),
                    ),
                count = 3,
            ),
    )

/** The alert list on the dashboard and in full screen. */
class AlertListPicturesTest : ListPictures() {
    override val name = "Alert_list"
    override val panels = listOf(FIRST, IN_GROUPS, COUNT, EMPTY, OF_GRAFANA)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun fullScreen() =
        inFullScreen("Alert_list_full_screen", FIRST.copy(items = ROWS.copy(unread = Unread(Unread.Kind.ALSO_GRAFANA))))

    @Test
    @Config(qualifiers = TABLET)
    fun fullScreenOfGroups() = inFullScreen("Alert_list_groups-wide", IN_GROUPS)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun number() = inFullScreen("Alert_list_number", COUNT)

    @Test
    fun empty() = inFullScreen("Alert_list_empty", EMPTY)

    @Test
    @Config(qualifiers = GERMAN)
    fun ofGrafana() = inFullScreen("Alert_list_of_grafana", OF_GRAFANA)

    @Test
    fun error() = inFullScreen("Alert_list_error", FIRST.copy(items = null, error = StackError.Unreachable))
}
