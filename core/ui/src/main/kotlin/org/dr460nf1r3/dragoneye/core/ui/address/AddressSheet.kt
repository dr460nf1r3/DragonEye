package org.dr460nf1r3.dragoneye.core.ui.address

import android.content.ClipData
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** Shows where the [address] leads, or why the app does not open it. */
@Composable
internal fun AddressSheet(
    address: String,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val page = remember(address) { webPageAt(address) }
    val shown = page?.address ?: address
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    ChoiceSheet(onDismiss) { onClose ->
        ChoiceForm(
            title = stringResource(if (page == null) R.string.ui_page_refused else R.string.ui_open_page),
            onClose = onClose,
            explanation = if (page == null) stringResource(R.string.ui_page_refused_hint) else null,
            gap = MaterialTheme.spacing.sectionGap,
        ) {
            page?.let { Destination(it) }
            CompleteAddress(shown)
            ChipRow {
                if (page != null) FirstButton(stringResource(R.string.ui_open), onClick = { onOpen(page.address) })
                SecondButton(
                    text = stringResource(R.string.ui_copy_address),
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, shown)))
                            onDismiss()
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun Destination(page: WebPage) {
    Text(page.writtenHost, style = MaterialTheme.typography.titleLargeEmphasized)
    AddressWarnings(page)
}

@Composable
private fun CompleteAddress(address: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        SelectionContainer(Modifier.padding(MaterialTheme.spacing.cardPadding)) {
            Text(address, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
        }
    }
}
