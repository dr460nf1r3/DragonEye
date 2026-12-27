package org.dr460nf1r3.dragoneye.core.ui.theme

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Whether the user removed animations in the system settings. Follows a change while the app is open. */
@Composable
public fun rememberIsMotionRemoved(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var isRemoved by remember(resolver) { mutableStateOf(resolver.isMotionRemoved()) }
    DisposableEffect(resolver) {
        val observer = SettingObserver { isRemoved = resolver.isMotionRemoved() }
        val setting = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        resolver.registerContentObserver(setting, false, observer)
        isRemoved = resolver.isMotionRemoved()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return isRemoved
}

// The system sets the scale to zero when the user removes animations.
private fun ContentResolver.isMotionRemoved(): Boolean =
    Settings.Global.getFloat(this, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

private class SettingObserver(
    private val onSettingChange: () -> Unit,
) : ContentObserver(Handler(Looper.getMainLooper())) {
    override fun onChange(selfChange: Boolean) {
        onSettingChange()
    }
}
