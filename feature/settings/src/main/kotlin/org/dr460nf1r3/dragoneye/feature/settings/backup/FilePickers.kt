package org.dr460nf1r3.dragoneye.feature.settings.backup

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

private const val UNKNOWN_TYPE = "application/octet-stream"
private val EACH_TYPE = arrayOf("*/*")

/**
 * Gives a function that opens the picker for a new file with a name. The [onChoose] gets the address, also in a new
 * process if Android ended the one that opened the picker. Android does not know the files of the app. With
 * another type than [UNKNOWN_TYPE], the app that stores the file adds the extension of the type to its name.
 */
@Composable
internal fun rememberPlacePicker(
    onChoose: (String) -> Unit,
    onNoPicker: () -> Unit,
): (String) -> Unit {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(UNKNOWN_TYPE)) { uri ->
            uri?.let { onChoose(it.toString()) }
        }
    return { name -> launcher.open(name, onNoPicker) }
}

/**
 * The same for a file that is already there. An app can give an unknown file each type, so a filter would hide a backup
 * that came through a cloud or a mail.
 */
@Composable
internal fun rememberFilePicker(
    onChoose: (String) -> Unit,
    onNoPicker: () -> Unit,
): () -> Unit {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { onChoose(it.toString()) }
        }
    return { launcher.open(EACH_TYPE, onNoPicker) }
}

private fun <I> ActivityResultLauncher<I>.open(
    input: I,
    onNoPicker: () -> Unit,
) {
    try {
        launch(input)
    } catch (_: ActivityNotFoundException) {
        onNoPicker()
    }
}
