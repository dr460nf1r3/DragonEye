package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

/** Stands for the browser and keeps the addresses that it would open. */
@Stable
internal class OpenedPages : UriHandler {
    val addresses = mutableListOf<String>()

    override fun openUri(uri: String) {
        addresses += uri
    }

    @Composable
    fun Around(content: @Composable () -> Unit) {
        DragonEyeTheme(isMotionRemoved = true) {
            CompositionLocalProvider(LocalUriHandler provides this, content = content)
        }
    }
}
