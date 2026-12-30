package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet

/** Changes a [matcher] of the selector, or makes a new one if it is null. The label comes first, and then its value. */
@Composable
internal fun MatcherSheet(
    matcher: LabelMatcher?,
    choices: LabelChoices,
    onAsk: (label: String?) -> Unit,
    onDone: (LabelMatcher) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(matcher?.name) }
    val currentOnAsk by rememberUpdatedState(onAsk)
    SideEffect(name) { currentOnAsk(name) }
    val shown = choices.onlyFor(name)
    ChoiceSheet(onDismiss) { onClose ->
        val label = name
        if (label == null) {
            NameStep(choices = shown, onChoose = { name = it }, onClose = onClose)
        } else {
            ValueStep(
                first = matcher?.takeIf { it.name == label } ?: LabelMatcher(name = label, value = ""),
                choices = shown,
                onRename = { name = null },
                onDone = onDone,
                onClose = onClose,
                onRemove = onRemove.takeIf { matcher != null },
            )
        }
    }
}

// The first frame after a change of the label still has the list from before.
private fun LabelChoices.onlyFor(label: String?): LabelChoices = takeIf { it.label == label } ?: LabelChoices(label)
