package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Unread
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardScreen
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelScreen
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val GERMAN = "de-$PHONE"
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
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class AlertListPicturesTest {
    @Test
    fun phone() = dashboard("Alert_list_phone")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = dashboard("Alert_list_dark")

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = dashboard("Alert_list_large_font")

    @Test
    @Config(qualifiers = TABLET)
    fun grid() = dashboard("Alert_list_grid-wide")

    @Test
    @Config(qualifiers = GERMAN)
    fun german() = dashboard("Alert_list_german")

    @Test
    fun fullScreen() =
        panel("Alert_list_full_screen", FIRST.copy(items = ROWS.copy(unread = Unread(Unread.Kind.ALSO_GRAFANA))))

    @Test
    @Config(qualifiers = TABLET)
    fun fullScreenOfGroups() = panel("Alert_list_groups-wide", IN_GROUPS)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun number() = panel("Alert_list_number", COUNT)

    @Test
    fun empty() = panel("Alert_list_empty", EMPTY)

    @Test
    @Config(qualifiers = GERMAN)
    fun ofGrafana() = panel("Alert_list_of_grafana", OF_GRAFANA)

    @Test
    fun error() = panel("Alert_list_error", FIRST.copy(items = null, error = StackError.Unreachable))

    private fun dashboard(name: String) {
        val state = listOf(FIRST, IN_GROUPS, COUNT, EMPTY, OF_GRAFANA).toDashboard()
        picture(name) { DashboardScreen(state, onBack = {}, onAction = {}) }
    }

    private fun panel(
        name: String,
        sample: ListSample,
    ) = picture(name) { FullScreenPanelScreen(sample.toFullScreen(), onAction = {}) }
}
