package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.WORKING
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val OUTER =
    TabGroup(
        parent = "",
        tabs = listOf("Hosts", "Databases", "Network", "Storage").map { TabGroup.Tab(key = it, title = it) },
        isInner = false,
    )
private val INNER =
    TabGroup(
        parent = "Hosts",
        tabs = listOf("CPU", "Memory").map { TabGroup.Tab(key = it, title = it) },
        isInner = true,
    )
private val TABS =
    WORKING.rows.first().panels.let { panels ->
        WORKING.copy(
            links = emptyList(),
            rows =
                listOf(
                    PanelRow(
                        key = "Hosts",
                        title = null,
                        isCollapsed = false,
                        panels = panels.take(2),
                        variables = listOf(customVariable("host", listOf("web-1"), label = "Host")),
                        tabs = OUTER,
                    ),
                    PanelRow(key = "CPU", title = null, isCollapsed = false, panels = panels.drop(2), tabs = INNER),
                ),
        )
    }

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class SectionScreenshotTest {
    @Test
    fun tabs() = dashboardPicture("Dashboard_tabs", TABS)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun tabsDark() = dashboardPicture("Dashboard_tabs_dark", TABS)

    @Test
    @Config(qualifiers = TABLET)
    fun tabsWide() = dashboardPicture("Dashboard_tabs_wide", TABS)

    @Test
    @Config(fontScale = 2f)
    fun tabsLargeFont() = dashboardPicture("Dashboard_tabs_large_font", TABS.copy(rows = TABS.rows.take(1)))

    @Test
    fun notices() = dashboardPicture("Dashboard_notices", withNotices())

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun noticesGerman() = dashboardPicture("Dashboard_notices_german", withNotices())

    private fun withNotices(): DashboardState.Content {
        val results =
            WORKING.results.mapValues { (_, result) ->
                result.copy(answer = checkNotNull(result.answer).copy(unfiltered = listOf("A")))
            }
        return WORKING.copy(notices = DashboardNotice.entries.toSet(), results = results)
    }
}
