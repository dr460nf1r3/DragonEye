package org.dr460nf1r3.dragoneye.feature.logs.list

import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.feature.logs.answerOf
import org.dr460nf1r3.dragoneye.feature.logs.sample
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsActions
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class ListEndScreenshotTest {
    @Test
    fun full() {
        val lines = List(10_000) { sample(text = "$it", level = null, secondsAgo = 5) }
        val answer = answerOf(lines, isFullPage = true)
        picture("Logs_full") { ListEnd(result = LogResult(answer), answer = answer, actions = LogsActions()) }
    }
}
