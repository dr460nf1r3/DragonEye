package org.dr460nf1r3.dragoneye.feature.notifications.component

internal data class Option<T>(
    val value: T,
    val name: String,
    val hint: String? = null,
)
