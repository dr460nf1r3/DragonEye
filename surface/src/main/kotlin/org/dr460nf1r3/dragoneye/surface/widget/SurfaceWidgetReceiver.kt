package org.dr460nf1r3.dragoneye.surface.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** The launcher keeps the name of each subclass, so a new name removes the widgets of the users. */
open class SurfaceWidgetReceiver(
    override val glanceAppWidget: GlanceAppWidget,
) : GlanceAppWidgetReceiver()
