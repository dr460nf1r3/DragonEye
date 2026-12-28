package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.CoroutineScope
import org.dr460nf1r3.dragoneye.core.dashboard.VariableEditor
import javax.inject.Inject

internal class VariableControls
    @Inject
    constructor(
        private val kept: KeptChoices,
        private val editor: VariableEditor,
    ) {
        fun controlOf(
            connection: DashboardConnection,
            scope: CoroutineScope,
        ) = VariableControl(
            dashboard = connection.dashboard,
            kept = kept,
            editor = editor,
            scope = scope,
            onRetry = connection::reload,
        )
    }
