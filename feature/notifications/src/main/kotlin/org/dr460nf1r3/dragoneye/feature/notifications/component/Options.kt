package org.dr460nf1r3.dragoneye.feature.notifications.component

import androidx.compose.runtime.Immutable

@Immutable
internal data class Options<T>(
    val all: List<Option<T>>,
    val chosen: T,
)
