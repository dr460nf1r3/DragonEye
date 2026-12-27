package org.dr460nf1r3.dragoneye.surface.tile

import android.app.PendingIntent
import android.service.quicksettings.TileService
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowTileService

/** Robolectric only has the function with an `Intent`, which Android refuses for this target SDK. */
@Implements(TileService::class)
internal class ShadowTile : ShadowTileService() {
    @Implementation
    fun startActivityAndCollapse(target: PendingIntent) {
        target.send()
    }
}
