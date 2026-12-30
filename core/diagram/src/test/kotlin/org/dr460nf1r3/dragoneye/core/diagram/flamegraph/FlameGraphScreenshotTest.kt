package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.diagram.DiagramPictures
import org.dr460nf1r3.dragoneye.core.diagram.SMALL_PHONE
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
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

private const val QUERY = "database/sql.(*DB).Query"
private const val FOCUS = "Focus"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class FlameGraphScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun card() = pictures().small("flame_graph_card")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun functions() = pictures().large("flame_graph_functions")

    @Test
    fun light() = pictures().touched("flame_graph_light", "Graph", "By value")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = pictures().touched("flame_graph_dark", QUERY, sign = hasText(FOCUS))

    @Test
    fun focus() = pictures().touched("flame_graph_focus", QUERY, FOCUS, sign = hasText(FOCUS) and isNotEnabled())

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = pictures().touched("flame_graph_large_font", QUERY, sign = hasText(FOCUS))

    @Test
    @Config(fontScale = 2f)
    fun largeFunctions() = pictures().large("flame_graph_large_functions")

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = pictures().large("flame_graph_wide")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = pictures().touched("flame_graph_german", QUERY, sign = hasText("Fokussieren"))

    @Test
    fun changes() = pictures(changedShop()).large("flame_graph_changes")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun comparison() = pictures(changedShop()).touched("flame_graph_comparison", QUERY, sign = hasText(FOCUS))

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun empty() = pictures(profileFrame(levels = emptyList(), values = emptyList())).small("flame_graph_empty")

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun error() = pictures(shopProfile().run { copy(fields = fields.drop(1)) }).small("flame_graph_error")

    private fun pictures(frame: Frame = shopProfile()) =
        DiagramPictures(compose = compose, panel = panelOf(FlameGraphContent()), data = dataOf(frame))
}

private fun changedShop(): Frame {
    val later = listOf(3_000, 2_100, 900, 300, 400, 1_100, 1_000, 500, 700, 0, 500, 8, 6, 5)
    val laterOwn = listOf(181, 100, 200, 300, 400, 100, 500, 500, 200, 0, 500, 8, 6, 5)
    return shopProfile().with(laterValues = later, laterOwn = laterOwn).inMilliseconds()
}
