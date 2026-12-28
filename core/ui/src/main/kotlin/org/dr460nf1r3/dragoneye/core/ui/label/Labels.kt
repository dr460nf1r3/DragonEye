package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.runtime.Immutable

/** Tells Compose that the map does not change, so equal labels are not drawn again. */
@Immutable
public data class Labels(
    val values: Map<String, String>,
)
