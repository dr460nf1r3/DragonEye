package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDisplay
import javax.inject.Inject

internal class WidgetDisplay
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : SurfaceDisplay {
        override suspend fun redraw() {
            AlertWidget().updateAll(context)
            StatWidget().updateAll(context)
            ChartWidget().updateAll(context)
        }
    }
