package org.dr460nf1r3.dragoneye.core.ui.navigation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** The page of the app in the system settings, for example for a permission that Android does not ask for again. */
public fun Context.openAppSettings() {
    openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
}

/** The page for the language of the app. Not each phone has it, and then the page of the app opens. */
public fun Context.openLanguageSettings() {
    try {
        openSettings(Settings.ACTION_APP_LOCALE_SETTINGS)
    } catch (_: ActivityNotFoundException) {
        openAppSettings()
    }
}

private fun Context.openSettings(action: String) {
    startActivity(Intent(action, Uri.fromParts("package", packageName, null)))
}
