package org.dr460nf1r3.dragoneye.surface

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardObserver
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.surface.KnownDashboards
import org.dr460nf1r3.dragoneye.core.surface.PanelSource
import org.dr460nf1r3.dragoneye.core.surface.ShortcutShelf
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDisplay
import org.dr460nf1r3.dragoneye.core.surface.SurfaceReadings
import org.dr460nf1r3.dragoneye.core.surface.SurfaceWork
import org.dr460nf1r3.dragoneye.surface.shortcut.AndroidShortcutShelf
import org.dr460nf1r3.dragoneye.surface.widget.WidgetDisplay
import org.dr460nf1r3.dragoneye.surface.widget.WidgetPanelSource
import org.dr460nf1r3.dragoneye.surface.work.WorkSurfaceQueue

@Module
@InstallIn(SingletonComponent::class)
internal interface SurfaceModule {
    @Binds
    fun display(display: WidgetDisplay): SurfaceDisplay

    @Binds
    fun panels(source: WidgetPanelSource): PanelSource

    @Binds
    fun work(queue: WorkSurfaceQueue): SurfaceWork

    @Binds
    fun shelf(shelf: AndroidShortcutShelf): ShortcutShelf

    @Binds
    @IntoSet
    fun alertObserver(readings: SurfaceReadings): AlertObserver

    @Binds
    @IntoSet
    fun dashboardObserver(dashboards: KnownDashboards): DashboardObserver

    @Binds
    @IntoSet
    fun widgetData(readings: SurfaceReadings): ProfileData

    @Binds
    @IntoSet
    fun shortcutData(dashboards: KnownDashboards): ProfileData
}
