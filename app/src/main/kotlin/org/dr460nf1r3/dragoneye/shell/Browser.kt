package org.dr460nf1r3.dragoneye.shell

import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.UriHandler
import org.dr460nf1r3.dragoneye.R

/** Opens the links in the screens with the [platform]. A phone without a browser shows a message. */
internal class Browser(
    private val context: Context,
    private val platform: UriHandler,
) : UriHandler {
    override fun openUri(uri: String) {
        try {
            platform.openUri(uri)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, R.string.app_no_browser, Toast.LENGTH_LONG).show()
        }
    }
}
