package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.ProblemText
import java.time.Instant

/** A moment as a line of text, with the [buttons] that change it. */
@Composable
internal fun MomentSection(
    @StringRes title: Int,
    text: String,
    @StringRes problem: Int?,
    picker: PickerContent,
    onChange: (Instant) -> Unit,
    modifier: Modifier = Modifier,
    buttons: @Composable (openPicker: () -> Unit) -> Unit,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    Section(stringResource(title), modifier) {
        Text(text = text, style = MaterialTheme.typography.titleLarge)
        problem?.let { ProblemText(it) }
        buttons { isChoosing = true }
    }
    if (isChoosing) {
        MomentPicker(
            title = stringResource(picker.title),
            moment = picker.moment.atZone(picker.zone),
            onChoose = { chosen ->
                onChange(chosen.toInstant())
                isChoosing = false
            },
            onDismiss = { isChoosing = false },
        )
    }
}
