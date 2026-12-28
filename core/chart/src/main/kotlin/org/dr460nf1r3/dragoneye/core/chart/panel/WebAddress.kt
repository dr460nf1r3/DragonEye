package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.ui.platform.UriHandler
import org.dr460nf1r3.dragoneye.core.chart.data.isWebAddress

/** The only way from an address of a server to the browser. Any other address opens nothing. */
internal fun UriHandler.openWeb(address: String) {
    if (isWebAddress(address)) openUri(address)
}
