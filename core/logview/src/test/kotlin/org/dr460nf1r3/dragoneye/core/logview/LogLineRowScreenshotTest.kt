package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LogLineRowScreenshotTest {
    private val request = """level=info msg="request completed" method=GET path=/api/dashboards status=200"""
    private val trace =
        listOf("java.lang.IllegalStateException: closed", "at Pool.take(Pool.kt:42)", "at Main.run(Main.kt:7)")
            .joinToString("\n\t")
    private val levels =
        listOf(
            line("panic: runtime error: index out of range", level = "critical"),
            line("cannot write to /var/lib/data: no space left on device", level = "error"),
            line("disk almost full", level = "warning"),
            line(request, level = "info"),
            line("cache hit for key 42", level = "debug"),
            line("enter handler", level = "trace"),
            line("a line without a level", time = NOON - Duration.ofDays(1)),
        )
    private val long =
        listOf(
            line("""{"level":"error","trace":"${"0123456789abcdef".repeat(100)}"}""", level = "error"),
            line(text = trace, level = "error"),
            line("next line", level = "info"),
        )

    @Test
    @Config(qualifiers = PHONE)
    fun `all levels`() = rows("Levels_light", levels)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun `all levels at night`() = rows("Levels_dark", levels)

    @Test
    @Config(qualifiers = PHONE)
    fun `one line`() = rows("OneLine_light", levels + long, isWrapped = false)

    @Test
    @Config(qualifiers = PHONE)
    fun `long lines`() = rows("LongLines_light", long)

    @Test
    @Config(qualifiers = PHONE, fontScale = 2f)
    fun `large font`() = rows("LargeFont_light", levels)

    @Test
    @Config(qualifiers = WIDE)
    fun `wide window`() = rows("Wide_light", levels + long)

    private fun rows(
        name: String,
        lines: List<LogLine>,
        isWrapped: Boolean = true,
    ) = picture(name) {
        Column(Modifier.padding(MaterialTheme.spacing.screenMargin)) {
            lines.forEach { LogLineRow(line = it, time = SHOWN_TIME, isWrapped = isWrapped, onClick = {}) }
        }
    }
}
