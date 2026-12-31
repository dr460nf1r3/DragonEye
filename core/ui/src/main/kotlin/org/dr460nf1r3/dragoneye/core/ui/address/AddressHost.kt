package org.dr460nf1r3.dragoneye.core.ui.address

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.ui.R

/**
 * The only place that opens an [Address]. It asks the user before it opens one from a server, also for the links that
 * Compose opens itself. An address that [onOpenInApp] shows in the app needs no question.
 */
@Composable
public fun AddressHost(
    onOpenInApp: suspend (String) -> Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val currentOnOpenInApp by rememberUpdatedState(onOpenInApp)
    var asked by rememberSaveable { mutableStateOf<String?>(null) }
    val opener =
        remember(scope, browser, context) {
            object : AddressOpener {
                override fun open(address: Address) = open(address, onOpenedInApp = {})

                override fun open(
                    address: Address,
                    onOpenedInApp: () -> Unit,
                ) {
                    when (address) {
                        is DocumentationPage -> {
                            browser.openOrExplain(address.page, context)
                        }

                        is ReleasePage -> {
                            browser.openOrExplain(address.version.page, context)
                        }

                        is ServerAddress -> {
                            scope.launch {
                                if (currentOnOpenInApp(address.text)) onOpenedInApp() else asked = address.text
                            }
                        }
                    }
                }
            }
        }
    CompositionLocalProvider(LocalUriHandler provides opener, content = content)
    asked?.let { address ->
        AddressSheet(
            address = address,
            onDismiss = { asked = null },
            onOpen = { page ->
                asked = null
                browser.openOrExplain(page, context)
            },
        )
    }
}

// Android can have no browser, for example in a work profile.
internal fun UriHandler.openOrExplain(
    page: String,
    context: Context,
) {
    try {
        openUri(page)
    } catch (_: IllegalArgumentException) {
        Toast.makeText(context, R.string.ui_no_browser, Toast.LENGTH_LONG).show()
    }
}
