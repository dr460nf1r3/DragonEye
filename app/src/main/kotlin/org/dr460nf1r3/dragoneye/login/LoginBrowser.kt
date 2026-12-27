package org.dr460nf1r3.dragoneye.login

import android.content.ActivityNotFoundException
import androidx.activity.result.ActivityResultCaller
import androidx.browser.auth.AuthTabIntent
import androidx.core.net.toUri
import org.dr460nf1r3.dragoneye.core.auth.LoginRequest

/**
 * The browser step of a login. An Auth Tab gives the redirect back here.
 *
 * A browser without Auth Tab shows a Custom Tab, and its redirect comes to the activity as an intent. Create this
 * together with the activity, because Android delivers the result also to an activity that it created again.
 */
internal class LoginBrowser(
    activity: ActivityResultCaller,
    private val onEnd: (BrowserEnd) -> Unit,
) {
    private val launcher =
        AuthTabIntent.registerActivityResultLauncher(activity) { result ->
            onEnd(result.resultUri?.let { BrowserEnd.Redirect(it.toString()) } ?: BrowserEnd.Closed)
        }

    fun open(request: LoginRequest) {
        try {
            AuthTabIntent.Builder().build().launch(launcher, request.authorizationUrl.toUri(), request.redirectScheme)
        } catch (_: ActivityNotFoundException) {
            onEnd(BrowserEnd.Missing)
        }
    }
}
