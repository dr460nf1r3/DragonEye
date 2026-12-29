package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.ui.choice.Choice
import org.dr460nf1r3.dragoneye.core.ui.choice.Choices
import org.dr460nf1r3.dragoneye.core.ui.choice.Options
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.SheetColumn
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun IntervalSheet(
    chosen: RefreshInterval?,
    onChoose: (RefreshInterval?) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { IntervalChoices(chosen, onChoose) }
}

/** Null is off. */
@Composable
internal fun IntervalChoices(
    chosen: RefreshInterval?,
    onChoose: (RefreshInterval?) -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetColumn(modifier) {
        Text(
            text = stringResource(R.string.settings_refresh_dashboards),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.settings_refresh_minimum))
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
