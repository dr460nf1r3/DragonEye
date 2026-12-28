package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.wear.compose.material3.MaterialTheme
import org.dr460nf1r3.dragoneye.core.look.Severity

internal enum class TextLook {
    BODY,

    /** For something that the user does not need. */
    QUIET,

    /** For something that is wrong. */
    ALARM,
    ;

    @Composable
    fun color() =
        when (this) {
            BODY -> MaterialTheme.colorScheme.onSurface
            QUIET -> MaterialTheme.colorScheme.onSurfaceVariant
            ALARM -> severityColors(Severity.WARNING).mark
        }

    @Composable
    @ReadOnlyComposable
    fun style(): TextStyle =
        when (this) {
            BODY, ALARM -> MaterialTheme.typography.bodyMedium
            QUIET -> MaterialTheme.typography.bodySmall
        }
}
