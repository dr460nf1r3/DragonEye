package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.foundation.text.input.TextFieldState
import org.dr460nf1r3.dragoneye.core.logs.DroppedLines
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState.Phase
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.logs.LINES
import org.dr460nf1r3.dragoneye.feature.logs.answerOf
import org.dr460nf1r3.dragoneye.feature.logs.openState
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

private const val NGINX_ONLY = """{job="nginx"}"""

/** The live tail in the log screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class LiveScreenshotTest {
    private val open = LiveState(phase = Phase.OPEN, rate = 3.2)
    private val waiting = open.copy(waiting = 12)

    @Test
    fun live() = screen("live", stateOf(open))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun liveDark() = screen("live_dark", stateOf(open))

    @Test
    @Config(fontScale = 2f)
    fun liveLargeFont() = screen("live_large_font", stateOf(open))

    @Test
    @Config(qualifiers = WIDE)
    fun liveWide() = screen("live_wide", stateOf(open))

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun liveGerman() = screen("live_german", stateOf(open.copy(rate = 0.4)))

    @Test
    fun waiting() = screen("live_waiting", stateOf(waiting))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun waitingDark() = screen("live_waiting_dark", stateOf(waiting))

    @Test
    fun nothing() = screen("live_nothing", stateOf(open.copy(rate = 0.0), LogResult(answerOf(emptyList()))))

    @Test
    fun noNetwork() = screen("live_no_network", stateOf(LiveState(Phase.NO_NETWORK)))

    @Test
    fun droppedLines() = screen("live_dropped", stateOf(open.copy(rate = 1_240.0), dropped()))

    @Test
    fun tooMany() = screen("live_too_many", stateOf(LiveState(end = TailEnd.TooManyTails)))

    @Test
    fun blocked() = screen("live_blocked", stateOf(LiveState(end = TailEnd.NoWebSocket)))

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun blockedGerman() = screen("live_blocked_german", stateOf(LiveState(end = TailEnd.NoWebSocket)))

    @Test
    fun lost() = screen("live_lost", stateOf(LiveState(end = TailEnd.Failed(StackError.Unreachable))))

    private fun dropped(): LogResult {
        val query = answerOf().query
        val lost = DroppedLines(count = 1_240, since = LINES[1].time.plusNanos(1))
        val paging = LogPaging(query).with(LogPage(LINES, LINES.size + 1)).withNewer(emptyList(), listOf(lost))
        return LogResult(answerOf(paging, query))
    }

    private fun stateOf(
        live: LiveState,
        result: LogResult = LogResult(answerOf()),
    ) = openState(NGINX_ONLY, result, live = live)

    private fun screen(
        name: String,
        state: LogsState.Open,
    ) = picture("Logs_$name") {
        LogsScreen(
            state = state,
            text = TextFieldState(state.draft.expression),
            zone = ZoneOffset.UTC,
            actions = LogsActions(),
        )
    }
}
