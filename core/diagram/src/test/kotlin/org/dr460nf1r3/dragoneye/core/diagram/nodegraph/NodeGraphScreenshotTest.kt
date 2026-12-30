package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.CYLINDER
import org.dr460nf1r3.dragoneye.core.diagram.DiagramPictures
import org.dr460nf1r3.dragoneye.core.diagram.SMALL_PHONE
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class NodeGraphScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun card() = pictures().small("node_graph_card")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun phone() = pictures().large("node_graph_shop")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = pictures().large("node_graph_dark", element = "checkout")

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = pictures().large("node_graph_large_font", element = "checkout")

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = pictures().large("node_graph_wide")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = pictures().large("node_graph_german", element = "Von checkout nach payment")

    @Test
    fun list() = pictures().list("node_graph_list")

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun empty() = pictures(nodesFrame(0)).small("node_graph_empty")

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun error() = pictures(nodesFrame(1), edgesFrame("0" to "gone", "1" to "0")).small("node_graph_error")

    @Test
    fun largest() {
        val chain = Array(300) { "${it / 3}" to "${it + 1}" }
        pictures(nodesFrame(301), edgesFrame(*chain)).large("node_graph_largest")
    }

    private fun pictures(vararg frames: Frame = arrayOf(shopNodes(), shopEdges())) =
        DiagramPictures(
            compose = compose,
            panel = panelOf(NodeGraphContent()),
            data = dataOf(*frames),
            files = SampleFiles(mapOf("img/icons/unicons/database.svg" to CYLINDER)),
        )
}

private fun shopNodes(): Frame {
    val services = listOf("gateway", "shop", "checkout", "search", "payment", "stock", "database")
    val errors = listOf(0.02, 0.0, 0.25, 0.0, 0.5, 0.1, 0.0)
    return Frame(
        refId = "A",
        name = "nodes",
        fields =
            listOf(
                fieldOf("id", services),
                fieldOf("title", services),
                fieldOf(
                    "subtitle",
                    listOf("nginx", "kotlin", "kotlin", "go", "external service in another region", "go", "postgres"),
                ),
                fieldOf(
                    "mainstat",
                    Column.Numbers(errors.map { 120 - it * 100 }),
                    FieldOptions(displayName = "Requests", unit = "r/s"),
                ),
                fieldOf(
                    "secondarystat",
                    Column.Numbers(errors.map { it * 100 }),
                    FieldOptions(displayName = "Errors", unit = "%"),
                ),
                fieldOf(
                    "arc__ok",
                    Column.Numbers(errors.map { 1 - it }),
                    FieldOptions(color = FieldColor(mode = "fixed", fixed = "green")),
                ),
                fieldOf(
                    "arc__failed",
                    Column.Numbers(errors),
                    FieldOptions(color = FieldColor(mode = "fixed", fixed = "red")),
                ),
                fieldOf("icon", services.map { if (it == "database") it else null }),
            ),
    )
}

private fun shopEdges(): Frame {
    val edges =
        edgesFrame(
            "gateway" to "shop",
            "gateway" to "search",
            "shop" to "checkout",
            "checkout" to "payment",
            "checkout" to "stock",
            "stock" to "database",
            "shop" to "database",
            "search" to "database",
            stat = 42.0,
        )
    val line =
        listOf(
            fieldOf("thickness", 3.0, 1.0, 2.0, 2.0, 1.0, 1.0, 1.0, 1.0),
            fieldOf("color", List(8) { if (it == 3) "red" else null }),
            fieldOf("strokedasharray", List(8) { if (it == 7) "6 4" else null }),
        )
    return edges.copy(fields = edges.fields.dropLast(1) + line)
}
