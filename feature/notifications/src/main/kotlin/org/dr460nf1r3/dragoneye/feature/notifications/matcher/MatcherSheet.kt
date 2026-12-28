package org.dr460nf1r3.dragoneye.feature.notifications.matcher

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.isPermitted
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.SheetColumn
import org.dr460nf1r3.dragoneye.core.ui.matcher.MatcherFields
import org.dr460nf1r3.dragoneye.core.ui.matcher.Matchers
import org.dr460nf1r3.dragoneye.feature.notifications.R

private const val PARTS = 3

private val SAVER =
    listSaver<List<LabelMatcher>, String>(
        save = { all -> all.flatMap { listOf(it.name, it.operation.name, it.value) } },
        restore = { texts ->
            texts.chunked(PARTS) { (name, operation, value) ->
                LabelMatcher(name = name, value = value, operation = LabelMatcher.Operation.valueOf(operation))
            }
        },
    )

/** It has a button, unlike the other settings, because half of a matcher would hide alerts while the user types. */
@Composable
internal fun MatcherSheet(
    matchers: Matchers,
    onSave: (List<LabelMatcher>) -> Unit,
    onClose: () -> Unit,
) {
    var draft by rememberSaveable(stateSaver = SAVER) { mutableStateOf(matchers.items) }
    var isRefused by rememberSaveable { mutableStateOf(false) }
    val hasInvalid = draft.any { !it.isValid }
    ChoiceSheet(onClose) {
        SheetColumn {
            Text(
                text = stringResource(R.string.notifications_matchers),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.notifications_matchers_explanation))
            MatcherFields(
                matchers = Matchers(draft),
                hasInvalid = isRefused,
                onChange = { changed ->
                    draft = changed
                    isRefused = false
                },
                problem = R.string.notifications_matchers_large.takeIf { isRefused && !hasInvalid },
            )
            Button(
                onClick = { if (draft.isPermitted()) onSave(draft) else isRefused = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.notifications_matchers_save)) }
        }
    }
}
