package org.dr460nf1r3.dragoneye.feature.query.target

import androidx.compose.material3.ListItemDefaults
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health
import org.dr460nf1r3.dragoneye.core.query.target.TargetFilter
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.query.listing.LISTED_AT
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
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

private const val TIMEOUT = "Get \"http://web-2:9100/metrics\": context deadline exceeded"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class TargetsScreenScreenshotTest {
    private val probe =
        target(pool = "blackbox", host = "https://status.example.org")
            .copy(url = "http://blackbox:9115/probe?module=http_2xx&target=https%3A%2F%2Fstatus.example.org%2Fhealth")
    private val targets =
        listOf(
            target(pool = "node", host = "web-1:9100"),
            target(pool = "node", host = "web-2:9100", error = TIMEOUT),
            newTarget(pool = "node", host = "web-3:9100"),
            target(pool = "grafana", host = "grafana:3000"),
            probe,
        )
    private val list = listing()

    @Test
    fun targets() = screen("Targets", list)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("Targets_dark", list)

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("Targets_large_font", list)

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("Targets_wide", list)

    @Test
    fun filtered() {
        val filter = TargetFilter(health = setOf(Health.DOWN), pools = setOf("node"), search = "web")
        val time = DataTime(LISTED_AT, isOutdated = true)
        val state = listing(filter).copy(time = time, problem = StackError.Unreachable)
        screen("Targets_filtered", state, now = LISTED_AT + Duration.ofMinutes(5))
    }

    @Test
    fun noMatch() = screen("Targets_no_match", listing(TargetFilter(search = "db-1")))

    @Test
    fun empty() {
        val nothing = emptyList<Nothing>().overview(TargetFilter())
        screen("Targets_empty", FeedState.Loaded(nothing, DataTime(LISTED_AT)))
    }

    @Test
    fun error() = screen("Targets_error", FeedState.Failed(StackError.Unreachable))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun errorDark() = screen("Targets_error_dark", FeedState.Failed(StackError.Unreachable))

    @Test
    fun expanded() = openRow("Targets_expanded")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun expandedDark() = openRow("Targets_expanded_dark")

    private fun openRow(name: String) =
        picture(name) {
            TargetRow(
                target = targets[1],
                time = ShownTime(LISTED_AT, ZoneOffset.UTC),
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                isExpanded = true,
                onToggle = {},
            )
        }

    private fun listing(filter: TargetFilter = TargetFilter()) =
        FeedState.Loaded(targets.overview(filter), DataTime(LISTED_AT))

    private fun screen(
        name: String,
        state: FeedState<TargetOverview>,
        now: Instant = LISTED_AT,
    ) = picture(name) { AtTime(now) { TargetsScreen(state, ZoneOffset.UTC, TargetActions()) } }
}
