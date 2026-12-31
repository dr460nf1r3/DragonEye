package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.PeriodChoice
import org.dr460nf1r3.dragoneye.feature.silences.component.minutes
import java.time.Duration

@Composable
internal fun DurationSection(
    minutes: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    Section(stringResource(R.string.silences_duration), modifier) {
        Text(
            text = timeText().duration(Duration.ofMinutes(minutes.toLong()), isShort = false),
            style = MaterialTheme.typography.titleLarge,
        )
        ChipRow {
            PeriodChoice(minutes, onChoose = { onChange(it.minutes) })
            OtherButton(
                text = stringResource(R.string.silences_other_duration),
                onClick = { isChoosing = true },
                modifier = Modifier.heightIn(min = ConnectedButtonHeight),
            )
        }
    }
    if (isChoosing) {
        DurationDialog(
            minutes = minutes,
            onChoose = { chosen ->
                isChoosing = false
                onChange(chosen)
            },
            onDismiss = { isChoosing = false },
        )
    }
}
