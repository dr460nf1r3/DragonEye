package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems.Kind
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Test
import org.robolectric.annotation.Config

private val ALL = DashboardListContent(hasRecent = true, hasSearch = true)
private val STARS =
    listOf(
        entry("Node overview", folder = "Linux"),
        entry("Traffic of the reverse proxies in all data centers", folder = "Network"),
        entry("Home"),
    )
private val FULL =
    ListSample(
        title = "Dashboards",
        content = ALL,
        items =
            DashboardItems(
                listOf(
                    DashboardItems.Section(Kind.STARRED, STARS),
                    DashboardItems.Section(Kind.RECENT, listOf(entry("MySQL", folder = "Databases"), entry("Home"))),
                    DashboardItems.Section(Kind.FOUND, List(9) { entry("Host web-$it", folder = "Linux") }),
                ),
            ),
    )
private val EMPTY =
    ListSample("Favorites", ALL, DashboardItems(listOf(DashboardItems.Section(Kind.STARRED, emptyList()))))
private val WITHOUT_HEADINGS =
    ListSample(
        title = "Related",
        content = DashboardListContent(hasHeadings = false, hasFolders = false),
        items = DashboardItems(listOf(DashboardItems.Section(Kind.STARRED, STARS.map { it.copy(folder = null) }))),
    )
private val OLD_FOLDER =
    ListSample("Linux", ALL, DashboardItems(listOf(DashboardItems.Section(Kind.FOUND, dashboards = null))))

/** The dashboard list on the dashboard and in full screen. */
class DashboardListPicturesTest : ListPictures() {
    override val name = "Dashboard_list"
    override val panels = listOf(FULL, WITHOUT_HEADINGS, EMPTY, OLD_FOLDER)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun fullScreen() = inFullScreen("Dashboard_list_full_screen", FULL)

    @Test
    @Config(qualifiers = GERMAN)
    fun german() = inFullScreen("Dashboard_list_german", FULL)

    @Test
    @Config(qualifiers = TABLET)
    fun wide() = inFullScreen("Dashboard_list_full_screen-wide", FULL)

    @Test
    fun empty() = inFullScreen("Dashboard_list_empty", EMPTY)

    @Test
    fun error() = inFullScreen("Dashboard_list_error", FULL.copy(items = null, error = StackError.Unreachable))
}
