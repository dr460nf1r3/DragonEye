package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.ui.dialog.QuestionDialog
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private val NUMBER = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)

/** Asks for a number and its unit. */
@Composable
internal fun DurationDialog(
    minutes: Int,
    onChoose: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val first = unitOf(minutes)
    val number = rememberTextFieldState((minutes / first.minutes).toString())
    var unit by rememberSaveable { mutableStateOf(first) }
    val chosen = unit.minutesOf(number.text.toString())
    val limit = SilenceTemplate.MAX_MINUTES / unit.minutes
    QuestionDialog(
        title = stringResource(R.string.silences_duration),
        confirmLabel = stringResource(Icons.string.ui_ok),
        onConfirm = { chosen?.let(onChoose) },
        onDismiss = onDismiss,
        modifier = modifier,
        isConfirmEnabled = chosen != null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
            InputField(
                state = number,
                label = stringResource(R.string.silences_number),
                problem = if (chosen == null) stringResource(R.string.silences_wrong_number, limit) else null,
                keyboardOptions = NUMBER,
                onKeyboardAction = { chosen?.let(onChoose) },
            )
            ConnectedChoice(
                options = DurationUnit.entries,
                chosen = unit,
                onChoose = { unit = it },
                isFilled = true,
            ) { stringResource(it.label) }
        }
    }
}
