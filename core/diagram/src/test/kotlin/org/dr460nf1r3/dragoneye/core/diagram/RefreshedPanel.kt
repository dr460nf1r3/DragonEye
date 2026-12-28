package org.dr460nf1r3.dragoneye.core.diagram

import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.ZoneOffset

/** A panel on a whole screen that gets new data while the user looks at it. */
internal class RefreshedPanel(
    private val compose: ComposeContentTestRule,
    content: PanelContent,
    private val files: PanelFiles = SampleFiles(),
) {
    private val panel = panelOf(content)
    private var data by mutableStateOf(dataOf())

    fun show(vararg frames: Frame) {
        data = dataOf(*frames)
        compose.setContent {
            Themed {
                LargePanelDiagram(DiagramInput(panel = panel, data = data, zone = ZoneOffset.UTC, files = files))
            }
        }
        compose.awaitCalculation()
    }

    /** Draws each frame until a [sign] of the new data is there, because the old picture must not mix with it. */
    fun refresh(
        vararg frames: Frame,
        sign: () -> Boolean,
    ) {
        compose.runOnIdle { data = dataOf(*frames) }
        compose.waitFor("The result is not there") {
            compose.onRoot().captureToImage()
            sign()
        }
        compose.onRoot().captureToImage()
    }

    fun press(label: String) {
        compose.onNode(hasText(label) and hasClickAction()).performClick()
        compose.waitForIdle()
    }

    fun has(text: String): Boolean =
        compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    fun isDescribed(text: String): Boolean =
        compose.onAllNodes(hasContentDescription(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    companion object {
        /** A user of TalkBack gets the list first. */
        fun startScreenReader() {
            val manager =
                RuntimeEnvironment.getApplication().getSystemService(AccessibilityManager::class.java)
            shadowOf(manager).setTouchExplorationEnabled(true)
        }
    }
}
