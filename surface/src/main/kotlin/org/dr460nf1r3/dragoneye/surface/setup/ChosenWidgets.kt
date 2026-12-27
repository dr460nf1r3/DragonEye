package org.dr460nf1r3.dragoneye.surface.setup

import org.dr460nf1r3.dragoneye.core.surface.SurfaceDisplay
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.surface.SurfaceWork
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.surface.choose
import javax.inject.Inject

internal class ChosenWidgets
    @Inject
    constructor(
        private val store: SurfaceStore,
        private val display: SurfaceDisplay,
        private val work: SurfaceWork,
    ) {
        /** Android draws a new widget before its setup, so it must be drawn again. */
        suspend fun save(
            widget: Int,
            choice: WidgetChoice,
        ) {
            store.update { it.choose(widget, choice) }
            display.redraw()
            work.refreshNow()
        }
    }
