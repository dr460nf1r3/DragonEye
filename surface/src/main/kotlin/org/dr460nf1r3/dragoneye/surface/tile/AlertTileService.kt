package org.dr460nf1r3.dragoneye.surface.tile

import android.app.PendingIntent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScene
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.surfaces

/** Shows the stored count of the active profile. It never waits for the server. An old count starts a refresh. */
internal class AlertTileService : TileService() {
    private val work = SupervisorJob()
    private val scope = CoroutineScope(work + Dispatchers.Main.immediate)
    private var listening: Job? = null

    override fun onTileAdded() {
        setUsed(true)
    }

    override fun onTileRemoved() {
        setUsed(false)
    }

    override fun onStartListening() {
        listening?.cancel()
        listening =
            scope.launch {
                launch { surfaces.scenes().tile().collect(::show) }
                surfaces.surfaceStore().update { it.copy(hasTile = true) }
                if (surfaces.refresh().isTileDue()) surfaces.surfaceWork().refreshNow()
            }
    }

    override fun onStopListening() {
        listening?.cancel()
    }

    /** Android closes the panel and asks for the screen lock before the activity starts. */
    override fun onClick() {
        scope.launch {
            val scene = surfaces.scenes().tile().first()
            val intent = surfaces.surfaceLinks().open(scene.destination)
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            startActivityAndCollapse(PendingIntent.getActivity(this@AlertTileService, 0, intent, flags))
        }
    }

    override fun onDestroy() {
        work.cancel()
        super.onDestroy()
    }

    // The service can end before the file is written, so this has its own scope.
    private fun setUsed(isUsed: Boolean) {
        val store = surfaces.surfaceStore()
        MainScope().launch { store.update { it.copy(hasTile = isUsed) } }
    }

    private fun show(scene: SurfaceScene<AlertCounts>) {
        val tile = qsTile ?: return
        val current = scene.content as? SurfaceContent.Current
        tile.state = if (current != null && current.value.total > 0) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.surface_alerts)
        tile.subtitle = surfaces.text().tile(scene.content)
        tile.updateTile()
    }
}
