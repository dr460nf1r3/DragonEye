package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.waitFor

/** How far a dashboard scrolls if a finger moves up on the panel whose [description] starts like this. */
internal fun ComposeContentTestRule.scrollFrom(
    input: DiagramInput,
    description: String,
): Int {
    val scroll = ScrollState(0)
    setContent {
        Themed {
            Column(Modifier.height(400.dp).verticalScroll(scroll)) {
                PanelDiagram(input, Modifier.height(300.dp))
                Box(Modifier.fillMaxWidth().height(900.dp))
            }
        }
    }
    waitFor(hasContentDescription(description, substring = true))
    onNodeWithContentDescription(description, substring = true).performTouchInput { swipeUp() }
    return runOnIdle { scroll.value }
}
