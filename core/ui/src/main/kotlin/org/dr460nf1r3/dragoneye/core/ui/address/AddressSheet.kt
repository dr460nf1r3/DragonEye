package org.dr460nf1r3.dragoneye.core.ui.address

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.SheetColumn
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** Shows where the [address] leads, or why the app does not open it. */
@Composable
internal fun AddressSheet(
    address: String,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val page = remember(address) { webPageAt(address) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    ChoiceSheet(onDismiss) {
        SheetColumn(gap = MaterialTheme.spacing.sectionGap) {
            if (page == null) Refusal() else Destination(page)
            CompleteAddress(address)
            ChipRow {
                if (page != null) Button(onClick = { onOpen(page.address) }) { Text(stringResource(R.string.ui_open)) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, address)))
                            onDismiss()
                        }
                    },
                ) {
                    Text(stringResource(R.string.ui_copy_address))
                }
            }
        }
    }
}

@Composable
private fun Destination(page: WebPage) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
        Text(
            text = stringResource(R.string.ui_open_page),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = page.writtenHost,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.semantics { heading() },
        )
    }
    if (page.hasOtherLetters) {
        NoticeCard(
            severity = Severity.WARNING,
            title = stringResource(R.string.ui_other_letters),
            explanation = stringResource(R.string.ui_other_letters_hint, page.host),
        )
    }
    if (!page.isEncrypted) {
        NoticeCard(
            severity = Severity.WARNING,
            title = stringResource(R.string.ui_not_encrypted),
            explanation = stringResource(R.string.ui_not_encrypted_hint),
        )
    }
}

@Composable
private fun Refusal() {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
        Text(
            text = stringResource(R.string.ui_page_refused),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.ui_page_refused_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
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
