package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.dialog.QuestionDialog
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The question before the assistant may do more by itself. The [paragraphs] name the risk. */
@Composable
internal fun WarningDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    vararg paragraphs: String,
) {
    QuestionDialog(
        title = title,
        confirmLabel = confirmLabel,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        mark = Severity.WARNING,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
            paragraphs.forEach { Text(it) }
        }
    }
}
