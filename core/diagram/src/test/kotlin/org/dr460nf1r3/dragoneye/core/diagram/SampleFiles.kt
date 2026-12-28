package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.robolectric.RuntimeEnvironment
import java.time.ZoneOffset
import java.util.Locale

/** Has the [files] by their path. */
internal class SampleFiles(
    private val files: Map<String, String> = emptyMap(),
) : PanelFiles {
    override suspend fun text(path: String): Outcome<String> =
        files[path]?.let { Outcome.Success(it) } ?: Outcome.Failure(StackError.NotFound)
}

internal fun diagram(
    panel: Panel,
    data: PanelData,
    space: DpSize = DpSize(width = 400.dp, height = 700.dp),
    files: PanelFiles = SampleFiles(),
): Diagram? =
    runBlocking {
        diagramOf(
            DiagramRequest(
                input = DiagramInput(panel = panel, data = data, zone = ZoneOffset.UTC, files = files),
                locale = Locale.US,
                space = space,
                words = RuntimeEnvironment.getApplication().resources,
            ),
        )
    }
