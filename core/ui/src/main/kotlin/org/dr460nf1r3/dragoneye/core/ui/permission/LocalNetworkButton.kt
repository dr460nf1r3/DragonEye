package org.dr460nf1r3.dragoneye.core.ui.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import org.dr460nf1r3.dragoneye.core.ui.state.ActionButton
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val ANDROID_17 = 37

/**
 * Asks for the permission that Android 17 needs for an address in the local network.
 *
 * An older Android has no such permission and never blocks an address.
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
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            isRefused = !isGranted
            if (isGranted) onGrant()
        }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier = modifier,
    ) {
        ActionButton(
            label = R.string.ui_local_network_allow,
            onClick = {
                if (Build.VERSION.SDK_INT >= ANDROID_17) {
                    permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                } else {
                    onGrant()
                }
            },
        )
        if (isRefused) {
            Text(
                text = stringResource(R.string.ui_local_network_refused),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(onClick = context::openAppSettings) { Text(stringResource(R.string.ui_app_settings)) }
        }
    }
}

private fun Context.openAppSettings() {
    val app = Uri.fromParts("package", packageName, null)
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
}
