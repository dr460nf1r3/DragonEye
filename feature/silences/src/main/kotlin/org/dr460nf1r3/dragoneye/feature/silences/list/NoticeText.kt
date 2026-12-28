package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.message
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
            val message = error.message()
            stringResource(R.string.silences_failed, message.title, message.explanation)
        }
    }
