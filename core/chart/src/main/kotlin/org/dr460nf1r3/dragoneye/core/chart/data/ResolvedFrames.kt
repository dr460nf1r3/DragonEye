package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** The frames of the fields with the options of the dashboard, so the buckets that come from them have them too. */
internal fun List<PanelField>.resolvedFrames(): List<Frame> =
    groupBy { System.identityHashCode(it.frame) }.values.map { members ->
        members.first().frame.copy(
            fields =
                members.map { member ->
                    val ownName = member.name.takeUnless { member.options.displayName.isNullOrEmpty() }
                    member.field.copy(options = member.options, displayName = ownName ?: member.field.displayName)
                },
        )
    }
