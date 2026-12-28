package org.dr460nf1r3.dragoneye.wear.tile

import android.content.ComponentName
import android.content.Context
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** What the watch shows of the alerts outside of the app. */
class WatchSurfaces
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        /** The system then asks for the new content, if the user has the tile or the complication. */
        fun update() {
            TileService.getUpdater(context).requestUpdate(AlertsTileService::class.java)
            ComplicationDataSourceUpdateRequester
                .create(context, ComponentName(context, AlertsComplicationService::class.java))
                .requestUpdateAll()
        }
    }
