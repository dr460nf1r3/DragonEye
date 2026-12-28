package org.dr460nf1r3.dragoneye.core.ui.address

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.isWebAddress
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet

/**
 * The only way to the browser. Each user who can edit a dashboard or a rule can write an address, so the browser opens
 * it only after the user saw all of it. Any other address than a web page opens nothing.
 */
@Composable
public fun confirmedOpener(onNoBrowser: () -> Unit = {}): (String) -> Unit {
    val browser = LocalUriHandler.current
    var asked by rememberSaveable { mutableStateOf<String?>(null) }
    asked?.let { address ->
        ChoiceSheet(onDismiss = { asked = null }) {
            ChoicePage(title = stringResource(R.string.ui_open_page)) {
                SelectionContainer { Text(address, style = MaterialTheme.typography.bodyLarge) }
                Button(
                    onClick = {
                        asked = null
                        try {
                            browser.openUri(address)
                        } catch (_: IllegalArgumentException) {
                            onNoBrowser()
                        }
                    },
                ) { Text(stringResource(R.string.ui_open)) }
            }
        }
    }
    return { asked = it.takeIf(::isWebAddress) }
}
