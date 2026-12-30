package org.dr460nf1r3.dragoneye.feature.silences.list

import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.silences.EXPIRED
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NODES
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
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
        DataTime(NOW),
    )
private val KEPT =
    CONTENT.copy(
        sections = listOf(ACKNOWLEDGED, EXPIRED).inSections(),
        time = DataTime(NOW - HOUR.multipliedBy(4), isOutdated = true),
        assumedEnds = setOf(EXPIRED.id),
        problem = StackError.NoNetwork(NetworkState.NONE),
    )
private val EMPTY = SilenceListState.Content(emptyList(), DataTime(NOW))
private val KEPT_EMPTY = KEPT.copy(sections = emptyList(), assumedEnds = emptySet())

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class SilenceListScreenScreenshotTest {
    @Test
    fun light() = screen("List_light", CONTENT)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("List_dark", CONTENT)

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("List_large_font", CONTENT)

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("List_wide", CONTENT)

    @Test
    fun empty() = screen("List_empty_light", EMPTY)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun emptyAtNight() = screen("List_empty_dark", EMPTY)

    @Test
    fun keptAndEmpty() = screen("List_kept_empty", KEPT_EMPTY)

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 2f)
    fun keptAndEmptyInGerman() = screen("List_kept_empty_german_dark", KEPT_EMPTY)

    @Test
    fun kept() = screen("List_kept", KEPT)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun refusedInGerman() {
        val refused = RefusedChange.Extend(ACKNOWLEDGED, SilencePeriod.ONE_HOUR)
        val notice = SilenceNotice.Failed(StackError.NoNetwork(NetworkState.NONE), refused)
        screen("List_refused_german", CONTENT.copy(notice = notice))
    }

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun keptInGerman() = screen("List_kept_german_dark", KEPT)

    @Test
    @Config(qualifiers = "w400dp-h1600dp-xhdpi", fontScale = 2f)
    fun keptWithLargeFont() = screen("List_kept_large_font", KEPT)

    @Test
    fun undo() {
        val change = SilenceChange(PROFILE, saved = null, before = ACKNOWLEDGED)
        screen("List_undo", CONTENT.copy(notice = SilenceNotice.Ended(change)))
    }

    private fun screen(
        name: String,
        state: SilenceListState,
    ) = picture(name) { AtTime(NOW) { SilenceListScreen(state, ZoneOffset.UTC, SilenceListActions()) } }
}
