package org.dr460nf1r3.dragoneye.feature.settings.backup

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.core.app.ActivityOptionsCompat
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

/** Stands for the picker of Android. It makes the empty file of a new backup, as the real one does. */
internal class FilePicker(
    private val files: FakeBackupFiles,
) : ActivityResultRegistry() {
    /** What the user chooses, or null if they go back. */
    var choice: String? = PLACE
    var isInstalled = true

    /** The names and the types that the app asks for. */
    val requests = mutableListOf<Any?>()

    override fun <I, O> onLaunch(
        requestCode: Int,
        contract: ActivityResultContract<I, O>,
        input: I,
        options: ActivityOptionsCompat?,
    ) {
        if (!isInstalled) throw ActivityNotFoundException()
        requests += if (input is Array<*>) input.toList() else input
        if (input is String) choice?.let { files.files.putIfAbsent(it, byteArrayOf()) }
        dispatchResult(requestCode, choice?.let(Uri::parse))
    }
}

@Composable
internal fun PhoneWith(
    picker: FilePicker,
    content: @Composable () -> Unit,
) {
    val owner =
        remember(picker) {
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry = picker
            }
        }
    CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
        DragonEyeTheme(isMotionRemoved = true, content = content)
    }
}
