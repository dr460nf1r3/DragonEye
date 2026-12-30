package org.dr460nf1r3.dragoneye.feature.silences.component

import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuAnchor

/** A button that asks for how long. */
@Composable
internal fun PeriodMenu(
    text: String,
    onChoose: (SilencePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = SilencePeriod.entries.map { Menu.Entry(stringResource(it.label), onClick = { onChoose(it) }) }
    MenuAnchor(Menu(entries), modifier) { _, onOpenChange ->
        FilledTonalButton(onClick = { onOpenChange(true) }) { Text(text) }
    }
}
