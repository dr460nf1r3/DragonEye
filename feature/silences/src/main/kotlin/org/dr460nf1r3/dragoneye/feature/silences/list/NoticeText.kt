package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.isWriteRepeatable
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.refusedText
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.ZoneId

@Composable
@ReadOnlyComposable
internal fun SilenceNotice.text(zone: ZoneId): String =
    when (this) {
        is SilenceNotice.Extended -> {
            stringResource(R.string.silences_extended, timeText(zone).moment(end))
        }

        is SilenceNotice.Ended -> {
            stringResource(R.string.silences_was_ended)
        }

        is SilenceNotice.Failed -> {
            when (refused) {
                is RefusedChange.Extend -> error.refusedText(stringResource(R.string.silences_not_extended))
                is RefusedChange.End -> error.refusedText(stringResource(R.string.silences_not_ended))
                is RefusedChange.Undo -> error.undoText()
            }
        }
    }

// An undo can have two writes, so it is not sure that nothing was changed.
@Composable
@ReadOnlyComposable
private fun StackError.undoText(): String =
    if (this == StackError.AnswerLost) {
        refusedText(title = "")
    } else {
        stringResource(R.string.silences_not_undone, message().title, message().explanation)
    }

@Composable
@ReadOnlyComposable
internal fun SilenceNotice.button(): String? =
    if (this is SilenceNotice.Failed) {
        stringResource(R.string.silences_retry).takeIf { error.isWriteRepeatable }
    } else {
        stringResource(R.string.silences_undo)
    }
