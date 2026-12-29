package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import org.dr460nf1r3.dragoneye.core.model.Logger

/** Gets the type of each error that stops the drawing of a panel. */
public val LocalPanelLogger: ProvidableCompositionLocal<Logger?> = staticCompositionLocalOf { null }
