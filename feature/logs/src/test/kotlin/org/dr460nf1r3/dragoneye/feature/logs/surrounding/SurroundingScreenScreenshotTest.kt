package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.logs.LogCapacity
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingResult
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingResult.End
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class SurroundingScreenScreenshotTest {
    /** Its clock stands still. With the clock of Android, an image waits for the end of a loading indicator. */
    @get:Rule
    val compose = createComposeRule()

    private val lines = SurroundingResult(surroundingLines())
    private val ends = SurroundingResult(surroundingLines(newer = emptyList(), hasMore = false))

    @Test
    fun lines() = screen("lines", lines)

    @Test
    fun ends() = screen("ends", ends)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun linesDark() = screen("lines_dark", lines)

    @Test
    fun oldLineAndError() =
        screen(
            "old_line",
            SurroundingResult(
                lines = surroundingLines(hasMore = false, isUntilNow = false),
                older = End(problem = StackError.Unreachable),
            ),
        )

    @Test
    @Config(fontScale = 2f)
    fun linesLargeFont() = screen("lines_large_font", lines)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun endsGerman() = screen("ends_german", ends)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun linesGerman() = screen("lines_german", lines)

    @Test
    @Config(qualifiers = WIDE)
    fun linesWide() = screen("lines_wide", lines)

    @Test
    fun full() {
        val full = surroundingLines(capacity = LogCapacity(lines = 2, characters = 1_000))
        screen("full", SurroundingResult(full, newer = End(isLoading = true)))
    }

    @Test
    fun nothing() =
        screen(
            "nothing",
            SurroundingResult(surroundingLines(newer = emptyList(), older = emptyList(), hasMore = false)),
        )

    @Test
    fun noStream() = screen("no_stream", SurroundingResult(isWithoutStream = true))

    @Test
    fun loading() = screen("loading", SurroundingResult())

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun errorDark() = screen("error_dark", SurroundingResult(problem = StackError.Unreachable))

    private fun screen(
        name: String,
        result: SurroundingResult,
    ) = picture("Surrounding_$name") {
        SurroundingScreen(state = surroundingState(result), zone = ZoneOffset.UTC, actions = SurroundingActions())
    }
}
