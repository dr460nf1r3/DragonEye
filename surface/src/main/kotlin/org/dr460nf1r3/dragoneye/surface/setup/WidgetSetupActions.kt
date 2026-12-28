package org.dr460nf1r3.dragoneye.surface.setup

import androidx.compose.runtime.getValue

internal data class WidgetSetupActions(
    val onChoose: (id: String) -> Unit = {},
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    /** The user signs in and adds a profile there. */
    val onOpenApp: () -> Unit = {},
)
