package org.dr460nf1r3.dragoneye.feature.settings.overview

internal data class Choice<T>(
    val value: T,
    val name: String,
    val explanation: String? = null,
)
