package org.dr460nf1r3.dragoneye.feature.notifications.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

private const val PERMISSION = Manifest.permission.POST_NOTIFICATIONS

/** The [permission] at the moment, and [ask] for the button that changes it. */
internal data class PermissionRequest(
    val permission: NotificationPermission,
    val ask: () -> Unit,
)

/**
 * Android shows its dialog until the second refusal. It also shows none if that refusal is from an earlier start of the
 * app, and then answers at once. The next press thus opens the system settings.
 */
@Composable
internal fun rememberPermissionRequest(): PermissionRequest {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var isGranted by remember { mutableStateOf(context.canNotify()) }
    var isRefused by rememberSaveable { mutableStateOf(false) }
    val dialog =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { answer ->
            isGranted = answer
            isRefused = !answer && activity?.shouldShowRequestPermissionRationale(PERMISSION) == false
        }
    LifecycleResumeEffect(context) {
        isGranted = context.canNotify()
        onPauseOrDispose {}
    }
    return when {
        isGranted -> PermissionRequest(NotificationPermission.GRANTED, ask = {})
        isRefused -> PermissionRequest(NotificationPermission.REFUSED, context::openNotificationSettings)
        else -> PermissionRequest(NotificationPermission.MISSING) { dialog.launch(PERMISSION) }
    }
}

private fun Context.canNotify() = checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

private fun Context.openNotificationSettings() {
    startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
}
