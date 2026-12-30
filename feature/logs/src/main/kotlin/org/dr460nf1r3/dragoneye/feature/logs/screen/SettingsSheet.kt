package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R

/** All of them are in `LogQuery.LIMITS`. */
internal val limitChoices = listOf(100, 200, 500, 1_000, 2_000)

/** How all profiles show their lines. */
@Composable
internal fun SettingsSheet(
    settings: LogSettings,
    onChange: (change: (LogSettings) -> LogSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { onClose ->
        ChoiceForm(
            title = stringResource(R.string.logs_display),
            onClose = onClose,
            gap = MaterialTheme.spacing.sectionGap,
        ) {
            SwitchRow(
                name = stringResource(R.string.logs_wrap),
                hint = stringResource(R.string.logs_wrap_hint),
                isOn = settings.isWrapped,
                onChange = { isOn -> onChange { it.copy(isWrapped = isOn) } },
            )
            Section(stringResource(R.string.logs_limit)) {
                ConnectedChoice(
                    options = limitChoices,
                    chosen = settings.limit,
                    onChoose = { limit -> onChange { it.copy(limit = limit) } },
                    isFilled = true,
                ) { stringResource(R.string.logs_number, it) }
                Text(
                    text = stringResource(R.string.logs_limit_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
