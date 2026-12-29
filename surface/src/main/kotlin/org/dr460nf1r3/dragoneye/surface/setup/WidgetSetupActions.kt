package org.dr460nf1r3.dragoneye.surface.setup

import androidx.compose.runtime.getValue
import org.dr460nf1r3.dragoneye.core.variableview.VariableEvent

internal data class WidgetSetupActions(
    val onChoose: (id: String) -> Unit = {},
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onVariable: (VariableEvent) -> Unit = {},
    val onSave: () -> Unit = {},
    /** The user signs in and adds a profile there. */
    val onOpenApp: () -> Unit = {},
)
