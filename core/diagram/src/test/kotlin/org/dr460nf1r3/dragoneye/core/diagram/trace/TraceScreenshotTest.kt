package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.diagram.DiagramPictures
import org.dr460nf1r3.dragoneye.core.diagram.SMALL_PHONE
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val NO_SPANS = listOf("spanID", "startTime").map { fieldOf(it, emptyList()) }

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class TraceScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun card() = pictures().small("trace_card")

    @Test
    @Config(qualifiers = SMALL_PHONE, fontScale = 2f)
    fun largeCard() = pictures().small("trace_large_card")

    @Test
    fun light() = pictures().large("trace_light")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = pictures().large("trace_dark")

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = pictures().large("trace_large_font")

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = pictures().large("trace_wide")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun details() = pictures().touched("trace_details", "charge")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun german() = pictures().touched("trace_german", "charge")

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun empty() = pictures(Frame(refId = "A", name = "Trace", fields = NO_SPANS)).small("trace_empty")

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun error() = pictures(purchase().run { copy(fields = fields.drop(2)) }).small("trace_error")

    private fun pictures(frame: Frame = purchase()) =
        DiagramPictures(compose = compose, panel = panelOf(TracesContent), data = dataOf(frame))
}
