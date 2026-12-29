package org.dr460nf1r3.dragoneye.login

import android.content.Intent
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget

/**
 * The redirect of a login that a browser sent to the app.
 *
 * Android keeps the intent that started the app and repeats it when the user opens the app from the recent apps. The
 * redirect in it then belongs to a login that ended long ago. The address of the watch comes with the same action, and
 * it must not end a login that waits for its redirect.
 */
internal fun Intent.loginRedirect(): String? {
    val isRepeated = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
    val isOfWatch = scheme == PhoneTarget.SCHEME
    return dataString.takeIf { action == Intent.ACTION_VIEW && !isRepeated && !isOfWatch }
}
