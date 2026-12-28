package org.dr460nf1r3.dragoneye.login

import android.content.Intent

/**
 * The redirect of a login that a browser sent to the app.
 *
 * Android keeps the intent that started the app and repeats it when the user opens the app from the recent apps. The
 * redirect in it then belongs to a login that ended long ago.
 */
internal fun Intent.loginRedirect(): String? {
    val isRepeated = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
    return dataString.takeIf { action == Intent.ACTION_VIEW && !isRepeated }
}
