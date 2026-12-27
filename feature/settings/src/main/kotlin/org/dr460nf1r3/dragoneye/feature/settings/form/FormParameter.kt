package org.dr460nf1r3.dragoneye.feature.settings.form

import kotlinx.serialization.Serializable

@Serializable
data class FormParameter(
    val name: String = "",
    val value: String = "",
)
