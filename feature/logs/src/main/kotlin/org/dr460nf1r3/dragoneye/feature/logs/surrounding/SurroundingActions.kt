package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch

internal data class SurroundingActions(
    val onBack: () -> Unit = {},
    /** Asks for all lines again. */
    val onRetry: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onLoad: (Direction) -> Unit = {},
    val onOpenLogs: (LogSearch) -> Unit = {},
)
