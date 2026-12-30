package org.dr460nf1r3.dragoneye.core.ui.dialog

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.look.Severity

@Composable
internal fun Deletion(
    onConfirm: () -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    DeletionDialog(
        title = "Delete this annotation?",
        text = "Grafana deletes it for all users. You cannot undo this.",
        onDelete = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun Question() {
    QuestionDialog(
        title = "Silence 12 alerts?",
        confirmLabel = "Silence",
        onConfirm = {},
        onDismiss = {},
        mark = Severity.WARNING,
    ) { Text("Nobody gets a notification about them until the silence ends.") }
}
