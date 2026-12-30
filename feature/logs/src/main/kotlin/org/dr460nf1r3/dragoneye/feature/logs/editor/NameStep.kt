package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.logs.logql.isLabelName
import org.dr460nf1r3.dragoneye.feature.logs.R

/** The labels that Loki has. A label without a line in the period is not in the list, so the user can also write it. */
@Composable
internal fun NameStep(
    choices: LabelChoices,
    onChoose: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = rememberTextFieldState()
    val typed = text.text.toString().trim()
    val isNew = isLabelName(typed) && typed !in choices.entries.orEmpty()
    ChoiceList(
        title = stringResource(R.string.logs_choose_label),
        choices = choices,
        search = typed,
        emptyHint = R.string.logs_no_names,
        onChoose = onChoose,
        onClose = onClose,
        modifier = modifier,
        own = typed.takeIf { isNew },
    ) {
        LiteralField(
            text = text,
            label = R.string.logs_label,
            onDone = { if (isLabelName(typed)) onChoose(typed) },
        )
    }
}
