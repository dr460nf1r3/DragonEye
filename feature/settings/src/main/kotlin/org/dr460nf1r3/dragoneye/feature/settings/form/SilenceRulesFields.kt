package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun SilenceRulesFields(
    state: ProfileFormState.Editing,
    onChange: (SilenceRulesForm) -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = state.form.silences
    Section(stringResource(R.string.settings_silences), modifier, itemGap = MaterialTheme.spacing.partGap) {
        FormTextField(
            value = form.minutes,
            onValueChange = { onChange(form.copy(minutes = it)) },
            label = R.string.settings_acknowledgement,
            hint = R.string.settings_acknowledgement_hint,
            problem = state.problems[FormField.ACKNOWLEDGEMENT],
            keyboard = NUMBER,
        )
        FormTextField(
            value = form.limit,
            onValueChange = { onChange(form.copy(limit = it)) },
            label = R.string.settings_limit,
            hint = R.string.settings_limit_hint,
            problem = state.problems[FormField.CONFIRMATION_LIMIT],
            keyboard = NUMBER,
        )
    }
}
