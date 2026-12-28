package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.type

/** The keys that a chart and a diagram have in common. */
public object CommandKeys {
    // On many keyboards the plus is on the key of the equals sign.
    public val ZoomIn: List<Key> = listOf(Key.Plus, Key.Equals, Key.NumPadAdd)
    public val ZoomOut: List<Key> = listOf(Key.Minus, Key.NumPadSubtract)
}

/** Whether a key goes down for the app. Together with Ctrl, Alt or Meta a key belongs to Android. */
public val KeyEvent.isCommand: Boolean
    get() = type == KeyEventType.KeyDown && !(isCtrlPressed || isAltPressed || isMetaPressed)
