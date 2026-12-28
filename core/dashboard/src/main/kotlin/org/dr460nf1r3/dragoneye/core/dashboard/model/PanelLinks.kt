package org.dr460nf1r3.dragoneye.core.dashboard.model

/** The links of a panel for one view. The ones of its values are in the [fields], because each value has other ones. */
public data class PanelLinks(
    val own: List<ResolvedLink>,
    val fields: FieldRules,
)
