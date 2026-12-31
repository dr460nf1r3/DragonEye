package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R

/**
 * Opens the assistant, or null while the active profile has none. `app` provides it around the screens, and each
 * [ScreenTopBar] shows its icon and moves one of its own icons into the menu if it has no space for all of them.
 */
public val LocalAssistant: ProvidableCompositionLocal<(() -> Unit)?> = compositionLocalOf { null }

@Composable
internal fun AssistantButton(onOpen: () -> Unit) {
    IconButton(onOpen) {
        Icon(
            painter = painterResource(R.drawable.ui_eye),
            contentDescription = stringResource(R.string.ui_assistant),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
