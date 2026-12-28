package org.dr460nf1r3.dragoneye.core.diagram.geomap

import android.content.res.Resources
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.geo.Gazetteer
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoFeature
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoFiles
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.canvas.foreignHostOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import kotlin.time.Duration.Companion.seconds

private val PATIENCE = 10.seconds

/** Loads the files of a map from the Grafana of the profile, and from no other server. */
internal class MapFiles(
    private val files: PanelFiles,
    private val words: Resources,
) {
    private val problems = linkedSetOf<String>()

    /** Why a file is not there. */
    val notices: List<String> get() = problems.toList()

    suspend fun features(address: String): List<GeoFeature>? = load(GeoFiles.pathOf(address), GeoFiles::features)

    suspend fun gazetteer(address: String?): Gazetteer? = load(GeoFiles.gazetteerPath(address), GeoFiles::gazetteer)

    private suspend fun <T : Any> load(
        path: String,
        read: (String) -> T?,
    ): T? {
        val host = foreignHostOf(path)
        val answer = if (host == null) withTimeoutOrNull(PATIENCE) { files.text(path) } else null
        val result = (answer as? Outcome.Success)?.let { read(it.value) }
        when {
            host != null -> problems += words.getString(R.string.diagram_other_host, host)
            result == null -> problems += words.getString(R.string.diagram_missing_file, path.substringAfterLast('/'))
        }
        return result
    }
}
