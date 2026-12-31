package org.dr460nf1r3.dragoneye.feature.silences.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice

/** The usual durations. None is chosen if the [minutes] are another one, or null. */
@Composable
internal fun PeriodChoice(
    minutes: Int?,
    onChoose: (SilencePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    ConnectedChoice(
        options = SilencePeriod.entries,
        chosen = SilencePeriod.entries.find { it.minutes == minutes },
        onChoose = onChoose,
        modifier = modifier,
    ) { stringResource(it.label) }
}
