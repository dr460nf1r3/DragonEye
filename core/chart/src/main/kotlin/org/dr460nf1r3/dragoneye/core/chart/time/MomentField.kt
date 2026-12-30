package org.dr460nf1r3.dragoneye.core.chart.time

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.dialog.DateDialog
import org.dr460nf1r3.dragoneye.core.ui.dialog.TimeDialog
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjuster

private enum class Picker { DATE, TIME }

/** Two buttons, for the date and for the clock of one [moment]. The [label] says what the moment is. */
@Composable
public fun MomentField(
    label: String,
    moment: ZonedDateTime,
    onChange: (ZonedDateTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    val time = timeText(moment.zone)
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.headingGap), modifier = modifier) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        ChipRow {
            SecondButton(time.date(moment.toInstant()), onClick = { picker = Picker.DATE })
            SecondButton(time.clock(moment.toInstant()), onClick = { picker = Picker.TIME })
        }
    }
    val close = { picker = null }
    val choose = { part: TemporalAdjuster ->
        onChange(moment.with(part))
        close()
    }
    when (picker) {
        Picker.DATE -> DateDialog(moment.toLocalDate(), onChoose = choose, onDismiss = close)
        Picker.TIME -> TimeDialog(title = label, time = moment.toLocalTime(), onChoose = choose, onDismiss = close)
        null -> Unit
    }
}
