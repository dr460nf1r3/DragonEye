package org.dr460nf1r3.dragoneye.feature.logs.detail

import android.content.ClipData
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.feature.logs.R

// Android refuses a message between two apps above one megabyte, and a character has two bytes.
private const val MAX_COPIED = 256 * 1024

internal fun String.canBeCopied(): Boolean = length <= MAX_COPIED

/** Copies a text. Android then shows what it copied. */
@Composable
internal fun rememberCopy(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.logs_log_line)
    return { text ->
        if (text.canBeCopied()) {
            scope.launch { clipboard.setClipEntry(ClipData.newPlainText(label, text).toClipEntry()) }
        }
    }
}
