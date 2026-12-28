package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

/** A result and options that a broken or a hostile server can send. Without a [content] it is the usual one. */
internal data class HostileCase(
    val name: String,
    val frames: List<Frame> = listOf(hostileFrame()),
    val options: FieldOptions = FieldOptions(),
    val content: PanelContent? = null,
    /** Without the range of the dashboard, the times of the data give the axis. */
    val hasRange: Boolean = true,
)
