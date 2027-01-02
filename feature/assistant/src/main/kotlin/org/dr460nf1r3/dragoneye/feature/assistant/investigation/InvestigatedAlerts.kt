package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The part of the screen that another module draws, because that one has the alerts of the server and the actions. */
@Immutable
data class InvestigatedAlerts(
    /** A row for each alert of the investigation, and the actions if it is only one. */
    val rows: @Composable (ProfileId, List<Alert>) -> Unit = { _, _ -> },
    /** The dialogs and messages of the actions, which stay after the rows left the screen. */
    val feedback: @Composable (SnackbarHostState) -> Unit = {},
)
