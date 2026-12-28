package org.dr460nf1r3.dragoneye.feature.logs.detail

import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.feature.logs.JSON_LINE
import org.dr460nf1r3.dragoneye.feature.logs.LINES
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

// High enough for the whole detail, because a picture does not scroll.
private const val TALL = "w400dp-h1600dp-xhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = TALL)
class LineDetailScreenshotTest {
    @Test
    fun json() = detail("Logs_detail_json", JSON_LINE)

    @Test
    fun logfmt() = detail("Logs_detail_logfmt", LINES[1])

    @Test
    fun longText() = detail("Logs_detail_long", LINES[4].copy(text = "0123456789 ".repeat(30_000)))

    private fun detail(
        name: String,
        line: LogLine,
    ) = picture(name) { LineDetail(line = line, zone = ZoneOffset.UTC, onFilter = {}) }
}
