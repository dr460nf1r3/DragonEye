package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.chart.PanelNotices
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.heightInList
import org.dr460nf1r3.dragoneye.core.diagram.plane.DiagramPlane
import org.dr460nf1r3.dragoneye.core.diagram.plane.LargeDiagram
import org.dr460nf1r3.dragoneye.core.diagram.plane.rememberPlaneState
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val DEFAULT_HEIGHT = 200.dp
private const val SHORT_LEGEND = 4
private const val LONG_LEGEND = 12

/** The whole drawing of a panel without gestures, because the dashboard around it scrolls. */
@Composable
public fun PanelDiagram(
    input: DiagramInput,
    modifier: Modifier = Modifier,
) {
    LoadedDiagram(
        input = input,
        legendLimit = SHORT_LEGEND,
        modifier = modifier.heightInList(DEFAULT_HEIGHT),
    ) { diagram, inner ->
        DiagramPlane(
            scene = diagram.scene,
            state = rememberPlaneState(),
            modifier = inner.clearAndSetSemantics { contentDescription = diagram.description },
        )
    }
}

/** The drawing of a panel on a whole screen, where the user can move it and touch its elements. */
@Composable
public fun LargePanelDiagram(
    input: DiagramInput,
    modifier: Modifier = Modifier,
) {
    LoadedDiagram(
        input = input,
        legendLimit = LONG_LEGEND,
        modifier = modifier,
    ) {
        diagram,
        inner,
        ->
        LargeDiagram(scene = diagram.scene, description = diagram.description, modifier = inner)
    }
}

@Composable
private fun LoadedDiagram(
    input: DiagramInput,
    legendLimit: Int,
    modifier: Modifier = Modifier,
    drawing: @Composable (diagram: Diagram.Drawing, modifier: Modifier) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        when (
            val diagram =
                rememberDiagram(input, DpSize(width = maxWidth, height = maxHeight))
        ) {
            null -> {
                DiagramLoading()
            }

            is Diagram.Message -> {
                Column {
                    PanelNotices(input.data)
                    PanelMessage(diagram.text)
                }
            }

            is Diagram.Drawing -> {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
                    if (diagram.notices.isNotEmpty() || input.data.errors.isNotEmpty()) {
                        Column {
                            PanelNotices(input.data)
                            diagram.notices.forEach { PanelNotice(it, Severity.INFO) }
                        }
                    }
                    drawing(diagram, Modifier.fillMaxWidth().weight(1f))
                    if (diagram.legend.isNotEmpty()) MarkLegend(StableList(diagram.legend), legendLimit)
                }
            }
        }
    }
}

// The last picture stays while the next one is not ready.
@Composable
private fun rememberDiagram(
    input: DiagramInput,
    space: DpSize,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): Diagram? {
    val request =
        DiagramRequest(
            input = input,
            locale = LocalConfiguration.current.locales[0],
            space = space,
            words = LocalResources.current,
        )
    val diagram by produceState<Diagram?>(initialValue = null, request) {
        value = withContext(dispatcher) { diagramOf(request) }
    }
    return diagram
}

@Composable
private fun DiagramLoading() {
    val text = stringResource(R.string.diagram_loading)
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        LoadingIndicator(Modifier.semantics { contentDescription = text })
    }
}
