package org.dr460nf1r3.dragoneye.surface.setup

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.testing.fakes.option

internal fun hostIs(value: String) = VariableSelection(mapOf("host" to chosen(value)))

internal fun chosen(value: String) = VariableValue.Chosen(listOf(option(value)))

internal fun dashboardOf(
    title: String,
    isStarred: Boolean = false,
    folder: String? = null,
) = DashboardSummary(
    uid = title.lowercase(),
    title = title,
    folder = folder,
    tags = emptyList(),
    isStarred = isStarred,
)
