package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.TimeSource
import androidx.wear.compose.material3.TimeText
import org.dr460nf1r3.dragoneye.core.wear.PhoneAnswer
import org.dr460nf1r3.dragoneye.core.wear.SyncProof
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_SMALL
import org.dr460nf1r3.dragoneye.testing.screens.watchPicture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProofScreenScreenshotTest {
    private val item = SyncProof(count = 3, writtenAt = Instant.parse("2026-12-27T12:30:05Z"))

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `small display`() = capture("ProofScreen_small", ProofState(item))

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `large display`() = capture("ProofScreen_large", ProofState(item, Question.Answered(PhoneAnswer.Written(item))))

    private fun capture(
        name: String,
        state: ProofState,
    ) = watchPicture(name) {
        MaterialTheme {
            AppScaffold(timeText = { TimeText(timeSource = NoonOnTheWatch) }) {
                ProofScreen(state = state, onAsk = {}, zone = ZoneOffset.UTC)
            }
        }
    }

    private object NoonOnTheWatch : TimeSource {
        @Composable
        override fun currentTime() = "12:00"
    }
}
