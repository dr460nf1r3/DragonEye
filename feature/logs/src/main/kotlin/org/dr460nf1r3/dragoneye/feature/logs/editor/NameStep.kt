package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.logs.logql.isLabelName
import org.dr460nf1r3.dragoneye.feature.logs.R

/** The labels that Loki has. A label without a line in the period is not in the list, so the user can also write it. */
@Composable
internal fun NameStep(
    choices: LabelChoices,
    onChoose: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = rememberTextFieldState()
    val typed = text.text.toString().trim()
    val isNew = isLabelName(typed) && typed !in choices.entries.orEmpty()
    ChoiceList(
        choices = choices,
        search = typed,
        emptyHint = R.string.logs_no_names,
        onChoose = onChoose,
        modifier = modifier,
        own = typed.takeIf { isNew },
    ) {
        Text(
            text = stringResource(R.string.logs_choose_label),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.semantics { heading() },
        )
        LiteralField(
            text = text,
            label = R.string.logs_label,
            onDone = { if (isLabelName(typed)) onChoose(typed) },
        )
    }
}
