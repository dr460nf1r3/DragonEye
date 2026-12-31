package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.dialog.QuestionDialog
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R

/** Calls [onChoose] for free queries only after the user confirmed the warning. */
@Composable
internal fun AccessSection(
    access: Access,
    onChoose: (Access) -> Unit,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Section(stringResource(R.string.assistant_access)) {
        ConnectedChoice(
            options = Access.entries,
            chosen = access,
            onChoose = { if (it.hasFreeQueries && !access.hasFreeQueries) isAsking = true else onChoose(it) },
            isFilled = true,
            label = { stringResource(it.label) },
        )
        Text(
            text = stringResource(access.hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (isAsking) {
        FreeQueriesDialog(
            onConfirm = {
                isAsking = false
                onChoose(Access.FREE_QUERIES)
            },
            onDismiss = { isAsking = false },
        )
    }
}

@Composable
private fun FreeQueriesDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    QuestionDialog(
        title = stringResource(R.string.assistant_free_question),
        confirmLabel = stringResource(R.string.assistant_free_allow),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        mark = Severity.WARNING,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
            Text(stringResource(R.string.assistant_free_what))
            Text(stringResource(R.string.assistant_free_risk))
            Text(stringResource(R.string.assistant_free_advice))
        }
    }
}

@get:StringRes
private val Access.label: Int
    get() =
        when (this) {
            Access.READ_ONLY -> R.string.assistant_read_only
            Access.SUGGEST_CHANGES -> R.string.assistant_suggest
            Access.FREE_QUERIES -> R.string.assistant_free
        }

@get:StringRes
private val Access.hint: Int
    get() =
        when (this) {
            Access.READ_ONLY -> R.string.assistant_read_only_hint
            Access.SUGGEST_CHANGES -> R.string.assistant_suggest_hint
            Access.FREE_QUERIES -> R.string.assistant_free_hint
        }
