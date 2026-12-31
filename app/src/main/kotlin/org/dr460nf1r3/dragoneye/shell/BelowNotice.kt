package org.dr460nf1r3.dragoneye.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The [content] below a [notice] that belongs to no screen. The [content] can have another notice of this kind, because
 * the first one uses the space of the status bar.
 */
@Composable
internal fun BelowNotice(
    notice: (@Composable (Modifier) -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    val edges = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Surface(modifier) {
        Column {
            notice?.invoke(Modifier.windowInsetsPadding(edges).padding(MaterialTheme.spacing.cardPadding))
            Box(if (notice == null) Modifier.weight(1f) else Modifier.weight(1f).consumeWindowInsets(top)) { content() }
        }
    }
}
