package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.ui.platform.LocalUriHandler
import org.dr460nf1r3.dragoneye.core.ui.address.Address
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
import org.dr460nf1r3.dragoneye.testing.screens.Themed

/** Stands for the sheet of the app and keeps the addresses that it would show. */
@Stable
internal class OpenedPages {
    val addresses = mutableListOf<Address>()
    private val opener = AddressOpener { addresses += it }

    @Composable
    fun Around(content: @Composable () -> Unit) {
        Themed {
            CompositionLocalProvider(LocalUriHandler provides opener, content = content)
        }
    }
}
