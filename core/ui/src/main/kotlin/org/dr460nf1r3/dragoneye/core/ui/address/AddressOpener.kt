package org.dr460nf1r3.dragoneye.core.ui.address

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler

private val WITHOUT_HOST = AddressOpener { error("There is no AddressHost") }

/**
 * Opens an address, but one from a server only after the user confirmed it. It is also the handler of the links that
 * Compose opens itself.
 */
public fun interface AddressOpener : UriHandler {
    public fun open(address: Address)

    override fun openUri(uri: String): Unit = open(ServerAddress(uri))
}

/** The opener of the [AddressHost] around the screens. Another handler would open the address without a question. */
@Composable
@ReadOnlyComposable
public fun addressOpener(): AddressOpener = LocalUriHandler.current as? AddressOpener ?: WITHOUT_HOST
