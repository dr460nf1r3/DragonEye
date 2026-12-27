package org.dr460nf1r3.dragoneye.lock

import android.content.Context
import android.content.Intent
import android.provider.Settings

/** The screen of Android where the user sets up a screen lock. */
internal fun Context.openSecuritySettings() {
    startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
}
