package org.dr460nf1r3.dragoneye.shell

import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.UriHandler
import org.dr460nf1r3.dragoneye.R

/**
 * Opens the links in the screens with the [platform]. A phone without a browser shows a message, and also one where the
 * app that wants the link does not let another app start it.
 */
internal class Browser(
    private val context: Context,
    private val platform: UriHandler,
) : UriHandler {
    override fun openUri(uri: String) {
        try {
            platform.openUri(uri)
        } catch (_: IllegalArgumentException) {
            showProblem()
        } catch (_: SecurityException) {
            showProblem()
        }
    }

    private fun showProblem() = Toast.makeText(context, R.string.app_no_browser, Toast.LENGTH_LONG).show()
}
