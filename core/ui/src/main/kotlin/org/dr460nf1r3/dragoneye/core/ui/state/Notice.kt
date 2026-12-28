package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable

/** A card about the app itself, which a screen of a feature shows above its own content. */
@Immutable
public data class Notice(
    public val card: @Composable () -> Unit,
)
