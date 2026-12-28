package org.dr460nf1r3.dragoneye.feature.settings.overview

import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.model.ThemeMode

internal data class AppearanceActions(
    val onChooseMode: (ThemeMode) -> Unit = {},
    val onChooseColors: (ThemeColors) -> Unit = {},
)
