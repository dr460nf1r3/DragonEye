package org.dr460nf1r3.dragoneye.core.logview

import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.dr460nf1r3.dragoneye.testing.screens.pictureWithText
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
class LogLineDetailScreenshotTest {
    @Test
    fun logfmt() = detail("Detail_logfmt", DETAILED_LINE)

    @Test
    fun json() =
        detail("Detail_json", line("""{"msg":"stopped","http":{"request":{"id":"a1"}},"tags":["disk","root"]}"""))

    @Test
    fun hiddenCharacters() =
        detail("Detail_hidden", line("\u001B[31mERROR\u001B[0m file=safe\u202Egpj.exe user=dra\u200Bgon"))

    @Test
    fun longText() {
        val line = line("0123456789 ".repeat(30_000))
        pictureWithText("Detail_long", text = partsOf(line.text).first()) {
            LogLineDetail(line = line, zone = ZoneOffset.UTC, onClose = {}, onFilter = {})
        }
    }

    private fun detail(
        name: String,
        line: LogLine,
    ) = picture(name) { LogLineDetail(line = line, zone = ZoneOffset.UTC, onClose = {}, onFilter = {}) }
}
