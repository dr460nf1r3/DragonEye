package org.dr460nf1r3.dragoneye.core.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/**
 * The [request] of the user until the share sheet is open. It ends when the user leaves the app, because the app lock
 * can come before the content is ready.
 */
@Stable
public class Sharing<T : Any> internal constructor(
    private val context: Context,
) {
    public var request: T? by mutableStateOf(null)
        private set

    public fun ask(content: T) {
        request = content
    }

    public fun end() {
        request = null
    }

    /** Opens the share sheet, unless the user left the app since the request. */
    public fun open(content: ShareContent) {
        if (request == null) return
        end()
        context.startActivity(Intent.createChooser(content.toIntent(), null))
    }
}

/** For content that is ready at once, use [Sharing.ask] and [Sharing.open] one after the other. */
@Composable
public fun <T : Any> rememberSharing(): Sharing<T> {
    val context = LocalContext.current
    val sharing = remember(context) { Sharing<T>(context) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { sharing.end() }
    return sharing
}

internal fun ShareContent.toIntent(): Intent {
    val intent = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_SUBJECT, title)
    return when (this) {
        is ShareContent.Words -> {
            intent.setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        }

        is ShareContent.Document -> {
            val uri = address.toUri()
            intent
                .setType(type)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .apply { clipData = ClipData.newRawUri(title, uri) }
        }
    }
}
