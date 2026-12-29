package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/**
 * A row or a tab. The panels above the first row of a dashboard are in a row without a title. A row in another one
 * comes after it in the list and has its key as the [parent].
 */
@Serializable
public data class Row(
    val title: String?,
    val isCollapsed: Boolean,
    val repeat: String?,
    val panels: List<Panel>,
    val key: SectionKey = SectionKey(""),
    val parent: SectionKey? = null,
    val isTab: Boolean = false,
    /** True if the row has a title that Grafana does not show. */
    val isHeaderHidden: Boolean = false,
    /** They count only in this section. */
    val variables: List<Variable> = emptyList(),
    val conditions: Conditions? = null,
)
