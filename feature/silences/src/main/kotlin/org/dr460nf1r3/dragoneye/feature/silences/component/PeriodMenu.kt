package org.dr460nf1r3.dragoneye.feature.silences.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod

/** A button that asks for how long. */
@Composable
internal fun PeriodMenu(
    text: String,
    onChoose: (SilencePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Box(modifier) {
        FilledTonalButton(onClick = { isOpen = true }) { Text(text) }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            SilencePeriod.entries.forEach { period ->
                DropdownMenuItem(
                    text = { Text(stringResource(period.label)) },
                    onClick = {
                        isOpen = false
                        onChoose(period)
                    },
                )
            }
        }
    }
}
