package org.dr460nf1r3.dragoneye.core.device.settings

import android.app.UiModeManager
import android.content.Context
import org.dr460nf1r3.dragoneye.core.model.ThemeMode

/** Android starts the activities of the app again with the new configuration. */
internal fun Context.applyNightMode(mode: ThemeMode) {
    getSystemService(UiModeManager::class.java).setApplicationNightMode(
        when (mode) {
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
        },
    )
}
