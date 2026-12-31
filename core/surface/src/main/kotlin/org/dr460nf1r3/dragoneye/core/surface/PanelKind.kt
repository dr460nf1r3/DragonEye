package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.Reading

/** A kind of widget that shows a panel: which choices it has, and where the file has its readings. */
internal class PanelKind<C : WidgetChoice.OfPanel, T>(
    private val choiceOf: (WidgetChoice) -> C?,
    val readings: SurfaceState.() -> Map<Int, Reading<T>>,
    val with: SurfaceState.(Map<Int, Reading<T>>) -> SurfaceState,
) {
    /** The widgets with the same choice, which get one answer. */
    fun widgetsIn(state: SurfaceState): Map<C, List<Int>> =
        state.widgets.entries
            .mapNotNull { (widget, choice) -> choiceOf(choice)?.let { it to widget } }
            .groupBy({ it.first }, { it.second })

    companion object {
        val STAT =
            PanelKind(
                choiceOf = { it as? WidgetChoice.Stat },
                readings = { stats },
                with = { copy(stats = it) },
            )
        val CHART =
            PanelKind(
                choiceOf = { it as? WidgetChoice.Chart },
                readings = { charts },
                with = { copy(charts = it) },
            )
    }
}
