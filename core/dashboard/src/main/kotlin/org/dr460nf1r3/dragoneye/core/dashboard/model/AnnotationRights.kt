package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What Grafana permits the user to do with the annotations of a dashboard. */
@Serializable
public data class AnnotationRights(
    @SerialName("canAdd")
    val isAddingAllowed: Boolean = false,
    @SerialName("canEdit")
    val isEditingAllowed: Boolean = false,
    @SerialName("canDelete")
    val isDeletingAllowed: Boolean = false,
)
