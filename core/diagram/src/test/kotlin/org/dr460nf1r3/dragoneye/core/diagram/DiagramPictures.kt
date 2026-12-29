package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.robolectric.RuntimeEnvironment
import java.time.ZoneOffset

internal const val SMALL_PHONE = "w400dp-h300dp-notnight-xhdpi"
internal const val CYLINDER =
    """<svg viewBox="0 0 24 24"><path d="M4,5C4,1 20,1 20,5V19C20,23 4,23 4,19ZM6,9C10,11 14,11 18,9V11C14,13 10,13 6,11Z"/></svg>"""

/** A panel with its data and files, as the dashboard and the whole screen show it. */
internal class DiagramPictures(
    private val compose: ComposeContentTestRule,
    panel: Panel,
    data: PanelData,
    files: PanelFiles = SampleFiles(),
) {
    private val input = DiagramInput(panel = panel, data = data, zone = ZoneOffset.UTC, files = files)

    /** The size of a card in the grid of a phone. */
    fun small(name: String) {
        show {
            PanelDiagram(input, Modifier.height(220.dp))
        }
        compose.windowPicture(name)
    }

    /** With an [element], the user opened the list and touched it there. */
    fun large(
        name: String,
        element: String? = null,
    ) {
        showLarge()
        if (element != null) {
            openList()
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(element))
            press(element)
        }
        compose.windowPicture(name)
    }

    /** A heat layer comes from another thread after the map. Its colours are the only warm ones of the picture. */
    fun warm(name: String) {
        showLarge()
        compose.waitFor("The heat layer is not there") { compose.hasWarmColor() }
        compose.windowPicture(name)
    }

    /** After the user touched one thing with each of these [labels]. The [sign] is a part of the result. */
    fun touched(
        name: String,
        vararg labels: String,
        sign: SemanticsMatcher? = null,
    ) {
        showLarge()
        labels.forEach { label ->
            press(label)
            compose.awaitCalculation()
        }
        if (sign != null) compose.waitFor(sign)
        compose.windowPicture(name)
    }

    fun list(name: String) {
        showLarge()
        openList()
        compose.windowPicture(name)
    }

    private fun openList() = press(text(R.string.diagram_list))

    // A touch would leave a ripple in the picture, which moves with the clock of Android.
    private fun press(label: String) =
        compose.onNode(hasText(label) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)

    private fun showLarge() =
        show {
            LargePanelDiagram(input, Modifier.fillMaxSize())
        }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            Themed {
                Box(Modifier.padding(MaterialTheme.spacing.screenMargin)) { content() }
            }
        }
        compose.awaitCalculation()
    }

    private fun text(id: Int) = RuntimeEnvironment.getApplication().getString(id)
}

private const val STEP = 16
private const val WARMTH = 0.2f

private fun ComposeContentTestRule.hasWarmColor(): Boolean {
    val pixels = onRoot().captureToImage().toPixelMap()
    return (0 until pixels.height step STEP).any { y ->
        (0 until pixels.width step STEP).any { x -> pixels[x, y].run { red - blue > WARMTH } }
    }
}
