package org.dr460nf1r3.dragoneye.core.ui.permission

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.NoticeButton
import org.dr460nf1r3.dragoneye.core.ui.navigation.openAppSettings
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * Asks for the permission for the local network after a connection failed without it.
 *
 * Android does not show its dialog again after the second refusal, so a refusal also offers the system settings.
 */
@Composable
public fun LocalNetworkButton(
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isRefused by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val request =
        rememberLocalNetworkRequest { isGranted ->
            isRefused = !isGranted
            if (isGranted) onGrant()
        }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier = modifier,
    ) {
        FirstButton(stringResource(R.string.ui_local_network_allow), onClick = request)
        if (isRefused) {
            Text(
                text = stringResource(R.string.ui_local_network_refused),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            NoticeButton(text = stringResource(R.string.ui_app_settings), onClick = context::openAppSettings)
        }
    }
}
