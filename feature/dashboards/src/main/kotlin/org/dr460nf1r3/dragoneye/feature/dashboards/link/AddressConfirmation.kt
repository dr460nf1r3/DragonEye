package org.dr460nf1r3.dragoneye.feature.dashboards.link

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
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/**
 * The only way of the dashboards to a web page. Each user who can edit the dashboard can write the address, so the
 * browser opens it only after the user saw all of it.
 */
@Composable
internal fun confirmedOpener(): (String) -> Unit {
    val browser = LocalUriHandler.current
    var asked by rememberSaveable { mutableStateOf<String?>(null) }
    asked?.let { address ->
        ChoiceSheet(onDismiss = { asked = null }) {
            ChoicePage(title = stringResource(R.string.dashboards_open_page)) {
                SelectionContainer { Text(address, style = MaterialTheme.typography.bodyLarge) }
                Button(
                    onClick = {
                        asked = null
                        browser.openUri(address)
                    },
                ) { Text(stringResource(R.string.dashboards_open)) }
            }
        }
    }
    return { asked = it }
}
