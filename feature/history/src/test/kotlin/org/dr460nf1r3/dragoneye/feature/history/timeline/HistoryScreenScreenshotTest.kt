package org.dr460nf1r3.dragoneye.feature.history.timeline

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.history.NOW
import org.dr460nf1r3.dragoneye.feature.history.detail.EntryDetail
import org.dr460nf1r3.dragoneye.feature.history.filter.DatesDialog
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryFilter
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryPeriod
import org.dr460nf1r3.dragoneye.feature.history.filter.daysFrom
import org.dr460nf1r3.dragoneye.feature.history.minutesAgo
import org.dr460nf1r3.dragoneye.feature.history.occurrence
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneOffset

private val ENTRIES =
    listOf(
        HistoryEntry(
            occurrence(id = 1, start = 125, end = null, name = "DiskFull", severity = "critical"),
            Ending.Firing,
        ),
        HistoryEntry(
            occurrence(id = 2, start = 200, end = 188, name = "HighRequestLatency"),
            Ending.Resolved(minutesAgo(188)),
        ),
        HistoryEntry(occurrence(id = 3, start = 420, end = null, name = "BackupMissing"), Ending.Missed),
        HistoryEntry(
            occurrence(id = 4, start = 1000, end = 300, name = "NodeDown", severity = "critical"),
            Ending.Resolved(minutesAgo(300)),
        ),
        HistoryEntry(
            occurrence(id = 5, start = 1300, end = 1290, name = "PackageUpdates", severity = "info"),
            Ending.Resolved(minutesAgo(1290)),
        ),
        HistoryEntry(
            occurrence(id = 6, start = 3000, end = 2999, name = "Watchdog", severity = "none"),
            Ending.Resolved(minutesAgo(2999)),
        ),
    )

private val CONTENT = Timeline.Content(ENTRIES, loadedAt = NOW, next = null)
private val FILTER = HistoryFilter(matchers = listOf(LabelMatcher(name = "instance", value = "web-1:9100")))

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class HistoryScreenScreenshotTest {
    private val oneAlert =
        CONTENT.copy(
            entries =
                ENTRIES.map { entry ->
                    val (labels, annotations) = ENTRIES[1].occurrence.run { labels to annotations }
                    entry.copy(occurrence = entry.occurrence.copy(labels = labels, annotations = annotations))
                },
        )

    @Test
    fun timeline() = screen("Timeline", open(CONTENT, FILTER))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("Timeline_dark", open(CONTENT, FILTER))

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("Timeline_large_font", open(CONTENT, FILTER))

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("Timeline_wide", open(CONTENT))

    @Test
    fun problems() =
        screen(
            "Timeline_problems",
            open(
                CONTENT.copy(
                    entries = ENTRIES.take(2),
                    next = 2,
                    problem = StackError.Unreachable,
                    moreProblem = StackError.Forbidden(reason = null),
                ),
            ),
        )

    @Test
    fun oneAlert() = screen("One_alert", open(oneAlert), isOneAlert = true)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun oneAlertDark() = screen("One_alert_dark", open(oneAlert), isOneAlert = true)

    @Test
    fun empty() {
        val dates = HistoryPeriod.Dates(TimeRange(start = minutesAgo(9000), end = minutesAgo(4000)))
        screen("Empty", open(CONTENT.copy(entries = emptyList()), HistoryFilter(dates)))
    }

    @Test
    fun error() = screen("Error", open(Timeline.Failed(StackError.Forbidden(reason = null))))

    @Test
    fun noRelay() = screen("No_relay", HistoryState.NoRelay)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun noRelayDark() = screen("No_relay_dark", HistoryState.NoRelay)

    @Test
    fun detail() = detail("Detail", ENTRIES[2])

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun detailDark() = detail("Detail_dark", ENTRIES[0])

    @Test
    @Config(fontScale = 2f)
    fun detailLargeFont() = detail("Detail_large_font", ENTRIES[1])

    // The picker marks the real day, so the picture has a month in the past.
    @Test
    fun dates() =
        picture("Dates") {
            val day = LocalDate.of(2026, 6, 9)
            val range = daysFrom(first = day, last = day.plusDays(3), zone = ZoneOffset.UTC)
            DatesDialog(
                chosen = HistoryPeriod.Dates(range),
                zone = ZoneOffset.UTC,
                onChoose = {},
                onDismiss = {},
            )
        }

    private fun open(
        timeline: Timeline,
        filter: HistoryFilter = HistoryFilter(),
    ) = HistoryState.Open(filter, timeline)

    private fun screen(
        name: String,
        state: HistoryState,
        isOneAlert: Boolean = false,
    ) = picture(name) {
        AtTime(NOW) {
            HistoryScreen(state = state, zone = ZoneOffset.UTC, isOneAlert = isOneAlert, actions = HistoryActions())
        }
    }

    private fun detail(
        name: String,
        entry: HistoryEntry,
    ) = picture(name) {
        EntryDetail(
            entry = entry,
            text = entryText(ZoneOffset.UTC, NOW),
            isOneAlert = false,
            actions = HistoryActions(),
            onClose = {},
        )
    }
}
