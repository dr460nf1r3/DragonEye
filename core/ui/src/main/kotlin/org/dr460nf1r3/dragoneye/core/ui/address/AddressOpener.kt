package org.dr460nf1r3.dragoneye.core.ui.address

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler

private val WITHOUT_HOST = AddressOpener { error("There is no AddressHost") }

/**
 * Opens an address, but one from a server only after the user confirmed it. It is also the handler of the links that
 * Compose opens itself.
 */
public fun interface AddressOpener : UriHandler {
    public fun open(address: Address)

    /** Also calls [onOpenedInApp] if the app itself shows the address, and not for a page in the browser. */
    public fun open(
        address: Address,
        onOpenedInApp: () -> Unit,
    ): Unit = open(address)

    override fun openUri(uri: String): Unit = open(ServerAddress(uri))
}

/** The opener of the [AddressHost] around the screens. Another handler would open the address without a question. */
@Composable
@ReadOnlyComposable
public fun addressOpener(): AddressOpener = LocalUriHandler.current as? AddressOpener ?: WITHOUT_HOST

/** Calls [onOpenedInApp] after the app itself shows an address of the [content], which can be above the new screen. */
@Composable
public fun OpenedInApp(
    onOpenedInApp: () -> Unit,
    content: @Composable () -> Unit,
) {
    val opener = addressOpener()
    val currentOnOpenedInApp by rememberUpdatedState(onOpenedInApp)
    val closing = remember(opener) { AddressOpener { opener.open(it) { currentOnOpenedInApp() } } }
    CompositionLocalProvider(LocalUriHandler provides closing, content = content)
}
