package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.Serializable

/**
 * What a chart widget draws, in the format of the module with the widget. For this module it is only text, so a change
 * of the format cannot make the file with the choices of all widgets unreadable.
 */
@Serializable
@JvmInline
public value class StoredChart(
    public val text: String,
)
