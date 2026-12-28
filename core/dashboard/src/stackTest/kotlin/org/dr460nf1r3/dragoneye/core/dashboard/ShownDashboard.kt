package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.last
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.junit.Assert.assertEquals

private val CODE = Regex("&#([0-9]+);")

private const val PANEL_WIDTH = 1_000

/** Runs the queries of all panels one time. A title that occurs again has the state of its last panel. */
internal suspend fun WiredApp.statesByTitle(
    profile: Profile,
    resolved: ResolvedDashboard,
    width: Int = PANEL_WIDTH,
): Map<String, PanelState> {
    val panels = resolved.panels()
    val states = viewer.panels(viewOf(profile, resolved, width)).last()
    return panels.filter { it.key in states }.associate { it.title to states.getValue(it.key) }
}

/** The answer for the panel with the [title], which must have one. */
internal suspend fun WiredApp.dataOf(
    title: String,
    profile: Profile,
    resolved: ResolvedDashboard,
): PanelData {
    val state = statesByTitle(profile, resolved).getValue(title)
    check(state is PanelState.Ready) { "The panel has the state $state" }
    return state.data
}

internal fun valueOf(text: String): VariableValue =
    VariableValue.Chosen(listOf(VariableOption(text = text, value = text)))

/** All panels of the dashboard are visible. */
internal fun viewOf(
    profile: Profile,
    resolved: ResolvedDashboard,
    width: Int = PANEL_WIDTH,
): DashboardView =
    DashboardView(
        profile = profile,
        resolved = resolved,
        window = resolved.dashboard.window,
        refresh = null,
        widths = resolved.panels().associate { it.key to width },
    )

internal fun ResolvedDashboard.panels(): List<Panel> = rows.flatMap { it.panels }

/** The title and the text of each text panel, with the signs that the reader sees in place of their codes. */
internal fun ResolvedDashboard.texts(): List<Pair<String, String>> =
    panels().mapNotNull { panel ->
        (panel.content as? PanelContent.Text)?.let { text ->
            panel.title to
                CODE.replace(text.content, ::signOf)
        }
    }

private fun signOf(code: MatchResult): String = Char(code.groupValues[1].toInt()).toString()

/** The values of the label [name] in all series of a panel. */
internal fun Map<String, PanelState>.labels(
    title: String,
    name: String,
): Set<String> {
    val state = getValue(title) as PanelState.Ready
    assertEquals(title, emptyMap<String, String>(), state.data.errors)
    return state.data.frames
        .flatMap { it.fields }
        .mapNotNullTo(mutableSetOf()) { it.labels[name] }
}
