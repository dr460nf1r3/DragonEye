package org.dr460nf1r3.dragoneye.feature.silences.list

import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.silences.EXPIRED
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NODES
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

private val ACKNOWLEDGED = silence("ack", comment = "ACK! Acknowledged with DragonEye")
private val CONTENT =
    SilenceListState.Content(
        listOf(
            ACKNOWLEDGED,
            silence("disk", end = NOW + HOUR.multipliedBy(9), comment = "Replacement of the disks in rack 4")
                .let { it.copy(matchers = it.matchers + NODES) },
            silence(
                id = "upgrade",
                state = SilenceState.PENDING,
                start = NOW + HOUR,
                end = NOW + HOUR.multipliedBy(3),
                comment = "Upgrade of the database",
            ),
            EXPIRED,
        ).inSections(),
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class SilenceListScreenScreenshotTest {
    @Test
    fun light() = screen("List_light", CONTENT)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("List_dark", CONTENT)

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("List_large_font", CONTENT)

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("List_wide", CONTENT)

    @Test
    fun empty() = screen("List_empty_light", SilenceListState.Content(emptyList()))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun emptyAtNight() = screen("List_empty_dark", SilenceListState.Content(emptyList()))

    @Test
    fun failedRefresh() = screen("List_problem", CONTENT.copy(problem = StackError.Unreachable))

    @Test
    fun undo() {
        val change = SilenceChange(SAMPLE_PROFILE, saved = null, before = ACKNOWLEDGED)
        screen("List_undo", CONTENT.copy(notice = SilenceNotice.Ended(change)))
    }

    private fun screen(
        name: String,
        state: SilenceListState,
    ) = picture(name) { SilenceListScreen(state, ZoneOffset.UTC, SilenceListActions()) }
}
