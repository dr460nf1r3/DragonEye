package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.PanelNotices
import org.dr460nf1r3.dragoneye.core.chart.hasNotices
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.LocalPanelFailure
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelBoundary
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.heightInList
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.diagram.flamegraph.LargeFlameGraph
import org.dr460nf1r3.dragoneye.core.diagram.flamegraph.SmallFlameGraph
import org.dr460nf1r3.dragoneye.core.diagram.plane.DiagramPlane
import org.dr460nf1r3.dragoneye.core.diagram.plane.LargeDiagram
import org.dr460nf1r3.dragoneye.core.diagram.plane.isLegible
import org.dr460nf1r3.dragoneye.core.diagram.plane.rememberPlaneState
import org.dr460nf1r3.dragoneye.core.diagram.trace.LargeTrace
import org.dr460nf1r3.dragoneye.core.diagram.trace.SmallTrace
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
        when (diagram) {
            is Diagram.Drawing -> {
                SmallDiagram(diagram, inner)
            }

            is Diagram.Spans -> {
                SmallTrace(diagram.scene, inner.describedAs(diagram))
            }

            is Diagram.Flames -> {
                SmallFlameGraph(diagram.scene, inner, rowsModifier = Modifier.describedAs(diagram))
            }
        }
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
    ) { diagram, inner ->
        when (diagram) {
            is Diagram.Drawing -> LargeDiagram(diagram.scene, diagram.description, inner)
            is Diagram.Spans -> LargeTrace(diagram.scene, inner)
            is Diagram.Flames -> LargeFlameGraph(diagram.scene, diagram.description, inner)
        }
    }
}

@Composable
private fun LoadedDiagram(
    input: DiagramInput,
    legendLimit: Int,
    modifier: Modifier = Modifier,
    drawing: @Composable (diagram: Diagram.Picture, modifier: Modifier) -> Unit,
) {
    PanelBoundary(input, modifier = modifier.fillMaxSize()) {
        BoxWithConstraints {
            when (
                val diagram =
                    rememberDiagram(input, DpSize(width = maxWidth, height = maxHeight))
            ) {
                null -> {
                    CalculatingPanel()
                }

                is Diagram.Message -> {
                    Column {
                        PanelNotices(input.data)
                        PanelMessage(diagram.text)
                    }
                }

                is Diagram.Picture -> {
                    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
                        if (diagram.notices.isNotEmpty() || input.data.hasNotices) {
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
}

// The names of a large graph are too small in a card, and circles without a name say nothing about them.
@Composable
private fun SmallDiagram(
    diagram: Diagram.Drawing,
    modifier: Modifier = Modifier,
) {
    val scene = diagram.scene
    val state = rememberPlaneState(scene)
    val fontScale = LocalDensity.current.fontScale
    val isNameless by remember(scene, state, fontScale) {
        derivedStateOf {
            val size = scene.nameSize
            size != null && !state.size.isEmpty() && !state.place.isLegible(size, fontScale)
        }
    }
    Column(modifier) {
        DiagramPlane(scene, state, Modifier.fillMaxWidth().weight(1f).describedAs(diagram))
        if (isNameless) PanelNotice(stringResource(R.string.diagram_names_in_full_screen), Severity.INFO)
    }
}

// The last picture stays while the next one is not ready.
@Composable
private fun rememberDiagram(
    input: DiagramInput,
    space: DpSize,
    threads: CalculationThreads = DIAGRAM_THREADS,
): Diagram? {
    val request =
        DiagramRequest(
            input = input,
            locale = LocalConfiguration.current.locales[0],
            space = space,
            words = LocalResources.current,
        )
    val failure = LocalPanelFailure.current
    val diagram by produceState<Diagram?>(initialValue = null, request) {
        value = failure.guarded(value) { threads.calculate { diagramOf(request) } }
    }
    return diagram
}

private fun Modifier.describedAs(diagram: Diagram.Picture) =
    clearAndSetSemantics { contentDescription = diagram.description }
