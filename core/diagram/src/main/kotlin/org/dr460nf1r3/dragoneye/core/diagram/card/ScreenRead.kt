package org.dr460nf1r3.dragoneye.core.diagram.card

import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Whether a finger explores the screen. The list is then the first thing that the user gets. */
@Composable
internal fun rememberIsScreenRead(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
    }
}
