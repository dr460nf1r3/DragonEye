package org.dr460nf1r3.dragoneye.surface.setup

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelReader
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.snapshot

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

/** The dashboard has a variable that the panel uses, one that it hides and one that the panel does not use. */
internal fun FakePanelReader.addVariables() {
    variables[PanelKey("7")] = setOf(VariableKey("host"), VariableKey("secret"))
    resolution = { selection ->
        val host = customVariable("host", listOf("web-1", "web-2"))
        val value = selection.values["host"]?.takeIf { it != chosen("gone") } ?: host.value
        val secret = customVariable("secret", listOf("a"))
        val hidden = secret.copy(variable = (secret.variable as Variable.Custom).copy(isHidden = true))
        snapshot(uid = "nodes", title = "Nodes")
            .resolved
            .copy(variables = listOf(host.copy(value = value), hidden, customVariable("other", listOf("b"))))
    }
}
