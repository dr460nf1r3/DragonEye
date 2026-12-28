package org.dr460nf1r3.dragoneye.core.ui.permission

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

private const val ANDROID_17 = 37

/**
 * Gives a function that asks for the permission that Android 17 needs for an address in the local network. The
 * [onAnswer] is true if the app has the permission. An older Android has no such permission and blocks no address.
 */
@Composable
public fun rememberLocalNetworkRequest(onAnswer: (Boolean) -> Unit): () -> Unit {
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onAnswer)
    return {
        if (Build.VERSION.SDK_INT >= ANDROID_17) {
            permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            onAnswer(true)
        }
    }
}
