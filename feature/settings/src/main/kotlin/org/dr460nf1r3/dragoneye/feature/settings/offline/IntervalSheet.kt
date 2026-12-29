package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.ui.choice.Choice
import org.dr460nf1r3.dragoneye.core.ui.choice.Choices
import org.dr460nf1r3.dragoneye.core.ui.choice.Options
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun IntervalSheet(
    chosen: RefreshInterval?,
    onChoose: (RefreshInterval?) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { onClose -> IntervalChoices(chosen, onChoose, onClose) }
}

/** Null is off. */
@Composable
internal fun IntervalChoices(
    chosen: RefreshInterval?,
    onChoose: (RefreshInterval?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceForm(
        title = stringResource(R.string.settings_refresh_dashboards),
        onClose = onClose,
        modifier = modifier,
        explanation = stringResource(R.string.settings_refresh_minimum),
    ) {
        Choices(
            options =
                Options(
                    choices = (listOf(null) + RefreshInterval.entries).map { Choice(value = it, name = it.text()) },
                    chosen = chosen,
                ),
            onChoose = onChoose,
        )
    }
}
